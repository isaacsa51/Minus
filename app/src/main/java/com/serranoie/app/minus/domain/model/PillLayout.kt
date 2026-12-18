package com.serranoie.app.minus.domain.model

enum class PillAction(val code: Char) {
    SAVINGS('S'),
    CREDIT('C'),
    RECURRING('R'),
}

data class PillLayout(val slots: List<List<PillAction>>) {

    val actions: Set<PillAction> get() = slots.flatten().toSet()

    val presetIndex: Int? get() = PRESETS.indexOfFirst { it.retain(actions) == this }.takeIf { it >= 0 }

    fun encode(): String = slots.joinToString(SLOT_SEPARATOR) { slot ->
        slot.joinToString(GROUP_SEPARATOR) { it.code.toString() }
    }

    fun without(action: PillAction): PillLayout =
        PillLayout(slots.map { slot -> slot - action }.filter { it.isNotEmpty() })

    fun retain(keep: Set<PillAction>): PillLayout =
        PillLayout(slots.map { slot -> slot.filter { it in keep } }.filter { it.isNotEmpty() })

    fun withPreset(index: Int): PillLayout = PRESETS[index].retain(actions)

    fun toggle(action: PillAction): PillLayout =
        if (action in actions) without(action) else PRESETS[presetIndex ?: 0].retain(actions + action)

    companion object {
        private const val SLOT_SEPARATOR = "|"
        private const val GROUP_SEPARATOR = ","

        val PRESETS: List<PillLayout> =
            listOf("S|C,R", "S|C|R", "R,C|S", "S,C,R").map { requireNotNull(decode(it)) }

        val DEFAULT: PillLayout = PRESETS.first()

        fun decode(raw: String): PillLayout? {
            if (raw.isEmpty()) return PillLayout(emptyList())
            val slots = raw.split(SLOT_SEPARATOR).map { slot ->
                slot.split(GROUP_SEPARATOR).map { code ->
                    PillAction.entries.firstOrNull { it.code.toString() == code } ?: return null
                }
            }
            val actions = slots.flatten()
            val valid = slots.all { it.isNotEmpty() } && actions.size == actions.toSet().size
            return if (valid) PillLayout(slots) else null
        }
    }
}
