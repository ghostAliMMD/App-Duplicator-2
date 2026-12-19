package top.niunaijun.blackboxa.spaces

import android.content.Context
import android.graphics.drawable.GradientDrawable

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

fun roundBg(ctx: Context, fill: Int, stroke: Int = 0, strokeDp: Int = 0, radiusDp: Int = 14): GradientDrawable {
    val g = GradientDrawable()
    g.setColor(fill)
    g.cornerRadius = ctx.dp(radiusDp).toFloat()
    if (strokeDp > 0) g.setStroke(ctx.dp(strokeDp), stroke)
    return g
}
