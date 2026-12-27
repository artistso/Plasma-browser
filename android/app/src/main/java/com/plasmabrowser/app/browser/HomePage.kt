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
            html, body { margin: 0; min-height: 100%; background: #04101f; color: #e8f2ff;
              font-family: "Segoe UI", system-ui, sans-serif; }
            body { display: flex; align-items: center; justify-content: center; }
            main { width: min(720px, 92vw); padding: 48px 24px; }
            .orb { width: 84px; height: 84px; border-radius: 50%;
              background: radial-gradient(circle at 35% 30%, #7ec8ff, #2f7bff 55%, #04101f 80%);
              box-shadow: 0 0 48px #2f7bff88, 0 0 18px #7ec8ff66; margin-bottom: 24px; }
            h1 { font-weight: 600; letter-spacing: 0.04em; margin: 0 0 8px; }
            p { color: #8eadc9; line-height: 1.5; }
            .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
              gap: 12px; margin-top: 28px; }
            a.card { display: block; padding: 16px; border-radius: 16px; text-decoration: none;
              color: #e8f2ff; background: #0a1c33; border: 1px solid #1e4a7a; }
            a.card:hover { border-color: #7ec8ff; }
            small { color: #7a9bb8; }
          </style>
        </head>
        <body>
          <main>
            <div class="orb"></div>
            <h1>Plasma Browser</h1>
            <p>An infinite canvas browser. Pinch to zoom, drag empty space to pan, and keep every tab as a window on the canvas.</p>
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
}
