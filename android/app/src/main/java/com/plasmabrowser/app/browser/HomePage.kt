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
            html, body { margin: 0; min-height: 100%; background: #07060F; color: #e8f2ff;
              font-family: "Share Tech Mono", ui-monospace, monospace; }
            body { display: flex; align-items: center; justify-content: center; }
            main { width: min(860px, 94vw); padding: 48px 24px 72px; }
            .dial { width: 168px; height: 168px; border-radius: 50%; margin-bottom: 24px;
              background:
                radial-gradient(circle at 50% 50%, #07060F 0 28%, transparent 29%),
                conic-gradient(#00F0FF, #2F7BFF, #00FF9D, #F5E000, #F15A22, #FF2A85, #9D4EDD, #00F0FF);
              box-shadow: 0 0 48px #00F0FF66, 0 0 28px #FF2A8566;
              animation: spin 18s linear infinite; }
            @keyframes spin { to { transform: rotate(360deg); } }
            h1 { font-family: Orbitron, "Share Tech Mono", sans-serif; font-weight: 700;
              letter-spacing: 0.16em; margin: 0 0 8px; text-transform: uppercase;
              background: linear-gradient(90deg, #00F0FF, #F5E000, #FF2A85, #00F0FF);
              background-size: 220% 100%; -webkit-background-clip: text; color: transparent;
              animation: shine 6s linear infinite; }
            @keyframes shine { to { background-position: 220% 50%; } }
            h2 { font-family: Orbitron, sans-serif; letter-spacing: 0.12em; color: #F15A22;
              text-transform: uppercase; font-size: 15px; }
            p, li { color: #9bb0d0; line-height: 1.55; }
            .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
              gap: 12px; margin-top: 28px; }
            a.card { display: block; padding: 16px; border-radius: 999px; text-decoration: none;
              color: #e8f2ff; background: #101428; border: 1px solid #00F0FF55; text-align: center; }
            a.card:hover { border-color: #FF2A85; box-shadow: 0 0 18px #FF2A8544; }
            small { color: #7a9bb8; }
            .credits { margin-top: 42px; padding-top: 18px; border-top: 1px solid #00F0FF33; }
            ul { padding-left: 18px; }
          </style>
        </head>
        <body>
          <main>
            <div class="dial" aria-hidden="true"></div>
            <h1>Plasma Browser</h1>
            <p>A cytoplasm canvas for super nerds. Pinch to zoom, drag empty space to pan, and keep every Cell as a living membrane. Theme pucks recolor the Copic drawing bench. Page text runs Orbitron headings, Share Tech Mono bodies, scanline overlays, and a reading rail.</p>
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
              body { margin: 0; background: #07060F; color: #8DC63F; font-family: "Share Tech Mono", ui-monospace, monospace; padding: 28px; }
              h1 { color: #00F0FF; font-family: Orbitron, sans-serif; letter-spacing: 0.12em; text-transform: uppercase; }
              pre { white-space: pre-wrap; line-height: 1.45; }
            </style></head>
            <body><h1>$safeTitle</h1><pre>$safeBody</pre></body></html>
        """.trimIndent()
    }
}
