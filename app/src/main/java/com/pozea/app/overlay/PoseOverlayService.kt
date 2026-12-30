package com.pozea.app.overlay

import android.app.*
import android.content.Intent
import android.graphics.*
import android.provider.Settings
import android.view.*
import android.widget.*
import kotlinx.coroutines.*
import com.pozea.app.Library

import java.io.File

class PoseOverlayService:Service() {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main)
    private val wm by lazy { getSystemService(WindowManager::class.java) }
    private val prefs by lazy { getSharedPreferences("guide",0) }
    private var opacityListener:android.content.SharedPreferences.OnSharedPreferenceChangeListener?=null
    private val views=mutableListOf<View>()
    override fun onBind(intent:Intent?)=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("guide","Pose guide",NotificationManager.IMPORTANCE_LOW))
        val stop=PendingIntent.getService(this,0,Intent(this,javaClass).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)
        startForeground(1,Notification.Builder(this,"guide").setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("POZEA guide").addAction(Notification.Action.Builder(
                android.graphics.drawable.Icon.createWithResource(this,android.R.drawable.ic_delete),"Close",stop).build()).build())
        scope.coroutineContext.cancelChildren()
        clear()
        val name=intent?.getStringExtra("photo")
        if(name==null || !Settings.canDrawOverlays(this)) stopSelf()
        else scope.launch {
            try {
                val library=Library(applicationContext)
                val file=File(library.folder,name)
                val bitmap=withContext(Dispatchers.IO) { requireNotNull(BitmapFactory.decodeFile(file.path)) }
                show(bitmap)
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) { stopSelfResult(startId) }
        }
        return START_NOT_STICKY
    }
    private fun params()=WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.LEFT }
    private fun show(image:Bitmap) {
        val screen=resources.displayMetrics
        val guide=ImageView(this).apply {
            scaleType=ImageView.ScaleType.FIT_CENTER
            setImageBitmap(image)
        }
        val p=params().apply {
            flags=flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            alpha=prefs.getInt("opacity",25).coerceIn(10,100)/100f
            width=minOf(screen.widthPixels*3/4,screen.heightPixels*image.width/image.height*2/3)
            height=maxOf(1,width*image.height/image.width)
            x=(screen.widthPixels-width)/2
            y=screen.heightPixels/8
        }
        wm.addView(guide,p)
        views.add(guide)
        val m=params().apply { y=80 }
        val menu=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        val controls=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            visibility=View.GONE
            setBackgroundColor(Color.rgb(255,245,233))
        }
        val label=TextView(this).apply {
            setTextColor(Color.BLACK)
            setPadding(20,14,20,4)
            text="Opacity  "+prefs.getInt("opacity",25)+"%"
        }
        controls.addView(label)
        val slider=SeekBar(this).apply {
            min=10
            max=100
            progress=prefs.getInt("opacity",25)
            setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(bar:SeekBar) {}
                override fun onStopTrackingTouch(bar:SeekBar) {}
                override fun onProgressChanged(bar:SeekBar,value:Int,user:Boolean) {
                    if(user) prefs.edit().putInt("opacity",value).apply()
                }
            })
        }
        controls.addView(slider,(214*screen.density).toInt(),(48*screen.density).toInt())
        opacityListener=android.content.SharedPreferences.OnSharedPreferenceChangeListener { store,key ->
            if(key=="opacity" && guide.isAttachedToWindow) {
                val value=store.getInt("opacity",25)
                p.alpha=value/100f
                slider.progress=value
                label.text="Opacity  $value%"
                wm.updateViewLayout(guide,p)
            }
        }.also { prefs.registerOnSharedPreferenceChangeListener(it) }
        val actions=LinearLayout(this)
        actions.addView(Button(this).apply {
            text="Hide"
            setOnClickListener {
                guide.visibility=if(guide.isShown) View.GONE else View.VISIBLE
                text=if(guide.isShown) "Hide" else "Show"
            }
        })
        actions.addView(Button(this).apply { text="Close"; setOnClickListener { stopSelf() } })
        controls.addView(actions)
        val handle=ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_gallery)
            background=android.graphics.drawable.GradientDrawable().apply {
                shape=android.graphics.drawable.GradientDrawable.OVAL
                setColor(0xdd202020.toInt())
            }
            setColorFilter(Color.WHITE)
            val pad=(12*screen.density).toInt()
            setPadding(pad,pad,pad,pad)
            contentDescription="Photo opacity and controls"
            setOnClickListener {
                controls.visibility=if(controls.isShown) View.GONE else View.VISIBLE
            }
        }
        menu.addView(handle)
        menu.addView(controls)
        var x=0f
        var y=0f
        var moved=false
        handle.setOnTouchListener { v,e ->
            when(e.action) {
                MotionEvent.ACTION_DOWN -> { x=e.rawX; y=e.rawY; moved=false }
                MotionEvent.ACTION_MOVE -> {
                    val dx=(e.rawX-x).toInt()
                    val dy=(e.rawY-y).toInt()
                    if(moved || kotlin.math.abs(dx)+kotlin.math.abs(dy)>10) {
                        moved=true
                        x=e.rawX; y=e.rawY
                        m.x=(m.x+dx).coerceIn(0,maxOf(0,screen.widthPixels-menu.width))
                        m.y=(m.y+dy).coerceIn(0,maxOf(0,screen.heightPixels-menu.height))
                        wm.updateViewLayout(menu,m)
                        if(guide.isShown) {
                            p.x=(p.x+dx).coerceIn(0,maxOf(0,screen.widthPixels-p.width))
                            p.y=(p.y+dy).coerceIn(0,maxOf(0,screen.heightPixels-p.height))
                            wm.updateViewLayout(guide,p)
                        }
                    }
                }
                MotionEvent.ACTION_UP -> if(!moved) {
                    if(e.eventTime-e.downTime>=ViewConfiguration.getLongPressTimeout()) stopSelf()
                    else v.performClick()
                }
            }
            true
        }
        wm.addView(menu,m)
        views.add(menu)
    }
    private fun clear() {
        opacityListener?.let { prefs.unregisterOnSharedPreferenceChangeListener(it) }
        opacityListener=null
        views.forEach { runCatching { wm.removeView(it) } }
        views.clear()
    }
    override fun onDestroy() { scope.cancel(); clear(); super.onDestroy() }
}
