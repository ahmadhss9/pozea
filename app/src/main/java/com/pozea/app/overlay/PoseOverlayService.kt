package com.pozea.app.overlay

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import android.view.MotionEvent

/** Minimal service boundary for the independent floating guide. Controls and rendering are added next. */
class PoseOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var view: TextView? = null
    override fun onCreate() { super.onCreate(); windowManager = getSystemService(WINDOW_SERVICE) as WindowManager; val params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.CENTER }; view = TextView(this).apply { text = "POZEA\nDrag me"; setTextColor(Color.WHITE); setBackgroundColor(Color.argb(150, 25, 25, 25)); setPadding(24, 12, 24, 12); var downX = 0f; var downY = 0f; setOnTouchListener { _, event -> when (event.action) { MotionEvent.ACTION_DOWN -> { downX = event.rawX - params.x; downY = event.rawY - params.y; true }; MotionEvent.ACTION_MOVE -> { params.x = (event.rawX - downX).toInt(); params.y = (event.rawY - downY).toInt(); windowManager?.updateViewLayout(this, params); true }; else -> false } } }; windowManager?.addView(view, params) }
    override fun onDestroy() { view?.let { windowManager?.removeView(it) }; view = null; windowManager = null; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
