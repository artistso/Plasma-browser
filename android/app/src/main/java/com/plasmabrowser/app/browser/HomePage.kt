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
            html, body { margin: 0; min-height: 100%; background: #050B14; color: #e8f2ff;
              font-family: "Segoe UI", system-ui, sans-serif; }
            body { display: flex; align-items: center; justify-content: center; }
            main { width: min(720px, 92vw); padding: 48px 24px; }
            .orb { width: 84px; height: 84px; border-radius: 50%;
              background: radial-gradient(circle at 35% 30%, #00F0FF, #0A1C33 70%);
              box-shadow: 0 0 48px #00F0FF88, 0 0 18px #9D4EDD66; margin-bottom: 24px; }
            h1 { font-weight: 600; letter-spacing: 0.04em; margin: 0 0 8px; }
            p { color: #8eadc9; line-height: 1.5; }
            .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
              gap: 12px; margin-top: 28px; }
            a.card { display: block; padding: 16px; border-radius: 999px; text-decoration: none;
              color: #e8f2ff; background: #0a1c33; border: 1px solid #00F0FF55; text-align: center; }
            a.card:hover { border-color: #00F0FF; }
            small { color: #7a9bb8; }
          </style>
        </head>
        <body>
          <main>
            <div class="orb"></div>
            <h1>Plasma Browser</h1>
            <p>An infinite cytoplasm canvas. Pinch to zoom, drag empty space to pan, and keep every Cell as a living membrane on the canvas. Double-tap a Cell rim to morph between a circle and a reachable pod.</p>
            <div class="grid">
              <a class="card" href="https://duckduckgo.com"><strong>Search</strong><br><small>DuckDuckGo</small></a>
              <a class="card" href="https://en.wikipedia.org"><strong>Wikipedia</strong><br><small>Encyclopedia</small></a>
              <a class="card" href="https://developer.android.com"><strong>Android</strong><br><small>Developers</small></a>
              <a class="card" href="https://news.ycombinator.com"><strong>News</strong><br><small>Hacker News</small></a>
            </div>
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
              body { margin: 0; background: #050B14; color: #00FF9D; font-family: ui-monospace, monospace; padding: 28px; }
              h1 { color: #00F0FF; font-family: system-ui, sans-serif; }
              pre { white-space: pre-wrap; line-height: 1.45; }
            </style></head>
            <body><h1>$safeTitle</h1><pre>$safeBody</pre></body></html>
        """.trimIndent()
    }
}
