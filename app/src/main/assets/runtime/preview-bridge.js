(function () {
  // 1. Console & Error Bridge to Android WebView
  function postConsole(level, args) {
    try {
      const msg = Array.from(args).map(a => {
        if (a instanceof Error) return a.stack || a.message;
        if (typeof a === 'object') {
          try { return JSON.stringify(a); } catch (_) { return String(a); }
        }
        return String(a);
      }).join(' ');
      if (window.ViteCraftBridge && window.ViteCraftBridge.onConsole) {
        window.ViteCraftBridge.onConsole(level, msg);
      }
    } catch (_) {}
  }

  ['log', 'info', 'warn', 'error'].forEach(level => {
    const orig = console[level].bind(console);
    console[level] = function (...args) {
      postConsole(level, args);
      orig(...args);
    };
  });

  window.addEventListener('error', (e) => {
    postConsole('error', [`${e.message} (${e.filename}:${e.lineno})`]);
  });
  window.addEventListener('unhandledrejection', (e) => {
    postConsole('error', ['Unhandled Promise Rejection:', e.reason]);
  });

  // 2. Live-Reload Polling
  let lastVersion = null;
  async function pollVersion() {
    try {
      const res = await fetch('/__vitecraft_version', { cache: 'no-store' });
      if (res.ok) {
        const v = await res.text();
        if (lastVersion !== null && v !== lastVersion) {
          window.location.reload();
          return;
        }
        lastVersion = v;
      }
    } catch (_) {}
    setTimeout(pollVersion, 700);
  }
  pollVersion();

  // 3. In-App DOM Inspector Helper
  let highlightEl = null;
  window.__vitecraftGetDomTree = function () {
    const nodes = [];
    const root = document.getElementById('root') || document.body;
    function walk(el, depth) {
      if (!el || el.nodeType !== 1 || depth > 7) return;
      if (el.id === '__vitecraft_highlight') return;
      const rect = el.getBoundingClientRect();
      const cs = window.getComputedStyle(el);
      const id = 'vc_' + nodes.length;
      el.dataset.vcId = id;
      nodes.push({
        id,
        depth,
        tag: el.tagName.toLowerCase(),
        domId: el.id || '',
        classes: (typeof el.className === 'string' ? el.className.trim() : ''),
        text: (el.childNodes.length === 1 && el.childNodes[0].nodeType === 3)
          ? el.textContent.trim().slice(0, 60) : '',
        size: `${Math.round(rect.width)}x${Math.round(rect.height)}`,
        color: cs.color,
        bg: cs.backgroundColor,
        fontSize: cs.fontSize
      });
      Array.from(el.children).forEach(child => walk(child, depth + 1));
    }
    walk(root, 0);
    return JSON.stringify(nodes);
  };

  window.__vitecraftHighlight = function (vcId) {
    if (!highlightEl) {
      highlightEl = document.createElement('div');
      highlightEl.id = '__vitecraft_highlight';
      highlightEl.style.cssText =
        'position:fixed;pointer-events:none;z-index:999999;border:2px solid #00E5FF;background:rgba(0,229,255,0.15);transition:all 0.15s ease;';
      document.body.appendChild(highlightEl);
    }
    const target = document.querySelector(`[data-vc-id="${vcId}"]`);
    if (!target) {
      highlightEl.style.display = 'none';
      return;
    }
    const r = target.getBoundingClientRect();
    highlightEl.style.display = 'block';
    highlightEl.style.top = r.top + 'px';
    highlightEl.style.left = r.left + 'px';
    highlightEl.style.width = r.width + 'px';
    highlightEl.style.height = r.height + 'px';
  };

  // 4. Lightweight In-Browser JSX/TSX Module Loader (Zero Node.js)
  const moduleCache = new Map();

  function resolvePath(base, rel) {
    if (rel.startsWith('/')) return rel;
    const parts = base.split('/').slice(0, -1);
    for (const seg of rel.split('/')) {
      if (seg === '.' || seg === '') continue;
      if (seg === '..') parts.pop();
      else parts.push(seg);
    }
    return '/' + parts.filter(Boolean).join('/');
  }

  async function fetchWithExt(path) {
    const candidates = [path, path + '.jsx', path + '.tsx', path + '.js', path + '.ts', path + '/index.jsx', path + '/index.tsx', path + '/index.js'];
    for (const c of candidates) {
      const res = await fetch(c, { cache: 'no-store' });
      if (res.ok) return { url: c, code: await res.text() };
    }
    throw new Error('Module not found: ' + path);
  }

  async function loadModule(entryPath) {
    if (moduleCache.has(entryPath)) return moduleCache.get(entryPath);

    if (entryPath.endsWith('.css')) {
      const res = await fetch(entryPath, { cache: 'no-store' });
      if (res.ok) {
        const css = await res.text();
        const style = document.createElement('style');
        style.textContent = css;
        document.head.appendChild(style);
      }
      const emptyUrl = URL.createObjectURL(new Blob(['export default {};'], { type: 'application/javascript' }));
      moduleCache.set(entryPath, emptyUrl);
      return emptyUrl;
    }

    const { url: resolvedPath, code } = await fetchWithExt(entryPath);
    if (moduleCache.has(resolvedPath)) return moduleCache.get(resolvedPath);

    const isTs = resolvedPath.endsWith('.ts') || resolvedPath.endsWith('.tsx');
    const presets = isTs ? ['typescript', 'react'] : ['react'];
    let transformed = window.Babel.transform(code, {
      filename: resolvedPath,
      presets
    }).code;

    // Rewrite relative imports recursively
    const importRegex = /(from\s+|import\s+)(['"])(\.[^'"]+)\2/g;
    const matches = [...transformed.matchAll(importRegex)];
    for (const m of matches) {
      const rel = m[3];
      const target = resolvePath(resolvedPath, rel);
      const blobUrl = await loadModule(target);
      transformed = transformed.replace(m[0], `${m[1]}${m[2]}${blobUrl}${m[2]}`);
    }

    const blobUrl = URL.createObjectURL(new Blob([transformed], { type: 'application/javascript' }));
    moduleCache.set(entryPath, blobUrl);
    moduleCache.set(resolvedPath, blobUrl);
    return blobUrl;
  }

  window.__vitecraftBoot = async function (entry) {
    try {
      const url = await loadModule(entry);
      await import(url);
    } catch (err) {
      console.error('ViteCraft Boot Error:', err);
      const root = document.getElementById('root');
      if (root) {
        root.innerHTML = `<div style="padding:16px;font-family:monospace;background:#1e1e2e;color:#ff6b81;min-height:100vh;">
          <h3 style="color:#00E5FF;margin-bottom:8px;">ViteCraft Build Error</h3>
          <pre style="white-space:pre-wrap;font-size:13px;">${String(err.stack || err)}</pre>
        </div>`;
      }
    }
  };
})();
