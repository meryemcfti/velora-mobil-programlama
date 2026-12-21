package com.velora.app

import android.content.Context
import android.content.res.ColorStateList
import androidx.core.content.res.ResourcesCompat
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

internal fun Context.veloraDp(deger: Int): Int =
    (deger * resources.displayMetrics.density + 0.5f).toInt()

internal fun LinearLayout.veloraKartDuzeni() {
    orientation = LinearLayout.VERTICAL
    val p = context.veloraDp(18)
    setPadding(p, p, p, p)
    background = ContextCompat.getDrawable(context, R.drawable.velora_v2_card)
    layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
        bottomMargin = context.veloraDp(12)
    }
}

internal fun TextView.veloraBaslik() {
    typeface = ResourcesCompat.getFont(context, R.font.velora_inter_bold)
    setTextColor(ContextCompat.getColor(context, R.color.velora_ink))
    setLineSpacing(context.veloraDp(2).toFloat(), 1f)
}

internal fun veloraKartButonu(ctx: Context): MaterialButton =
    MaterialButton(ctx).apply {
        isAllCaps = false
        cornerRadius = ctx.veloraDp(16)
        minHeight = ctx.veloraDp(52)
        minimumHeight = ctx.veloraDp(52)
        textSize = 15f
        typeface = ResourcesCompat.getFont(ctx, R.font.velora_inter_bold)
        backgroundTintList = ContextCompat.getColorStateList(ctx, R.color.velora_v2_tonal_tint)
        setTextColor(ContextCompat.getColorStateList(ctx, R.color.velora_outline_text))
        strokeWidth = 0
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = ctx.veloraDp(5)
        }
    }

internal fun MaterialButton.veloraTehlikeliEylem() {
    backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.velora_surface))
    setTextColor(ContextCompat.getColor(context, R.color.velora_error))
    strokeWidth = 0
}

internal fun MaterialButton.veloraAnaEylem() {
    backgroundTintList = ContextCompat.getColorStateList(context, R.color.velora_button_tint)
    setTextColor(ContextCompat.getColorStateList(context, R.color.velora_button_text))
    iconTint = ContextCompat.getColorStateList(context, R.color.velora_button_text)
    strokeWidth = 0
}

internal fun MaterialButton.veloraIkincilEylem() {
    backgroundTintList = ContextCompat.getColorStateList(context, R.color.velora_v2_tonal_tint)
    setTextColor(ContextCompat.getColorStateList(context, R.color.velora_outline_text))
    iconTint = ContextCompat.getColorStateList(context, R.color.velora_outline_text)
    strokeWidth = 0
}

internal fun veloraBilgiSatiri(ctx: Context, ad: String, deger: String): LinearLayout =
    LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, ctx.veloraDp(9), 0, ctx.veloraDp(9))
        addView(TextView(ctx).apply {
            text = ad
            textSize = 15f
            setTextColor(ContextCompat.getColor(ctx, R.color.velora_muted))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(TextView(ctx).apply {
            text = deger
            textSize = 14f
            gravity = Gravity.END
            typeface = ResourcesCompat.getFont(ctx, R.font.velora_inter_bold)
            setTextColor(ContextCompat.getColor(ctx, R.color.velora_primary))
            setPadding(ctx.veloraDp(10), ctx.veloraDp(7), ctx.veloraDp(10), ctx.veloraDp(7))
            background = ContextCompat.getDrawable(ctx, R.drawable.velora_v2_sage)
        }, LinearLayout.LayoutParams(0, -2, 1f))
    }

internal fun veloraOzet(ctx: Context, vararg degerler: Pair<String, String>): LinearLayout =
    LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(ctx.veloraDp(8), ctx.veloraDp(14), ctx.veloraDp(8), ctx.veloraDp(14))
        background = ContextCompat.getDrawable(ctx, R.drawable.velora_v2_sage)
        for ((ad, deger) in degerler) {
            addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(ctx.veloraDp(3), 0, ctx.veloraDp(3), 0)
                addView(TextView(ctx).apply {
                    text = deger
                    textSize = 28f
                    veloraBaslik()
                    gravity = Gravity.CENTER
                })
                addView(TextView(ctx).apply {
                    text = ad
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setTextColor(ContextCompat.getColor(ctx, R.color.velora_muted))
                })
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }
