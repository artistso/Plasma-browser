package com.plasmabrowser.app.browser

data class CreditLink(
    val label: String,
    val href: String,
    val note: String,
)

object PlasmaCredits {
    const val HEADING = "Credits, cats, and the people who made the substrate"

    val dedications: List<String> = listOf(
        "Two kitty cats keep this canvas honest: the sonshine, Pumpkin Patch, and the universe, Fiona's Apples.",
        "Blood, the language, was created by Kit Langton and the Anomaly / anomalyco contributors.",
        "Blood Browser was created by Yahia Bakour and Context.dev, with Blood Browser contributors.",
        "The bugs I call Earth still crawl through every Cell.",
        "Arena AI, Grok Bot, and GitHub are in the room with us.",
        "Plasma Browser is drawn by Steven Owens / artistso / soquarky, from Ocean Shores.",
    )

    val socials: List<CreditLink> = listOf(
        CreditLink("GitHub · artistso", "https://github.com/artistso", "Studio repos"),
        CreditLink("Plasma Browser", "https://github.com/artistso/Plasma-browser", "This canvas"),
        CreditLink("soquarky.com", "https://www.soquarky.com", "Home site"),
        CreditLink("X · @soquarky", "https://x.com/soquarky", "Social"),
        CreditLink("Blood language", "https://blood-lang.org", "Kit Langton / Anomaly"),
        CreditLink("anomalyco/blood", "https://github.com/anomalyco/blood", "Language source"),
        CreditLink("Blood Browser", "https://github.com/context-dot-dev/blood-browser", "Yahia Bakour / Context.dev"),
        CreditLink("Context.dev", "https://www.context.dev", "Original browser makers"),
        CreditLink("Arena AI", "https://arena.ai", "Arena"),
        CreditLink("Grok", "https://grok.com", "Grok Bot"),
        CreditLink("GitHub", "https://github.com", "Where the APK builds"),
    )

    fun htmlSection(): String {
        val notes = dedications.joinToString("") { "<li>$it</li>" }
        val links = socials.joinToString("") { link ->
            """<a class="card" href="${link.href}"><strong>${link.label}</strong><br><small>${link.note}</small></a>"""
        }
        return """
            <section class="credits">
              <h2>$HEADING</h2>
              <ul>$notes</ul>
              <div class="grid">$links</div>
            </section>
        """.trimIndent()
    }
}
