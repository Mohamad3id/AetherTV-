package com.example.ui.screensaver

import android.service.dreams.DreamService
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.os.Handler
import android.os.Looper
import com.example.R

/**
 * Android TV / Google TV DreamService allowing users to select AetherTV
 * directly as the system screensaver displaying latest additions.
 */
class AetherDreamService : DreamService() {
    private val handler = Handler(Looper.getMainLooper())
    private val artworks = intArrayOf(
        R.drawable.img_hero_showcase_1798166184874,
        R.drawable.img_poster_action_1798166184304,
        R.drawable.img_poster_drama_1798166185148,
        R.drawable.img_poster_live_1798166184818
    )
    private var idx = 0
    private var imageView: ImageView? = null

    private val cycleRunnable = object : Runnable {
        override fun run() {
            idx = (idx + 1) % artworks.size
            imageView?.setImageResource(artworks[idx])
            handler.postDelayed(this, 8000L)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true

        val root = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#07080C")) }
        val img = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(artworks[0])
        }
        imageView = img
        root.addView(img, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))

        val label = TextView(this).apply {
            text = "AetherTV • Latest Additions"
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(12f, 0f, 4f, Color.BLACK)
            setPadding(48, 48, 48, 48)
        }
        root.addView(label, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.START
        ))

        setContentView(root)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        handler.postDelayed(cycleRunnable, 8000L)
    }

    override fun onDreamingStopped() {
        handler.removeCallbacks(cycleRunnable)
        super.onDreamingStopped()
    }
}
