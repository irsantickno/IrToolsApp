(() => {
  if (window.IRAutoGame) {
    window.IRAutoGame.stop();
  }

  let timer = null;
  let ticks = 0;

  function report(state, detail) {
    try {
      if (window.AndroidBridge?.reportTask) {
        window.AndroidBridge.reportTask(state, detail);
      }
    } catch (_) {}
  }

  function radar() {
    try {
      const state = window.IRDemo?.state?.() || {};
      if (window.RadarBridge?.updateRadar) {
        window.RadarBridge.updateRadar(
          String(state.target || '-'),
          String(state.score || 0),
          'SCANNING'
        );
      }
    } catch (_) {}
  }

  function scanAndAct() {
    ticks++;
    const target = document.querySelector('[data-irtools-action="collect"]');
    if (!target || target.disabled) {
      report('WAITING', 'target belum tersedia');
      return;
    }

    const targetId = target.dataset.targetId || 'unknown';
    target.click();
    report('COLLECTED', `target ${targetId} • tick ${ticks}`);
    radar();
  }

  window.IRAutoGame = {
    start() {
      if (timer) return;
      ticks = 0;
      window.IRDemo?.setMode?.(true);
      report('STARTED', 'Auto Game demo aktif');
      scanAndAct();
      timer = setInterval(scanAndAct, 720);
    },
    stop() {
      if (timer) clearInterval(timer);
      timer = null;
      window.IRDemo?.setMode?.(false);
      report('STOPPED', 'Auto Game demo berhenti');
    }
  };
})();
