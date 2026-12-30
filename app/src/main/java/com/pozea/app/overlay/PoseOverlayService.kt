package com.pozea.app.overlay

import android.app.*
import android.content.Intent
import android.graphics.*
import android.provider.Settings
import android.view.*
import android.widget.*
import kotlinx.coroutines.*
import com.pozea.app.Library
import org.json.JSONArray
import java.io.File

class PoseOverlayService:Service() {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main)
    private val wm by lazy { getSystemService(WindowManager::class.java) }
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
                show(bitmap,file,library)
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) { stopSelfResult(startId) }
        }
        return START_NOT_STICKY
    }
    private fun params()=WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.LEFT }
    private fun show(image:Bitmap,file:File,library:Library) {
        val screen=resources.displayMetrics
        var points:JSONArray?=null
        var stick=false
        var locked=false
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap=Paint.Cap.ROUND }
        val guide=object:View(this) {
            override fun onDraw(canvas:Canvas) {
                val data=points
                if(!stick || data==null) {
                    canvas.drawBitmap(image,null,Rect(0,0,width,height),null)
                    return
                }
                fun point(i:Int)=data.optJSONArray(i)?.let { PointF(it.getDouble(0).toFloat()*width,it.getDouble(1).toFloat()*height) }
                val a=point(11) ?: return
                val b=point(12) ?: return
                val neck=PointF((a.x+b.x)/2,(a.y+b.y)/2)
                for(color in listOf(Color.BLACK,Color.WHITE)) {
                    paint.color=color
                    paint.strokeWidth=screen.density*if(color==Color.BLACK) 4f else 2f
                    fun line(p:PointF?,q:PointF?) {
                        if(p==null || q==null) return
                        canvas.drawLine(p.x,p.y,q.x,q.y,paint)
                        canvas.drawCircle(q.x,q.y,paint.strokeWidth+2,paint)
                    }
                    line(neck,point(0))
                    for(chain in listOf(listOf(15,13,11,12,14,16),listOf(11,23,24,12),listOf(23,25,27),listOf(24,26,28)))
                        chain.zipWithNext { i,j -> line(point(i),point(j)) }
                }
            }
        }
        val p=params().apply {
            flags=flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            alpha=.6f
            width=minOf(screen.widthPixels*3/4,screen.heightPixels*image.width/image.height*2/3)
            height=maxOf(1,width*image.height/image.width)
            x=(screen.widthPixels-width)/2
            y=screen.heightPixels/8
        }
        wm.addView(guide,p)
        views.add(guide)
        val menu=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(35,35,35)) }
        val m=params().apply { y=80 }
        val handle=Button(this).apply { text="◎"; contentDescription="Drag guide or tap for controls" }
        menu.addView(handle)
        val panel=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; visibility=View.GONE }
        menu.addView(panel)
        fun button(title:String,action:Button.()->Unit) {
            panel.addView(Button(this).apply { text=title; setOnClickListener { action() } })
        }
        fun slider(label:String,value:Int,change:(Int)->Unit) {
            panel.addView(TextView(this).apply { text=label; setTextColor(Color.WHITE) })
            panel.addView(SeekBar(this).apply {
                min=10; max=100; progress=value
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
                    override fun onStartTrackingTouch(bar:SeekBar) {}
                    override fun onStopTrackingTouch(bar:SeekBar) {}
                    override fun onProgressChanged(bar:SeekBar,v:Int,user:Boolean) {
                        change(v)
                        wm.updateViewLayout(guide,p)
                    }
                })
            },(190*screen.density).toInt(),(36*screen.density).toInt())
        }
        button("Stickman") {
            val control=this
            scope.launch {
                control.isEnabled=false
                control.text="Processing…"
                try {
                    if(points==null) {
                        library.skeleton(file)
                        points=JSONArray(File(file.path+".points").readText())
                    }
                    stick=!stick
                    guide.invalidate()
                } catch(e:Exception) { Toast.makeText(applicationContext,"Try a clearer full-body photo",Toast.LENGTH_SHORT).show() }
                finally { control.isEnabled=true; control.text=if(stick) "Reference" else "Stickman" }
            }
        }
        slider("Opacity",60) { p.alpha=it/100f }
        slider("Size",75) {
            p.width=minOf(screen.widthPixels,screen.heightPixels*image.width/image.height)*it/100
            p.height=maxOf(1,p.width*image.height/image.width)
            p.x=p.x.coerceIn(0,maxOf(0,screen.widthPixels-p.width))
            p.y=p.y.coerceIn(0,maxOf(0,screen.heightPixels-p.height))
        }
        button("Hide") { guide.visibility=if(guide.isShown) View.GONE else View.VISIBLE; text=if(guide.isShown) "Hide" else "Show" }
        button("Lock") { locked=!locked; text=if(locked) "Unlock" else "Lock" }
        button("Close") { stopSelf() }
        handle.setOnClickListener { panel.visibility=if(panel.isShown) View.GONE else View.VISIBLE }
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
                        if(!locked) {
                            p.x=(p.x+dx).coerceIn(0,maxOf(0,screen.widthPixels-p.width))
                            p.y=(p.y+dy).coerceIn(0,maxOf(0,screen.heightPixels-p.height))
                            wm.updateViewLayout(guide,p)
                        }
                    }
                }
                MotionEvent.ACTION_UP -> if(!moved) v.performClick()
            }
            true
        }
        wm.addView(menu,m)
        views.add(menu)
    }
    private fun clear() {
        views.forEach { runCatching { wm.removeView(it) } }
        views.clear()
    }
    override fun onDestroy() { scope.cancel(); clear(); super.onDestroy() }
}
