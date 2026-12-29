package com.plasmabrowser.app.browser

object HomePage {
    val html: String = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="utf-8"/>
          <meta name="viewport" content="width=device-width, initial-scale=1"/>
          <title>Plasma Browser</title>
          <style>
            :root { color-scheme: dark; }
            * { box-sizing: border-box; }
            html, body { margin: 0; min-height: 100%; background: #080C12; color: #E6EDF3;
              font-family: system-ui, sans-serif; }
            main { width: min(580px, 92vw); margin: 0 auto; padding: clamp(24px, 5vw, 56px) 20px 54px; text-align: center; }
            .dial { width: clamp(80px, 24vw, 148px); aspect-ratio: 1; border-radius: 50%; margin: 0 auto 24px;
              background: radial-gradient(circle at 38% 29%,rgba(214,240,255,.12),transparent 25%),
                radial-gradient(circle at 52% 48%,#101A25 55%,#243B4B 74%,#0B1018 95%);
              box-shadow: inset 0 0 0 1px #98BCCB66, inset 0 8px 22px #9ED0F226, 0 0 38px #5C9AAD27;
              position: relative; }
            .dial::before { content: ""; position: absolute; inset: 0; padding: 2px; border-radius: 50%;
              background: conic-gradient(from 15deg,#6DADCA66,#A9DDE599,#D1A47C66,#24374644,
                #88B9D577,#E7F6FFDD,#C5A079AA,#6DADCA66);
              -webkit-mask: linear-gradient(#fff 0 0) content-box,linear-gradient(#fff 0 0);
              -webkit-mask-composite: xor; mask-composite: exclude; }
            .dial::after { content: ""; position:absolute; inset:8%; border-radius:50%;
              border-top:1px solid #E6EDF37A; transform:rotate(-32deg); }
            h1 { font-family: Orbitron, system-ui, sans-serif; font-weight: 700;
              letter-spacing: 0.07em; margin: 0 0 10px; font-size: clamp(23px,5vw,34px); color:#E6EDF3; }
            h2 { font-family: system-ui, sans-serif; letter-spacing: 0.04em; color:#BACDD9; font-size: 16px; }
            p, li { color: #A5B3C2; line-height: 1.6; font-size: 15px; }
            .grid { display: flex; flex-wrap: wrap; justify-content:center; gap: 10px; margin-top: 22px; }
            a.card { display:block; min-width:128px; padding:12px 20px; border-radius:999px; text-decoration:none;
              color:#E6EDF3; background:radial-gradient(ellipse at 35% 0%,#86B4CF22,#121923 64%);
              border:1px solid #91BACB50; box-shadow:inset 0 1px 0 #FFFFFF18; text-align:center; }
            a.card:hover, a.card:focus-visible { border-color:#A9DDE5; outline:2px solid #8CBCCF; outline-offset:2px; }
            small { color:#A5B3C2; } .credits { margin-top: 42px; padding-top: 20px; text-align:left; }
            .credits a { color:#A9DDE5; } ul { padding-left:18px; }
                    </style>
        </head>
        <body>
          <main>
            <div class="dial" aria-hidden="true"></div>
            <h1>Plasma Browser</h1>
            <p>A living workspace for the curious. Open a Cell, pull it anywhere, and focus the reading lens. Pan the empty canvas, scale from the lower rim, or pin an instrument in place. Draw with the S-Pen. Your work stays yours.</p>
            <div class="grid">
              <a class="card" href="https://duckduckgo.com"><strong>Search</strong><br><small>DuckDuckGo</small></a>
              <a class="card" href="https://en.wikipedia.org"><strong>Wikipedia</strong><br><small>Encyclopedia</small></a>
              <a class="card" href="https://blood-lang.org"><strong>Blood</strong><br><small>Language</small></a>
              <a class="card" href="https://github.com/artistso/Plasma-browser"><strong>Source</strong><br><small>GitHub</small></a>
            </div>
            ${PlasmaCredits.htmlSection()}
          </main>
        </body>
        </html>
    """.trimIndent()

    fun engineHtml(title: String, body: String): String {
        val safeTitle = title.replace("<", "&lt;")
        val safeBody = body.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        return """
            <!DOCTYPE html>
            <html lang="en"><head><meta charset="utf-8"/>
            <meta name="viewport" content="width=device-width, initial-scale=1"/>
            <title>$safeTitle</title>
            <style>
              body { margin: 0; background: #080C12; color: #D3E5DE; font-family: "Share Tech Mono", ui-monospace, monospace; padding: 28px; }
              h1 { color: #A9DDE5; font-family: Orbitron, sans-serif; letter-spacing: 0.12em; text-transform: uppercase; }
              pre { white-space: pre-wrap; line-height: 1.45; }
            </style></head>
            <body><h1>$safeTitle</h1><pre>$safeBody</pre></body></html>
        """.trimIndent()
    }
}
