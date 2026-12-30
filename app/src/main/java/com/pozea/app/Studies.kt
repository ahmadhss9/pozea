package com.pozea.app

import android.graphics.*
import org.json.JSONArray
import java.io.File
import kotlinx.coroutines.*

data class Study(val title:String,val category:String,val color:Int,val joints:String)
val studies=listOf(
    Study("The stride","Outdoor",0xffc77a52.toInt(),"50 16 44 26 56 26 36 37 64 36 42 46 71 29 46 49 56 49 39 65 65 64 29 83 67 83"),
    Study("At ease","Standing",0xff65756c.toInt(),"48 15 41 25 55 25 34 36 63 37 43 46 55 48 44 49 54 49 46 66 55 66 40 84 57 84"),
    Study("Side seat","Sitting",0xff917366.toInt(),"43 19 36 29 50 29 34 42 55 41 30 55 62 51 40 55 50 55 60 56 68 53 58 81 74 78"),
    Study("Frame the face","Portrait",0xff625862.toInt(),"50 17 42 27 58 27 33 37 65 39 44 20 56 22 45 52 55 52 42 67 56 67 40 84 59 84"),
    Study("One hand up","Mirror Selfies",0xffa96148.toInt(),"51 15 44 25 58 25 33 38 64 35 44 49 58 17 46 49 56 49 44 65 59 66 45 84 65 84"),
    Study("Stretch","Indoor",0xff45616b.toInt(),"47 22 41 31 55 31 35 19 58 19 43 9 45 9 46 53 56 53 44 68 57 68 39 84 62 84"),
    Study("Lean back","Casual",0xff806c51.toInt(),"44 16 39 27 53 25 37 40 64 34 45 48 52 45 47 50 57 48 53 67 65 64 50 83 73 81"),
    Study("Together","Couple",0xff795961.toInt(),"50 16 43 26 57 26 34 38 65 36 28 49 76 30 45 49 55 49 44 66 56 66 40 84 60 84")
)

suspend fun Library.study(item:Study)=withContext(Dispatchers.IO) {
    val file=File(folder,"study-"+studies.indexOf(item)+".jpg")
    val bitmap=Bitmap.createBitmap(720,960,Bitmap.Config.ARGB_8888)
    try {
        val canvas=Canvas(bitmap)
        canvas.drawColor(item.color)
        canvas.scale(7.2f,9.6f)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0x28ffffff; strokeCap=Paint.Cap.ROUND }
        canvas.drawRoundRect(12f,8f,88f,117f,38f,28f,paint)
        val data=JSONArray()
        val coords=item.joints.split(" ").map(String::toFloat).chunked(2)
        for(i in 0..32) data.put(org.json.JSONObject.NULL)
        val pair=item.category=="Couple"
        for(side in 0..(if(pair) 1 else 0)) {
            fun x(i:Int)=if(!pair) coords[i][0] else if(side==0) coords[i][0]*.65f else 100-coords[i][0]*.65f
            fun y(i:Int)=coords[i][1]
            if(side==0) listOf(0,11,12,13,14,15,16,23,24,25,26,27,28).forEachIndexed { i,id ->
                data.put(id,JSONArray(listOf(x(i)/100,y(i)/100)))
            }
            paint.color=if(side==0) 0xfffff1d7.toInt() else 0xff292421.toInt()
            paint.strokeWidth=if(pair) 3f else 4f
            canvas.drawOval(x(0)-5,y(0)-4,x(0)+5,y(0)+4,paint)
            for(chain in listOf(listOf(5,3,1,2,4,6),listOf(1,7,8,2),listOf(7,9,11),listOf(8,10,12)))
                chain.zipWithNext { i,j -> canvas.drawLine(x(i),y(i),x(j),y(j),paint) }
            canvas.drawLine(x(0),y(0),(x(1)+x(2))/2,(y(1)+y(2))/2,paint)
        }
        val tmp=File.createTempFile("study",".tmp",folder)
        tmp.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG,94,it)) }
        File(file.path+".points").writeText(data.toString())
        check(tmp.renameTo(file))
        file
    } finally { bitmap.recycle() }
}
