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
            html, body { margin: 0; min-height: 100%; background: #07080d; color: #e8e6f2;
              font-family: "Segoe UI", system-ui, sans-serif; }
            body { display: flex; align-items: center; justify-content: center; }
            main { width: min(720px, 92vw); padding: 48px 24px; }
            .orb { width: 84px; height: 84px; border-radius: 50%;
              background: radial-gradient(circle at 35% 30%, #3ee0ff, #b56bff 55%, #1a1030 80%);
              box-shadow: 0 0 48px #b56bff88, 0 0 18px #3ee0ff66; margin-bottom: 24px; }
            h1 { font-weight: 600; letter-spacing: 0.04em; margin: 0 0 8px; }
            p { color: #a7a3bb; line-height: 1.5; }
            .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
              gap: 12px; margin-top: 28px; }
            a.card { display: block; padding: 16px; border-radius: 16px; text-decoration: none;
              color: #f4f1ff; background: #12151f; border: 1px solid #2a2340; }
            a.card:hover { border-color: #3ee0ff; }
            small { color: #7d7894; }
          </style>
        </head>
        <body>
          <main>
            <div class="orb"></div>
            <h1>Plasma Browser</h1>
            <p>Tablet-first browsing for Galaxy Tab S10+ and S12+. Connect the Plasma Engine panel to run headless extract and screenshot jobs.</p>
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
