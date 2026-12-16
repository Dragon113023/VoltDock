package io.github.dragon113023.voltdock

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.HiltAndroidApp
import io.github.dragon113023.voltdock.service.PowerConnectionReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class VoltDockApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        registerDynamicPowerReceiver()
    }

    /**
     * Supplements the manifest [PowerConnectionReceiver] with a process-scoped dynamic receiver so
     * aggressive OEM ROMs (HyperOS / OriginOS / ColorOS) never delay or drop charger plug-in events
     * while the app process is alive in memory.
     */
    private fun registerDynamicPowerReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val action = intent.action ?: return
                val entryPoint = EntryPointAccessors.fromApplication(
                    applicationContext,
                    PowerConnectionReceiver.ReceiverEntryPoint::class.java,
                )
                appScope.launch {
                    PowerConnectionReceiver.handlePowerAction(
                        appContext = applicationContext,
                        action = action,
                        entryPoint = entryPoint,
                    )
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
        }
    }
}
