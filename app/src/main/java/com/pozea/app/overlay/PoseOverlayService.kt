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
        val asset=intent?.getStringExtra("asset")
        if((name==null && asset==null) || !Settings.canDrawOverlays(this)) stopSelf()
        else scope.launch {
            try {
                val bitmap=withContext(Dispatchers.IO) {
                    if(asset!=null) assets.open(asset).use { requireNotNull(BitmapFactory.decodeStream(it)) }
                    else requireNotNull(BitmapFactory.decodeFile(File(Library(applicationContext).folder,requireNotNull(name)).path))
                }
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
        var turns=0
        var size=75
        var moving=false
        val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val guide=object:View(this) {
            override fun onDraw(canvas:Canvas) {
                val sideways=turns%2!=0
                val factor=minOf(width.toFloat()/if(sideways) image.height else image.width,
                    height.toFloat()/if(sideways) image.width else image.height)
                canvas.save()
                canvas.translate(width/2f,height/2f)
                canvas.rotate(90f*turns)
                canvas.scale(factor,factor)
                canvas.drawBitmap(image,-image.width/2f,-image.height/2f,paint)
                canvas.restore()
            }
        }
        val p=params().apply {
            flags=flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            alpha=prefs.getInt("opacity",25).coerceIn(10,100)/100f
        }
        fun position(left:Int,top:Int) {
            p.x=left.coerceIn(0,maxOf(0,screen.widthPixels-p.width))
            p.y=top.coerceIn(0,maxOf(0,screen.heightPixels-p.height))
            if(guide.isAttachedToWindow) wm.updateViewLayout(guide,p)
        }
        fun fit(cx:Int=p.x+p.width/2,cy:Int=p.y+p.height/2) {
            val w=if(turns%2==0) image.width else image.height
            val h=if(turns%2==0) image.height else image.width
            val scale=minOf(screen.widthPixels.toFloat()/w,screen.heightPixels.toFloat()/h)*size/100f
            p.width=maxOf(1,(scale*w).toInt())
            p.height=maxOf(1,(scale*h).toInt())
            position(cx-p.width/2,cy-p.height/2)
            guide.invalidate()
        }
        fit(screen.widthPixels/2,screen.heightPixels/2)
        var offsetX=0f
        var offsetY=0f
        guide.setOnTouchListener { _,event ->
            when(event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { offsetX=event.rawX-p.x; offsetY=event.rawY-p.y }
                MotionEvent.ACTION_MOVE -> position((event.rawX-offsetX).toInt(),(event.rawY-offsetY).toInt())
            }
            true
        }
        wm.addView(guide,p)
        views.add(guide)
        val m=params().apply { y=80 }
        val menu=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        fun dp(n:Int)=(n*screen.density+.5f).toInt()
        val ink=0xff242321.toInt()
        val peach=0xffffbc92.toInt()
        val muted=0xff403e3b.toInt()
        fun rounded(fill:Int,radius:Int)=android.graphics.drawable.GradientDrawable().apply {
            cornerRadius=dp(radius).toFloat()
            setColor(fill)
        }
        fun caption(title:String,size:Float,color:Int)=TextView(this).apply {
            text=title
            textSize=size
            setTextColor(color)
            gravity=Gravity.CENTER
            typeface=android.graphics.Typeface.create("sans-serif-medium",0)
        }
        fun cell()=LinearLayout.LayoutParams(0,dp(44),1f).apply {
            setMargins(dp(3),dp(3),dp(3),dp(3))
        }
        val controls=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=rounded(ink,22).apply { setStroke(dp(1),0xff514d49.toInt()) }
            setPadding(dp(11),dp(14),dp(11),dp(10))
        }
        val initial=prefs.getInt("opacity",25)
        val label=caption("$initial%",14f,peach).apply { background=rounded(muted,16) }
        val heading=LinearLayout(this).apply {
            gravity=Gravity.CENTER_VERTICAL
            setPadding(dp(6),0,dp(5),0)
        }
        heading.addView(caption("Photo opacity",16f,Color.WHITE).apply { gravity=Gravity.START or Gravity.CENTER_VERTICAL },
            LinearLayout.LayoutParams(0,dp(32),1f))
        heading.addView(label,dp(62),dp(32))
        controls.addView(heading)
        val slider=SeekBar(this).apply {
            thumbTintList=android.content.res.ColorStateList.valueOf(peach)
            progressTintList=android.content.res.ColorStateList.valueOf(peach)
            progressBackgroundTintList=android.content.res.ColorStateList.valueOf(0xff67635f.toInt())
            contentDescription="Photo opacity"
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
        controls.addView(slider,-1,dp(48))
        val presets=LinearLayout(this)
        val chips=listOf(25,50,75).associateWith { level ->
            caption("$level%",13f,Color.WHITE).apply {
                setOnClickListener { prefs.edit().putInt("opacity",level).apply() }
                presets.addView(this,cell())
            }
        }
        fun highlight(value:Int) {
            chips.forEach { (level,chip) ->
                chip.isSelected=level==value
                chip.background=rounded(if(level==value) peach else muted,14)
                chip.setTextColor(if(level==value) ink else Color.WHITE)
            }
        }
        highlight(initial)
        controls.addView(presets)
        opacityListener=android.content.SharedPreferences.OnSharedPreferenceChangeListener { store,key ->
            if(key=="opacity" && guide.isAttachedToWindow) {
                val value=store.getInt("opacity",25)
                p.alpha=value/100f
                slider.progress=value
                label.text="$value%"
                highlight(value)
                wm.updateViewLayout(guide,p)
            }
        }.also { prefs.registerOnSharedPreferenceChangeListener(it) }
        val sizes=LinearLayout(this)
        val sizeLabel=caption("$size%",14f,Color.WHITE)
        fun resizeButton(delta:Int)=caption(if(delta<0) "−" else "+",24f,peach).apply {
            background=rounded(muted,14)
            contentDescription=if(delta<0) "Decrease photo size" else "Increase photo size"
            setOnClickListener {
                size=(size+delta).coerceIn(15,100)
                sizeLabel.text="$size%"
                fit()
            }
        }
        sizes.addView(resizeButton(-5),cell())
        sizes.addView(sizeLabel,cell())
        sizes.addView(resizeButton(5),cell())
        controls.addView(sizes)
        val rotations=LinearLayout(this)
        for(direction in listOf(-1,1)) {
            rotations.addView(caption(if(direction<0) "↶  Left" else "Right  ↷",14f,Color.WHITE).apply {
                background=rounded(muted,14)
                contentDescription=if(direction<0) "Rotate left" else "Rotate right"
                setOnClickListener {
                    turns=(turns+direction+4)%4
                    fit()
                }
            },cell())
        }
        controls.addView(rotations)
        val move=caption("Move photo",14f,peach)
        fun changeMove(active:Boolean) {
            moving=active
            p.flags=if(active) p.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
                else p.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            wm.updateViewLayout(guide,p)
            move.text=if(active) "Done moving" else "Move photo"
            move.background=rounded(if(active) peach else muted,14)
            move.setTextColor(if(active) ink else peach)
        }
        move.background=rounded(muted,14)
        move.setOnClickListener {
            guide.visibility=View.VISIBLE
            changeMove(!moving)
        }
        controls.addView(move,LinearLayout.LayoutParams(-1,dp(44)).apply {setMargins(dp(3),dp(3),dp(3),dp(3))})
        val actions=LinearLayout(this)
        actions.addView(caption("Hide",14f,ink).apply {
            background=rounded(0xfffff5e9.toInt(),14)
            setOnClickListener {
                if(moving) changeMove(false)
                move.isEnabled=!guide.isShown
                move.alpha=if(guide.isShown) .45f else 1f
                guide.visibility=if(guide.isShown) View.GONE else View.VISIBLE
                text=if(guide.isShown) "Hide" else "Show"
            }
        },cell())
        actions.addView(caption("Close",14f,0xffffbbae.toInt()).apply {
            background=rounded(0xff493433.toInt(),14)
            setOnClickListener { stopSelf() }
        },cell())
        controls.addView(actions)
        val scroll=ScrollView(this).apply { addView(controls); visibility=View.GONE }
        val handle=ImageButton(this).apply {
            setImageResource(com.pozea.app.R.drawable.albums)
            background=android.graphics.drawable.GradientDrawable().apply {
                shape=android.graphics.drawable.GradientDrawable.OVAL
                setColor(ink)
                setStroke(dp(1),peach)
            }
            setColorFilter(peach)
            val pad=(12*screen.density).toInt()
            setPadding(pad,pad,pad,pad)
            contentDescription="Photo size, rotation and opacity"
            setOnClickListener {
                val expand=!scroll.isShown
                if(!expand && moving) changeMove(false)
                scroll.visibility=if(expand) View.VISIBLE else View.GONE
                if(expand) {
                    m.x=m.x.coerceAtMost(maxOf(0,screen.widthPixels-dp(258)))
                    m.y=m.y.coerceAtMost(maxOf(0,screen.heightPixels-dp(424)))
                    wm.updateViewLayout(menu,m)
                }
            }
        }
        menu.addView(handle,dp(48),dp(48))
        menu.addView(scroll,LinearLayout.LayoutParams(minOf(screen.widthPixels,dp(258)),minOf(dp(354),maxOf(dp(96),screen.heightPixels-dp(110)))).apply {
            topMargin=dp(6)
        })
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
