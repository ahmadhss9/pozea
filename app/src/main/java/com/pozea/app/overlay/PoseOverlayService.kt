package com.pozea.app.overlay

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

/** Minimal service boundary for the independent floating guide. Controls and rendering are added next. */
class PoseOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var view: TextView? = null
    override fun onCreate() { super.onCreate(); windowManager = getSystemService(WINDOW_SERVICE) as WindowManager; view = TextView(this).apply { text = "POZEA"; setTextColor(Color.WHITE); setBackgroundColor(Color.argb(150, 25, 25, 25)); setPadding(24, 12, 24, 12) }; windowManager?.addView(view, WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.CENTER }) }
    override fun onDestroy() { view?.let { windowManager?.removeView(it) }; view = null; windowManager = null; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
