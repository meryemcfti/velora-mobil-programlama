package com.velora.app

import android.app.Activity
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

private fun kaydirmaBul(view: View): ScrollView? {
    if (view is ScrollView) return view
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            kaydirmaBul(view.getChildAt(i))?.let { return it }
        }
    }
    return null
}

fun Activity.veloraYenileme(
    mesgul: () -> Boolean,
    yenile: () -> Unit
) {
    val kok = findViewById<ViewGroup>(android.R.id.content)
    val scroll = kaydirmaBul(kok) ?: return
    val parent = scroll.parent as? ViewGroup ?: return

    if (parent is SwipeRefreshLayout) return

    val index = parent.indexOfChild(scroll)
    val params = scroll.layoutParams

    parent.removeView(scroll)

    val swipe = SwipeRefreshLayout(this).apply {
        setColorSchemeColors(Color.parseColor("#526D5B"))
        setProgressBackgroundColorSchemeColor(
            Color.parseColor("#FAF8F3")
        )
        fitsSystemWindows = scroll.fitsSystemWindows
        setOnChildScrollUpCallback { _, _ ->
            scroll.canScrollVertically(-1) || mesgul()
        }
    }

    scroll.fitsSystemWindows = false

    swipe.addView(
        scroll,
        ViewGroup.LayoutParams(-1, -1)
    )

    parent.addView(swipe, index, params)

    swipe.setOnRefreshListener {
        if (mesgul() || isFinishing || isDestroyed ||
            !OturumYoneticisi.oturumVarMi()) {
            swipe.isRefreshing = false
        } else {
            yenile()
            val kontrol = object : Runnable {
                override fun run() {
                    if (isFinishing || isDestroyed ||
                        !swipe.isAttachedToWindow || !mesgul()) {
                        swipe.isRefreshing = false
                    } else {
                        swipe.postDelayed(this, 150)
                    }
                }
            }
            swipe.post(kontrol)
        }
    }
}
