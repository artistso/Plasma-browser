package com.plasmabrowser.app.browser

/** Optional, restrained reading typography; site controls and colors remain legible.
 * Remove the old scan-line and rectangular glyph frame from already-loaded pages.
 */
object NerdType {
    fun css(
        accentHex: String,
        accentAltHex: String,
        inkHex: String,
        cytoplasmHex: String,
        fontFamily: String,
        enabled: Boolean,
    ): String {
        if (!enabled) return "html,body,button,input,textarea,select{font-family:$fontFamily !important;}"
        return """
            html,body,button,input,textarea,select{font-family:$fontFamily !important;}
            body{letter-spacing:0.008em;text-rendering:optimizeLegibility;}
            h1,h2,h3,h4{letter-spacing:0.015em;}
            a{text-underline-offset:0.16em;}
            ::selection{background:$accentAltHex;color:$cytoplasmHex;}
            mark#plasma-tts-mark{background:$accentAltHex !important;color:$cytoplasmHex !important;}
            #plasma-read-rail{
              pointer-events:none;position:fixed;top:2px;left:0;height:2px;width:0%;
              border-radius:999px;z-index:2147483647;background:$accentHex;opacity:.58;
            }
        """.trimIndent().replace("\n", "")
    }

    fun overlayScript(enabled: Boolean): String {
        val old = """
            ['plasma-nerd-overlay','plasma-glyph-ticks','plasma-read-rail'].forEach(function(id){
              var node=document.getElementById(id);if(node)node.remove();
            });
        """.trimIndent()
        if (!enabled) return "(function(){$old})();"
        return """
            (function(){
              $old
              var rail=document.createElement('div');rail.id='plasma-read-rail';
              (document.body||document.documentElement).appendChild(rail);
              function paint(){
                var el=document.getElementById('plasma-read-rail');if(!el)return;
                var doc=document.documentElement;
                var max=Math.max(1,doc.scrollHeight-window.innerHeight);
                el.style.width=Math.min(100,Math.max(0,window.scrollY/max*100))+'%';
              }
              if(window.__plasmaReadRailHandler)window.removeEventListener('scroll',window.__plasmaReadRailHandler);
              window.__plasmaReadRailHandler=paint;
              window.addEventListener('scroll',paint,{passive:true});paint();
            })();
        """.trimIndent()
    }
}
