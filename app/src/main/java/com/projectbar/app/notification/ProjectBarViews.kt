package com.projectbar.app.notification

import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.projectbar.app.R
import com.projectbar.app.calculator.CalcKey
import com.projectbar.app.calculator.CalculatorState
import com.projectbar.app.data.Tool

/** Builds the two RemoteViews layouts from the current state. No logic lives in the XML. */
object ProjectBarViews {

    private val keyViews = mapOf(
        CalcKey.D0 to R.id.key_0, CalcKey.D1 to R.id.key_1, CalcKey.D2 to R.id.key_2,
        CalcKey.D3 to R.id.key_3, CalcKey.D4 to R.id.key_4, CalcKey.D5 to R.id.key_5,
        CalcKey.D6 to R.id.key_6, CalcKey.D7 to R.id.key_7, CalcKey.D8 to R.id.key_8,
        CalcKey.D9 to R.id.key_9, CalcKey.DOT to R.id.key_dot,
        CalcKey.ADD to R.id.key_add, CalcKey.SUB to R.id.key_sub,
        CalcKey.MUL to R.id.key_mul, CalcKey.DIV to R.id.key_div,
        CalcKey.EQUALS to R.id.key_equals, CalcKey.AC to R.id.key_ac, CalcKey.DEL to R.id.key_del
    )

    fun collapsed(context: Context, tool: Tool, calc: CalculatorState): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.notification_project_bar_collapsed)
        val calculatorActive = tool == Tool.CALCULATOR

        val subtitle = when {
            !calculatorActive -> context.getString(R.string.collapsed_hint)
            calc.expression.isEmpty() && calc.error == null -> context.getString(R.string.collapsed_calculator_ready)
            else -> context.getString(R.string.collapsed_calculator_value, fit(calc.display, 14))
        }
        rv.setTextViewText(R.id.pb_subtitle, subtitle)

        // Calculator: the only functional child control, with its own PendingIntent.
        rv.setInt(
            R.id.tool_calculator, "setBackgroundResource",
            if (calculatorActive) R.drawable.bg_tool_active else R.drawable.bg_tool
        )
        rv.setInt(
            R.id.tool_calculator_icon, "setColorFilter",
            ContextCompat.getColor(
                context,
                if (calculatorActive) R.color.pb_tool_active_icon else R.color.pb_tool_icon
            )
        )
        rv.setOnClickPendingIntent(R.id.tool_calculator, ProjectBarIntents.toolCalculator(context))

        // Search and Voice: visibly inactive placeholders, deliberately no click handlers.
        return rv
    }

    fun expanded(context: Context, calc: CalculatorState): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.notification_project_bar_expanded)
        rv.setTextViewText(R.id.calc_display, fit(calc.display, 18))
        rv.setTextViewText(R.id.calc_history, fit(calc.history, 26))
        for ((key, viewId) in keyViews) {
            rv.setOnClickPendingIntent(viewId, ProjectBarIntents.key(context, key))
        }
        return rv
    }

    /** Keeps long values inside the display; the layout also auto-sizes its text. */
    private fun fit(text: String, max: Int): String =
        if (text.length <= max) text else "…" + text.takeLast(max - 1)
}
