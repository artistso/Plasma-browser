package com.plasmabrowser.app.browser

/**
 * Optional circular restyle of page-internal UI.
 *
 * Safety rules:
 * - Off by default.
 * - Only border-radius / overflow on eligible controls.
 * - Never restyles canvas, video, audio, iframe, svg, WebGL hosts, or ARIA applications.
 * - Reversible without reload.
 * - Injection failures fail closed and leave the page untouched.
 */
object CircularRestyle {
    const val STYLE_ID = "plasma-circular-restyle"
    const val FLAG = "__plasmaCircularRestyle"

    val SKIP_TAGS: Set<String> = setOf(
        "canvas", "video", "audio", "iframe", "svg", "object", "embed",
        "source", "track", "map", "area", "script", "style", "link", "meta",
    )

    val SKIP_ROLES: Set<String> = setOf(
        "application", "graphics-document", "graphics-object", "graphics-symbol",
    )

    fun css(): String = """
        html[$FLAG="on"] button:not([data-plasma-skip]),
        html[$FLAG="on"] input:not([type=hidden]):not([type=checkbox]):not([type=radio]):not([data-plasma-skip]),
        html[$FLAG="on"] select:not([data-plasma-skip]),
        html[$FLAG="on"] textarea:not([data-plasma-skip]),
        html[$FLAG="on"] [role=button]:not([data-plasma-skip]),
        html[$FLAG="on"] [role=tab]:not([data-plasma-skip]),
        html[$FLAG="on"] img[data-plasma-avatar],
        html[$FLAG="on"] [data-plasma-badge] {
          border-radius: 999px !important;
        }
        html[$FLAG="on"] article:not([data-plasma-skip]),
        html[$FLAG="on"] [role=article]:not([data-plasma-skip]),
        html[$FLAG="on"] [data-plasma-card] {
          border-radius: 28px !important;
        }
        html[$FLAG="on"] canvas,
        html[$FLAG="on"] video,
        html[$FLAG="on"] audio,
        html[$FLAG="on"] iframe,
        html[$FLAG="on"] svg,
        html[$FLAG="on"] object,
        html[$FLAG="on"] embed {
          border-radius: 0 !important;
        }
    """.trimIndent().replace("\n", "")

    fun shouldSkip(tag: String, role: String?, contentEditable: Boolean, widthPx: Int, heightPx: Int): Boolean {
        val normalized = tag.lowercase()
        if (normalized in SKIP_TAGS) return true
        if (role != null && role.lowercase() in SKIP_ROLES) return true
        if (contentEditable) return true
        if (widthPx in 1..7 || heightPx in 1..7) return true
        return false
    }

    fun applyScript(): String {
        val css = css().replace("\\", "\\\\").replace("'", "\\'")
        return """
            (function(){
              try {
                if (!document || !document.documentElement) return 'blocked';
                var root = document.documentElement;
                root.setAttribute('$FLAG','on');
                var style = document.getElementById('$STYLE_ID');
                if (!style) {
                  style = document.createElement('style');
                  style.id = '$STYLE_ID';
                  (document.head || root).appendChild(style);
                }
                style.textContent = '$css';
                var skipTags = {canvas:1,video:1,audio:1,iframe:1,svg:1,object:1,embed:1};
                var nodes = document.querySelectorAll('button,input,select,textarea,[role=button],[role=tab],article,[role=article],img');
                for (var i = 0; i < nodes.length; i++) {
                  var el = nodes[i];
                  var tag = (el.tagName || '').toLowerCase();
                  var role = (el.getAttribute('role') || '').toLowerCase();
                  var editable = el.isContentEditable;
                  var rect = el.getBoundingClientRect ? el.getBoundingClientRect() : {width:16,height:16};
                  if (skipTags[tag] || role === 'application' || editable || (rect.width > 0 && rect.width < 8) || (rect.height > 0 && rect.height < 8)) {
                    el.setAttribute('data-plasma-skip','1');
                    continue;
                  }
                  if (tag === 'img') {
                    var round = Math.abs(rect.width - rect.height) < 4 && rect.width >= 16 && rect.width <= 128;
                    if (round) el.setAttribute('data-plasma-avatar','1');
                    else el.setAttribute('data-plasma-skip','1');
                  }
                }
                return 'applied';
              } catch (err) {
                try {
                  var leftover = document.getElementById('$STYLE_ID');
                  if (leftover) leftover.remove();
                  if (document.documentElement) document.documentElement.removeAttribute('$FLAG');
                } catch (ignore) {}
                return 'blocked';
              }
            })();
        """.trimIndent()
    }

    fun revertScript(): String = """
        (function(){
          try {
            var style = document.getElementById('$STYLE_ID');
            if (style) style.remove();
            if (document.documentElement) document.documentElement.removeAttribute('$FLAG');
            var marked = document.querySelectorAll('[data-plasma-skip],[data-plasma-avatar],[data-plasma-badge],[data-plasma-card]');
            for (var i = 0; i < marked.length; i++) {
              marked[i].removeAttribute('data-plasma-skip');
              marked[i].removeAttribute('data-plasma-avatar');
              marked[i].removeAttribute('data-plasma-badge');
              marked[i].removeAttribute('data-plasma-card');
            }
            return 'reverted';
          } catch (err) {
            return 'blocked';
          }
        })();
    """.trimIndent()

    fun scriptFor(enabled: Boolean): String = if (enabled) applyScript() else revertScript()
}
