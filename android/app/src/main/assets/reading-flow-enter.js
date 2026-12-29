/*
 * Plasma IV Readable Flow 0.1
 * Derived from Arena's offline Circular Adaptive Reading Mode proposal, Dec 28 2026.
 * Upstream: Plasma Browser contributors; Context.dev / Blood Browser contributors.
 * MIT; see repository LICENSE. Deliberately narrower than the external proposal:
 * selected-document reading flow only, no new cards, no keyboard interception, no global API,
 * no page text reads, no page-owned markers, no cross-document auto-apply.
 */
(function(token, expectedUrl) {
  'use strict';
  if (!/^[a-f0-9]{32}$/.test(token) || window.top !== window ||
      location.href !== expectedUrl || !document.documentElement || !document.body ||
      !window.CSS || !CSS.supports('selector(:has(*))') || !window.MutationObserver) {
    return 'blocked';
  }
  var doc = document;
  var marker = 'data-plasma-reading-' + token;
  var styleId = 'plasma-reading-style-' + token;
  // Deliberately reject all ordinary forms, embedded browsing contexts and
  // editable controls (a role=search form with only type=search is permitted).
  // CSS :has stays fail-closed even before the observer's cleanup callback.
  var sensitive =
    'form:not([role="search"]),form[method="post" i],input:not([type="search"]),textarea,select,' +
    'form[action*="login" i],form[action*="signin" i],form[action*="auth" i],' +
    'form[action*="checkout" i],form[action*="payment" i],form[action*="verify" i],' +
    'input[autocomplete*="cc-" i],input[autocomplete~="one-time-code" i],' +
    'input[autocomplete~="current-password" i],input[autocomplete~="new-password" i],input[autocomplete~="username" i],' +
    'button[formaction],iframe,object,embed,dialog[open],[role="dialog"],' +
    '[role="alertdialog"],[aria-modal="true"],[role="application"],' +
    '[contenteditable]:not([contenteditable="false"]),[data-plasma-no-circular]';
  var anchor = 'html:not([data-plasma-no-circular]):not(:has(' + sensitive + ')) ';
  var target = anchor + '[' + marker + ']';
  var cards = [];
  var style = null;
  var observer = null;
  var poll = null;
  var pending = null;
  var active = true;
  var maximum = 64;

  function blocked() {
    return location.href !== expectedUrl || !!doc.querySelector(sensitive);
  }
  function cleanup() {
    if (!active) return;
    active = false;
    if (observer) observer.disconnect();
    if (pending !== null) clearTimeout(pending);
    if (poll !== null) clearInterval(poll);
    window.removeEventListener('pagehide', cleanup);
    window.removeEventListener('popstate', guard);
    window.removeEventListener('hashchange', guard);
    if (style && style.parentNode) style.parentNode.removeChild(style);
    cards.forEach(function(el) {
      if (el.getAttribute(marker) === '1') {
        el.removeAttribute(marker);
      }
    });
    cards = [];
  }
  function guard() {
    if (!active) return false;
    try {
      if (blocked() || (style && !style.isConnected)) {
        cleanup();
        return false;
      }
      return true;
    } catch (_) {
      cleanup();
      return false;
    }
  }
  function mark() {
    if (!guard()) return;
    // The original document remains intact. Mark outer semantic article nodes,
    // not arbitrary divs, buttons, input fields, or nested article duplicates.
    var posts = doc.querySelectorAll('article,[role="article"]');
    for (var i = 0; i < posts.length && cards.length < maximum; i++) {
      var el = posts[i];
      if (el.hasAttribute(marker) || (el.parentElement &&
          el.parentElement.closest('article,[role="article"]'))) continue;
      if (el.closest('form,nav,header,footer,aside,[contenteditable],[role="dialog"]')) continue;
      var rect = el.getBoundingClientRect();
      if (rect.width < 80 || rect.height < 30) continue;
      // No new card, border, background, or overlay. Keep source semantics.
      el.setAttribute(marker, '1');
      cards.push(el);
    }
  }
  try {
    if (blocked() || doc.getElementById(styleId) || doc.querySelector('[' + marker + ']')) {
      return 'blocked';
    }
    mark();
    if (!cards.length) { cleanup(); return 'blocked'; }
    style = doc.createElement('style');
    style.id = styleId;
    style.setAttribute('data-plasma-reading-owner', token);
    style.textContent =
      target + '{max-inline-size:min(100%,76ch);margin-inline:auto;}' +
      target + ' p,' + target + ' li{max-inline-size:68ch;line-height:1.65;overflow-wrap:break-word;}' +
      target + ' h1,' + target + ' h2,' + target + ' h3{line-height:1.25;}' ;
    (doc.head || doc.documentElement).appendChild(style);
    if (!style.sheet) { cleanup(); return 'blocked'; } // e.g. CSP disallows inline styling
    observer = new MutationObserver(function(changes) {
      if (!guard()) return;
      if (pending !== null) return;
      for (var i = 0; i < changes.length; i++) {
        if (changes[i].type === 'childList' && changes[i].addedNodes.length) {
          pending = setTimeout(function() {
            pending = null;
            try { mark(); } catch (_) { cleanup(); }
          }, 150);
          break;
        }
      }
    });
    observer.observe(doc.documentElement, {
      subtree: true, childList: true, attributes: true,
      attributeFilter: ['type','role','aria-modal','open','contenteditable','formaction','action','autocomplete','method','data-plasma-no-circular']
    });
    window.addEventListener('pagehide', cleanup);
    window.addEventListener('popstate', guard);
    window.addEventListener('hashchange', guard);
    // Observe SPA history changes without replacing site history functions.
    poll = setInterval(guard, 500);
    return 'applied';
  } catch (_) {
    cleanup();
    return 'blocked';
  }
})
