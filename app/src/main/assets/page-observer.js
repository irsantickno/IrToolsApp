(() => {
  if (window.IRPageObserver && window.IRPageObserver.destroy) {
    window.IRPageObserver.destroy();
  }

  const bridge = window.IRToolsObserver;
  let observer = null;
  let debounceTimer = null;
  let intervalTimer = null;
  let actionTimer = null;
  let flowTimer = null;
  let flowState = 'IDLE';
  let flowGame = '';
  let flowStartedAt = 0;
  let flowStateAt = 0;
  let flowAttempts = 0;
  let lastSnapshot = '';

  const defaults = {
    lobbySelectors: [
      '[data-irtools-screen="lobby"]', '[data-screen="lobby"]', '#lobby', '.lobby',
      '[class*="lobby"]', '[id*="lobby"]', '[class*="game-list"]', '[id*="game-list"]'
    ],
    gameSelectors: [
      '[data-irtools-screen="game"]', '#game-container', '.game-container',
      '[class*="game-frame"]', 'canvas', 'iframe[src*="game"]'
    ],
    bindSelectors: [
      'input[type="email"]', 'input[type="tel"]', 'input[name*="phone" i]',
      'input[name*="email" i]', '[data-irtools-bind]'
    ],
    authorizedActions: [
      '[data-irtools-action="collect"]', '[data-irtools-action="next"]',
      '[data-irtools-action="continue"]'
    ]
  };

  function config() {
    const custom = window.IRTOOLS_CONFIG || {};
    return {
      lobbySelectors: custom.lobbySelectors || defaults.lobbySelectors,
      gameSelectors: custom.gameSelectors || defaults.gameSelectors,
      bindSelectors: custom.bindSelectors || defaults.bindSelectors,
      authorizedActions: custom.authorizedActions || defaults.authorizedActions
    };
  }

  function visible(element) {
    if (!element) return false;
    const style = element.ownerDocument.defaultView.getComputedStyle(element);
    const rect = element.getBoundingClientRect();
    return style.display !== 'none' && style.visibility !== 'hidden' && rect.width > 0 && rect.height > 0;
  }

  function selectAllSafe(doc, selectors) {
    const found = [];
    selectors.forEach(selector => {
      try {
        doc.querySelectorAll(selector).forEach(element => {
          if (visible(element) && !found.includes(element)) found.push(element);
        });
      } catch (_) {}
    });
    return found;
  }

  function pageText(doc) {
    try {
      return ((doc.title || '') + ' ' + (doc.body?.innerText || '')).slice(0, 80000).toLowerCase();
    } catch (_) {
      return '';
    }
  }

  function inspectDocument(doc, depth, result) {
    const cfg = config();
    const text = pageText(doc);
    const lobbyNodes = selectAllSafe(doc, cfg.lobbySelectors);
    const gameNodes = selectAllSafe(doc, cfg.gameSelectors);
    const bindFields = selectAllSafe(doc, cfg.bindSelectors);
    const canvases = selectAllSafe(doc, ['canvas']);
    const frames = selectAllSafe(doc, ['iframe']);
    const candidates = selectAllSafe(doc, ['iframe[src]', 'a[href]']);
    const scripts = Array.from(doc.scripts || []).map(script => script.src || '').join(' ').toLowerCase();
    const scope = doc.defaultView;

    result.canvas += canvases.length;
    result.frames += frames.length;
    result.lobbyNodes += lobbyNodes.length;
    result.gameNodes += gameNodes.length;
    result.bindFields += bindFields.length;
    candidates.forEach(element => {
      const url = element.src || element.href || '';
      const label = (element.innerText || element.title || element.getAttribute('aria-label') || '').toLowerCase();
      if (/h5|html5|webgame|game|play|launch|room/.test((url + ' ' + label).toLowerCase()) && !result.h5Candidates.includes(url)) {
        result.h5Candidates.push(url);
      }
    });
    if (/\b(lobby|daftar game|game list|pilih game|play now|main sekarang)\b/i.test(text)) result.lobbyText = true;
    if (/\b(bind|ikat akun|tautkan akun|link account|hubungkan email|hubungkan nomor)\b/i.test(text)) result.bindText = true;
    if (/\b(account bound|akun terikat|sudah terikat|bind sukses|verified account)\b/i.test(text)) result.boundText = true;
    if (/\b(logout|keluar akun|profil saya|my profile|account center)\b/i.test(text)) result.sessionText = true;
    if (/\b(login|masuk|sign in)\b/i.test(text) && doc.querySelector('input[type="password"]')) result.login = true;
    if (/cocos|phaser|pixi|unity|three(?:\.min)?\.js|egret|construct|game\.js/.test(scripts) ||
        (scope && (scope.cc || scope.Phaser || scope.PIXI || scope.UnityLoader || scope.egret))) result.framework = true;
    if (doc.querySelector('meta[name="irtools-authorized"][content="true" i]') || doc.documentElement?.dataset?.irtoolsAuthorized === 'true') {
      result.authorized = true;
    }

    if (depth < 2) {
      frames.forEach(frame => {
        try {
          if (frame.contentDocument) inspectDocument(frame.contentDocument, depth + 1, result);
        } catch (_) {
          result.crossOriginFrames++;
        }
      });
    }
  }

  function snapshot() {
    const result = {
      canvas: 0, frames: 0, crossOriginFrames: 0, lobbyNodes: 0, gameNodes: 0,
      bindFields: 0, lobbyText: false, bindText: false, login: false,
      boundText: false, sessionText: false, framework: false,
      authorized: location.protocol === 'file:', h5Candidates: []
    };
    inspectDocument(document, 0, result);

    let h5Score = 0;
    if (result.canvas) h5Score += 3;
    if (result.frames) h5Score += 2;
    if (result.framework) h5Score += 3;
    if (/\b(h5|html5|webgame|game)\b/i.test(location.href)) h5Score += 1;
    if (document.querySelector('meta[name="viewport"]')) h5Score += 1;

    const lobby = result.lobbyNodes > 0 || result.lobbyText;
    const game = result.gameNodes > 0 && (result.canvas > 0 || result.frames > 0 || result.framework);
    const account = result.boundText
      ? 'BOUND'
      : result.bindText || result.bindFields > 1
        ? 'BIND'
        : result.login ? 'LOGIN' : result.sessionText ? 'SESSION' : 'UNKNOWN';
    const data = {
      url: location.href,
      title: document.title || location.hostname || 'Untitled',
      h5: h5Score >= 3,
      h5Score,
      lobby,
      game,
      account,
      bindFields: result.bindFields,
      h5Candidates: result.h5Candidates.length,
      h5Url: result.h5Candidates[0] || '',
      crossOriginFrames: result.crossOriginFrames,
      authorized: result.authorized
    };
    const serialized = JSON.stringify(data);
    if (serialized !== lastSnapshot) {
      lastSnapshot = serialized;
      try { bridge?.onSnapshot?.(serialized); } catch (_) {}
    }
    return data;
  }

  function start() {
    stop();
    snapshot();
    observer = new MutationObserver(() => {
      clearTimeout(debounceTimer);
      debounceTimer = setTimeout(snapshot, 180);
    });
    observer.observe(document.documentElement, {subtree: true, childList: true, attributes: true});
    intervalTimer = setInterval(snapshot, 1600);
    try { bridge?.onEvent?.('SCANNING', 'H5/lobby/account detector aktif'); } catch (_) {}
    return true;
  }

  function stop() {
    if (observer) observer.disconnect();
    observer = null;
    if (debounceTimer) clearTimeout(debounceTimer);
    if (intervalTimer) clearInterval(intervalTimer);
    debounceTimer = null;
    intervalTimer = null;
    return true;
  }

  function assistBind() {
    const cfg = config();
    const fields = selectAllSafe(document, cfg.bindSelectors);
    const textButtons = Array.from(document.querySelectorAll('button,a,[role="button"]')).filter(element =>
      visible(element) && /bind|ikat|tautkan|link account|hubungkan/i.test(element.innerText || element.textContent || '')
    );
    [...fields, ...textButtons].forEach(element => {
      element.style.outline = '3px solid #58f28b';
      element.style.outlineOffset = '3px';
    });
    if (fields[0]) {
      fields[0].scrollIntoView({behavior: 'smooth', block: 'center'});
      fields[0].focus();
    }
    const count = fields.length + textButtons.length;
    return JSON.stringify({ok: count > 0, message: count ? `${count} elemen bind ditandai. Isi dan kirim secara manual.` : 'Form bind belum terdeteksi.'});
  }

  function toggleAuthorizedAuto() {
    if (actionTimer) {
      clearInterval(actionTimer);
      actionTimer = null;
      try { bridge?.onEvent?.('STOPPED', 'authorized action dihentikan'); } catch (_) {}
      return JSON.stringify({ok: true, running: false, message: 'Auto Action dihentikan.'});
    }

    const state = snapshot();
    if (!state.authorized) {
      return JSON.stringify({ok: false, running: false, message: 'Halaman scan-only. Tambahkan meta irtools-authorized=true pada halaman milikmu.'});
    }

    const run = () => {
      const targets = selectAllSafe(document, config().authorizedActions);
      if (targets[0]) {
        const label = targets[0].dataset.irtoolsAction || 'action';
        targets[0].click();
        try { bridge?.onEvent?.('ACTION', label); } catch (_) {}
      }
    };
    run();
    actionTimer = setInterval(run, 720);
    return JSON.stringify({ok: true, running: true, message: 'Auto Action berjalan pada halaman berizin.'});
  }

  function emitFlow(state, detail) {
    try { bridge?.onEvent?.(state, detail); } catch (_) {}
  }

  function setFlowState(state, detail) {
    if (flowState === state) return;
    flowState = state;
    flowStateAt = Date.now();
    flowAttempts = 0;
    emitFlow('FLOW_' + state, detail);
  }

  function allDocuments() {
    const docs = [document];
    for (let index = 0; index < docs.length && docs.length < 12; index++) {
      try {
        docs[index].querySelectorAll('iframe').forEach(frame => {
          try {
            if (frame.contentDocument && !docs.includes(frame.contentDocument)) docs.push(frame.contentDocument);
          } catch (_) {}
        });
      } catch (_) {}
    }
    return docs;
  }

  function elementLabel(element) {
    const image = element.querySelector?.('img');
    return [
      element.dataset?.gameName, element.innerText, element.textContent,
      element.getAttribute?.('aria-label'), element.getAttribute?.('title'),
      image?.alt, image?.title
    ].filter(Boolean).join(' ').replace(/\s+/g, ' ').trim().toLowerCase();
  }

  function clickableCandidates(doc) {
    const selector = [
      '[data-game-name]', '[data-irtools-game]', '.game-card', '[class*="game-card"]',
      '[class*="game-item"]', 'button', 'a[href]', '[role="button"]', '[onclick]'
    ].join(',');
    try {
      return Array.from(doc.querySelectorAll(selector)).filter(visible);
    } catch (_) {
      return [];
    }
  }

  function findGameElement(name) {
    const wanted = name.toLowerCase().replace(/\s+/g, ' ').trim();
    if (!wanted) return null;
    const matches = [];
    allDocuments().forEach(doc => {
      clickableCandidates(doc).forEach(element => {
        const label = elementLabel(element);
        if (label.includes(wanted)) matches.push({element, label});
      });
    });
    matches.sort((a, b) => a.label.length - b.label.length);
    return matches[0]?.element || null;
  }

  function findEnterElement() {
    const pattern = /\b(main sekarang|masuk game|enter game|play now|launch game|mulai game|buka game)\b/i;
    const matches = [];
    allDocuments().forEach(doc => {
      clickableCandidates(doc).forEach(element => {
        const label = elementLabel(element);
        if (pattern.test(label)) matches.push({element, label});
      });
    });
    matches.sort((a, b) => a.label.length - b.label.length);
    return matches[0]?.element || null;
  }

  function clickFlowElement(element, label) {
    if (!element) return false;
    try {
      element.scrollIntoView({behavior: 'smooth', block: 'center'});
      element.style.outline = '3px solid #58f28b';
      element.style.outlineOffset = '3px';
      element.click();
      emitFlow('FLOW_ACTION', label);
      return true;
    } catch (_) {
      return false;
    }
  }

  function finishFlow(detail) {
    if (flowTimer) clearInterval(flowTimer);
    flowTimer = null;
    flowState = 'DONE';
    emitFlow('FLOW_DONE', detail);
  }

  function failFlow(detail) {
    if (flowTimer) clearInterval(flowTimer);
    flowTimer = null;
    flowState = 'ERROR';
    emitFlow('FLOW_ERROR', detail);
  }

  function tickFlow() {
    const now = Date.now();
    if (now - flowStartedAt > 90000) {
      failFlow('timeout 90 detik pada state ' + flowState);
      return;
    }

    const state = snapshot();
    if (state.game && flowState !== 'WAIT_LOBBY') {
      finishFlow('game terdeteksi dan watcher aktif');
      return;
    }

    if (flowState === 'WAIT_LOBBY') {
      if (state.game) {
        finishFlow('sudah berada di dalam game');
        return;
      }
      const gameElement = findGameElement(flowGame);
      if (state.lobby || gameElement) {
        if (state.account === 'BIND') {
          assistBind();
          setFlowState('BIND_REQUIRED', 'form bind ditemukan; lengkapi dan kirim secara manual');
        } else {
          setFlowState('SELECT_GAME', 'lobby siap; mencari ' + flowGame);
        }
      }
      return;
    }

    if (flowState === 'BIND_REQUIRED') {
      if (state.account !== 'BIND') {
        setFlowState('SELECT_GAME', 'bind selesai atau dilewati; mencari ' + flowGame);
      }
      return;
    }

    if (flowState === 'SELECT_GAME') {
      const gameElement = findGameElement(flowGame);
      if (gameElement && clickFlowElement(gameElement, 'pilih game: ' + flowGame)) {
        setFlowState('ENTER_GAME', 'game dipilih; menunggu tombol masuk');
        return;
      }
      flowAttempts++;
      if (flowAttempts % 3 === 0) window.scrollBy({top: Math.max(240, innerHeight * 0.65), behavior: 'smooth'});
      if (now - flowStateAt > 24000) failFlow('game "' + flowGame + '" tidak ditemukan di lobby');
      return;
    }

    if (flowState === 'ENTER_GAME') {
      if (now - flowStateAt < 900) return;
      const enterElement = findEnterElement();
      if (enterElement && clickFlowElement(enterElement, 'klik tombol masuk game')) {
        setFlowState('WAIT_GAME', 'menunggu canvas/iframe game');
        return;
      }
      if (now - flowStateAt > 12000) {
        setFlowState('WAIT_GAME', 'tombol masuk tidak terpisah; menunggu game terbuka');
      }
      return;
    }

    if (flowState === 'WAIT_GAME' && now - flowStateAt > 30000) {
      failFlow('game belum terdeteksi setelah tombol masuk diklik');
    }
  }

  function startFlow(gameName) {
    stopFlow();
    flowGame = String(gameName || '').trim();
    if (!flowGame) return JSON.stringify({ok: false, running: false, message: 'Nama game masih kosong.'});
    flowStartedAt = Date.now();
    flowState = 'IDLE';
    setFlowState('WAIT_LOBBY', 'menunggu lobby dan status bind');
    tickFlow();
    flowTimer = setInterval(tickFlow, 900);
    return JSON.stringify({ok: true, running: true, message: 'Flow aktif untuk game: ' + flowGame});
  }

  function stopFlow() {
    if (flowTimer) clearInterval(flowTimer);
    flowTimer = null;
    if (flowState !== 'IDLE') emitFlow('FLOW_STOPPED', 'runner dihentikan');
    flowState = 'IDLE';
    return true;
  }

  function destroy() {
    stop();
    stopFlow();
    if (actionTimer) clearInterval(actionTimer);
    actionTimer = null;
  }

  window.IRPageObserver = {
    start, stop, snapshot, assistBind, toggleAuthorizedAuto,
    startFlow, stopFlow, destroy
  };
})();
