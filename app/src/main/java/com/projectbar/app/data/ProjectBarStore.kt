package com.projectbar.app.data

import android.content.Context
import com.projectbar.app.calculator.CalculatorState

enum class Tool { NONE, CALCULATOR }

/** Lightweight SharedPreferences persistence so state survives process death. */
object ProjectBarStore {
    private const val PREFS = "project_bar_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_TOOL = "active_tool"
    private const val KEY_EXPR = "calc_expression"
    private const val KEY_HISTORY = "calc_history"
    private const val KEY_EVALUATED = "calc_evaluated"
    private const val KEY_ERROR = "calc_error"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun activeTool(context: Context): Tool =
        runCatching { Tool.valueOf(prefs(context).getString(KEY_TOOL, Tool.NONE.name)!!) }
            .getOrDefault(Tool.NONE)

    fun setActiveTool(context: Context, tool: Tool) {
        prefs(context).edit().putString(KEY_TOOL, tool.name).apply()
    }

    @Synchronized
    fun loadCalculator(context: Context): CalculatorState {
        val p = prefs(context)
        return CalculatorState(
            expression = p.getString(KEY_EXPR, "") ?: "",
            history = p.getString(KEY_HISTORY, "") ?: "",
            justEvaluated = p.getBoolean(KEY_EVALUATED, false),
            error = p.getString(KEY_ERROR, null)
        )
    }

    @Synchronized
    fun saveCalculator(context: Context, state: CalculatorState) {
        prefs(context).edit()
            .putString(KEY_EXPR, state.expression)
            .putString(KEY_HISTORY, state.history)
            .putBoolean(KEY_EVALUATED, state.justEvaluated)
            .putString(KEY_ERROR, state.error)
            .apply()
    }
}
