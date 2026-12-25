package com.sameerasw.island.sdk

object IslandSchema {
    const val VERSION = 1

    const val SERVICE_ACTION = "com.sameerasw.island.PROVIDER"
    const val META_LABEL = "com.sameerasw.island.provider.label"
    const val META_DESCRIPTION = "com.sameerasw.island.provider.description"
    const val META_PRIORITY = "com.sameerasw.island.provider.priority"
    const val META_SETTINGS_ACTIVITY = "com.sameerasw.island.provider.settings"

    const val DEFAULT_HOST_PACKAGE = "com.sameerasw.essentials"
    const val ISLAND_HOST_PACKAGE = "com.sameerasw.island"
    val TRUSTED_HOST_FINGERPRINTS = mapOf(
        DEFAULT_HOST_PACKAGE to setOf(
            "85aa83a986206e5ba82d2f765c27cb1d14eb754b2150476fa4282aa15a0a1cea",
            "d12baa8855dd7c54044d720d6692ce4a1d1d958a0ca9648be100335b8def4a58",
            "cdee67de78f75fdb9d93e559922451a4b4c81b3e1d464da966e2a1a9258d472e",
        ),
        ISLAND_HOST_PACKAGE to setOf(
            "ad31a3129a575c209f31311fbd468e1ee5934654d4779958a07cc228489040e7",
            "f483412633ae5c9c1fadad55120b685cec2b67f208dc516f061d9f98ca7bcd6e",
            "5a6818d35e4efeb1baa36862663c770da488a91553aa1bd25813e10391b465d4",
        ),
    )
    val ALLOWED_HOSTS = TRUSTED_HOST_FINGERPRINTS.keys
}

object IslandSurfaceKey {
    private const val BRIEF_PREFIX = "brief."

    fun brief(cardKey: String) = BRIEF_PREFIX + cardKey
    fun isBrief(surfaceKey: String) = surfaceKey.startsWith(BRIEF_PREFIX)
    fun briefCard(surfaceKey: String) = surfaceKey.removePrefix(BRIEF_PREFIX)
}

object IslandTone {
    const val ACCENT = "accent"
    const val ALERT = "alert"
    const val NONE = "none"
}

object IslandPlacement {
    const val PINNED = "pinned"
    const val DYNAMIC = "dynamic"
}

object IslandActionType {
    const val NONE = "none"
    const val OPEN_APP = "open_app"
    const val CALLBACK = "callback"
    const val EXPAND_ITEM = "expand_item"
    const val COLLAPSE = "collapse"
}

object HostRequestType {
    const val PEEK = "peek"
    const val EXPAND = "expand"
    const val COLLAPSE = "collapse"
    const val DISMISS = "dismiss"
    const val OPEN_APP = "open_app"
    const val KEEP_ALIVE = "keep_alive"
    const val TEXT_INPUT = "text_input"
    const val RESIZE = "resize"

    const val ARG_DURATION_MS = "duration_ms"
    const val ARG_STICKY = "sticky"
    const val ARG_TARGET = "target"
    const val ARG_ACTIVE = "active"
    const val ARG_HEIGHT_PX = "height_px"
}
