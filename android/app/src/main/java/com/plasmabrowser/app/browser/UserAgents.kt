package com.plasmabrowser.app.browser

object UserAgents {
    const val DESKTOP =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36 PlasmaBrowser/0.1"

    fun mobile(defaultUa: String): String {
        return if (defaultUa.contains("PlasmaBrowser")) defaultUa else "$defaultUa PlasmaBrowser/0.1"
    }
}
