package io.github.dragon113023.voltdock.feature.settings

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import java.util.Locale

enum class OemRomFamily {
    VIVO,
    XIAOMI,
    OPPO,
    HUAWEI,
    SAMSUNG,
    STOCK,
}

@Immutable
data class DetectedDeviceRom(
    val family: OemRomFamily,
    val displayLabel: String,
    @StringRes val tipStringRes: Int,
)

@Immutable
data class OemLockScreenPermissionStatus(
    val isRequiredOnThisRom: Boolean = false,
    val hasLockScreenDisplay: Boolean = true,
    val hasBackgroundPopup: Boolean = true,
) {
    val allGranted: Boolean
        get() = !isRequiredOnThisRom || (hasLockScreenDisplay && hasBackgroundPopup)
}

object RomHelper {

    fun detectDeviceRom(): DetectedDeviceRom {
        val brand = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase(Locale.ROOT)
        val model = Build.MODEL.orEmpty().trim()
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()

        val family = when {
            brand.contains("vivo") || brand.contains("iqoo") -> OemRomFamily.VIVO
            brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco") -> OemRomFamily.XIAOMI
            brand.contains("oppo") || brand.contains("oneplus") || brand.contains("realme") -> OemRomFamily.OPPO
            brand.contains("huawei") || brand.contains("honor") -> OemRomFamily.HUAWEI
            brand.contains("samsung") -> OemRomFamily.SAMSUNG
            else -> OemRomFamily.STOCK
        }

        val tipRes = when (family) {
            OemRomFamily.VIVO -> R.string.rom_tip_vivo
            OemRomFamily.XIAOMI -> R.string.rom_tip_xiaomi
            OemRomFamily.OPPO -> R.string.rom_tip_oppo
            OemRomFamily.HUAWEI -> R.string.rom_tip_huawei
            OemRomFamily.SAMSUNG -> R.string.rom_tip_samsung
            OemRomFamily.STOCK -> R.string.rom_tip_stock
        }

        val label = when {
            model.isNotBlank() && manufacturer.isNotBlank() &&
                model.startsWith(manufacturer, ignoreCase = true) -> model
            model.isNotBlank() && !model.equals(manufacturer, ignoreCase = true) ->
                "$manufacturer $model".trim()
            else -> manufacturer.ifBlank { "Android" }
        }

        return DetectedDeviceRom(
            family = family,
            displayLabel = label,
            tipStringRes = tipRes,
        )
    }

    /**
     * Queries OEM-specific "Show on Lock Screen" and "Background Pop-up" permission status on ROMs
     * that enforce extra lock-screen activity gates beyond standard Android permissions (e.g.
     * vivo OriginOS `control_locked_screen_action` / `start_bg_activity`, Xiaomi HyperOS/MIUI
     * AppOps 10020 / 10021).
     */
    fun inspectOemLockScreenPermission(context: Context): OemLockScreenPermissionStatus {
        return when (detectDeviceRom().family) {
            OemRomFamily.VIVO -> {
                val lockScreen = queryVivoPermissionState(
                    context = context,
                    table = "control_locked_screen_action",
                )
                val bgPopup = queryVivoPermissionState(
                    context = context,
                    table = "start_bg_activity",
                )
                if (lockScreen == null && bgPopup == null) {
                    OemLockScreenPermissionStatus(isRequiredOnThisRom = false)
                } else {
                    OemLockScreenPermissionStatus(
                        isRequiredOnThisRom = true,
                        hasLockScreenDisplay = lockScreen ?: true,
                        hasBackgroundPopup = bgPopup ?: true,
                    )
                }
            }
            OemRomFamily.XIAOMI -> {
                val lockScreen = checkMiuiAppOp(context, MI_OP_SHOW_WHEN_LOCKED)
                val bgPopup = checkMiuiAppOp(context, MI_OP_BACKGROUND_START_ACTIVITY)
                if (lockScreen == null && bgPopup == null) {
                    OemLockScreenPermissionStatus(isRequiredOnThisRom = false)
                } else {
                    OemLockScreenPermissionStatus(
                        isRequiredOnThisRom = true,
                        hasLockScreenDisplay = lockScreen ?: true,
                        hasBackgroundPopup = bgPopup ?: true,
                    )
                }
            }
            else -> OemLockScreenPermissionStatus(isRequiredOnThisRom = false)
        }
    }

    /**
     * Builds the most direct Intent to the OEM's per-app permission screen where "Show on Lock
     * Screen" & "Background Pop-ups" toggles live, falling back to Android's App Info screen.
     */
    fun buildOemPermissionSettingsIntent(context: Context): Intent {
        val pkg = context.packageName
        return when (detectDeviceRom().family) {
            OemRomFamily.VIVO -> Intent("permission.intent.action.softPermissionDetail").apply {
                putExtra("packagename", pkg)
            }
            OemRomFamily.XIAOMI -> Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                putExtra("extra_pkgname", pkg)
            }
            else -> Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$pkg"),
            )
        }
    }

    /**
     * Reads vivo's `PermissionProvider` (`currentstate == 0` means allowed, `1` means denied).
     */
    private fun queryVivoPermissionState(context: Context, table: String): Boolean? = runCatching {
        val uri = Uri.parse("content://com.vivo.permissionmanager.provider.permission/$table")
        context.contentResolver.query(
            uri,
            arrayOf("currentstate"),
            "pkgname = ?",
            arrayOf(context.packageName),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex("currentstate")
                if (idx >= 0) cursor.getInt(idx) == 0 else null
            } else {
                null
            }
        }
    }.getOrNull()

    private fun checkMiuiAppOp(context: Context, opCode: Int): Boolean? = runCatching {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return@runCatching null
        val method = AppOpsManager::class.java.getMethod(
            "checkOpNoThrow",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            String::class.java,
        )
        val result = method.invoke(appOps, opCode, Process.myUid(), context.packageName) as? Int
        result?.let { it == AppOpsManager.MODE_ALLOWED }
    }.getOrNull()

    private const val MI_OP_SHOW_WHEN_LOCKED = 10020
    private const val MI_OP_BACKGROUND_START_ACTIVITY = 10021
}
