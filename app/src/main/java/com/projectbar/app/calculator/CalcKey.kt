package com.projectbar.app.calculator

/** Every calculator button. Each one gets its own broadcast action + request code. */
enum class CalcKey(val token: String) {
    D0("0"), D1("1"), D2("2"), D3("3"), D4("4"),
    D5("5"), D6("6"), D7("7"), D8("8"), D9("9"),
    DOT("."),
    ADD("+"), SUB("−"), MUL("×"), DIV("÷"),
    EQUALS("="), AC("AC"), DEL("DEL");

    val action: String get() = ACTION_PREFIX + name
    val isDigit: Boolean get() = ordinal <= D9.ordinal

    companion object {
        const val ACTION_PREFIX = "com.projectbar.app.action.KEY_"

        fun fromAction(action: String?): CalcKey? =
            values().firstOrNull { it.action == action }
    }
}
