/* REFERENCE EXAMPLE (not loaded). Shows the expected face contract and quality bar.
 * Rules: cq units only; one VD.css per face scoped under `.f-<id>`; update DOM only inside tick(s)
 * (touch textContent/transform/style vars; never rebuild whole DOM per frame); every face needs
 *  - >=3 state-driven dynamics (battery / charging / watts / temp / light(night) / music / tilt / time of day)
 *  - >=2 tap interactions (via ctx.tap) that visibly change something (persist in ctx.store)
 */
(function () {
  const { h, pad, clamp, F } = VD;
  VD.register({
    id: 'example',
    name: 'Example · Swiss Split',
    mount(root, ctx) {
      VD.css('example', `
        .f-example{background:#f4f1ea;color:#111;font-family:${F.display};display:grid;grid-template-columns:62% 38%;}
        .f-example .big{font-size:48cqh;font-weight:800;letter-spacing:-.04em;line-height:.8;align-self:end;padding:0 0 6cqh 5cqw}
        .f-example .side{border-left:1px solid #111;display:grid;grid-template-rows:1fr 1fr;}
        .f-example .cell{padding:4cqh 2.5cqw;position:relative;overflow:hidden}
        .f-example .acc{position:absolute;left:0;bottom:0;width:100%;background:#ff4d1c;transition:height .8s}
      `);
      const big = h('div', { class: 'big' }, '00:00');
      const bat = h('div', { class: 'cell' }, [h('div', { class: 'acc' }), h('b', { style: 'position:relative;font-size:9cqh' }, '--%')]);
      const clk = h('div', { class: 'cell' }, h('span', { style: 'font-size:5cqh' }, ''));
      root.append(big, h('div', { class: 'side' }, [bat, clk]));
      let mode = ctx.store.mode || 0;
      ctx.tap(big, () => { ctx.store.mode = mode = (mode + 1) % 2; ctx.vib(); }); // tap toggles 24h/12h
      return {
        tick(s) {
          big.textContent = mode ? `${pad(s.h12)}:${s.mi}` : `${s.hh}:${s.mi}`;
          bat.firstChild.style.height = s.batPct + '%';
          bat.lastChild.textContent = s.batPct + '%' + (s.charging ? ' ⚡' + s.watts.toFixed(1) + 'W' : '');
          root.style.filter = s.night ? 'sepia(1) hue-rotate(-40deg) brightness(.55)' : '';
        },
      };
    },
  });
})();
