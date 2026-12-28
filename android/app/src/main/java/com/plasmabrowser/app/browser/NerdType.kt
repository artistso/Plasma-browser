package com.plasmabrowser.app.browser

object NerdType {
    fun css(
        accentHex: String,
        accentAltHex: String,
        inkHex: String,
        cytoplasmHex: String,
        fontFamily: String,
        enabled: Boolean,
    ): String {
        if (!enabled) {
            return "html,body,button,input,textarea,select{font-family:$fontFamily !important;}"
        }
        return """
            html,body,button,input,textarea,select{font-family:$fontFamily !important;}
            html{scroll-behavior:smooth;}
            body{
              letter-spacing:0.012em;
              text-rendering:optimizeLegibility;
            }
            p,li,blockquote,td,th{
              animation:plasmaInkIn 720ms ease both;
            }
            h1,h2,h3,h4{
              font-family:'Orbitron','Share Tech Mono',$fontFamily !important;
              letter-spacing:0.08em;
              text-transform:uppercase;
              background-image:linear-gradient(90deg,$accentHex,$inkHex,$accentAltHex,$accentHex);
              background-size:220% 100%;
              -webkit-background-clip:text;
              background-clip:text;
              color:transparent !important;
              animation:plasmaHeadingShift 7s linear infinite, plasmaInkIn 640ms ease both;
              text-shadow:0 0 18px ${accentHex}55;
            }
            a{
              color:$accentHex !important;
              text-decoration:none !important;
              background-image:linear-gradient(90deg,$accentHex,$accentAltHex);
              background-repeat:no-repeat;
              background-size:0% 2px;
              background-position:0 100%;
              animation:plasmaLinkDraw 1.8s ease infinite alternate;
            }
            ::selection{
              background:$accentAltHex;
              color:$cytoplasmHex;
              text-shadow:0 0 12px $accentHex;
            }
            mark#plasma-tts-mark{
              background:$accentAltHex !important;
              color:$cytoplasmHex !important;
              box-shadow:0 0 16px $accentHex;
            }
            @keyframes plasmaHeadingShift{
              0%{background-position:0% 50%;}
              100%{background-position:220% 50%;}
            }
            @keyframes plasmaInkIn{
              from{opacity:0.15; transform:translateY(6px); filter:blur(2px);}
              to{opacity:1; transform:none; filter:none;}
            }
            @keyframes plasmaLinkDraw{
              from{background-size:8% 2px;}
              to{background-size:100% 2px;}
            }
            @keyframes plasmaScan{
              from{transform:translateY(-12%);}
              to{transform:translateY(12%);}
            }
            #plasma-nerd-overlay{
              pointer-events:none;
              position:fixed;
              inset:0;
              z-index:2147483646;
              background:
                repeating-linear-gradient(
                  to bottom,
                  transparent 0 3px,
                  ${accentHex}10 3px 4px
                );
              mix-blend-mode:screen;
              animation:plasmaScan 9s linear infinite alternate;
            }
            #plasma-read-rail{
              pointer-events:none;
              position:fixed;
              top:0; left:0;
              height:3px;
              width:0%;
              z-index:2147483647;
              background:linear-gradient(90deg,$accentHex,$accentAltHex,$inkHex);
              box-shadow:0 0 12px $accentHex;
            }
            #plasma-glyph-ticks{
              pointer-events:none;
              position:fixed;
              inset:8px;
              z-index:2147483645;
              border:1px solid ${accentHex}33;
              box-shadow:inset 0 0 40px ${accentAltHex}14;
            }
        """.trimIndent().replace("\n", "")
    }

    fun overlayScript(enabled: Boolean): String {
        if (!enabled) {
            return """
                (function(){
                  ['plasma-nerd-overlay','plasma-read-rail','plasma-glyph-ticks'].forEach(function(id){
                    var node = document.getElementById(id);
                    if (node) node.remove();
                  });
                })();
            """.trimIndent()
        }
        return """
            (function(){
              function ensure(id){
                var node = document.getElementById(id);
                if (!node) {
                  node = document.createElement('div');
                  node.id = id;
                  (document.body || document.documentElement).appendChild(node);
                }
                return node;
              }
              ensure('plasma-nerd-overlay');
              ensure('plasma-glyph-ticks');
              var rail = ensure('plasma-read-rail');
              function paint(){
                var doc = document.documentElement;
                var max = Math.max(1, doc.scrollHeight - window.innerHeight);
                var pct = Math.min(100, Math.max(0, (window.scrollY / max) * 100));
                rail.style.width = pct + '%';
              }
              if (!window.__plasmaNerdScroll) {
                window.__plasmaNerdScroll = true;
                window.addEventListener('scroll', paint, {passive:true});
              }
              paint();
            })();
        """.trimIndent()
    }
}
