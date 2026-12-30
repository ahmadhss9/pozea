package com.pozea.app

import android.content.Context
import android.graphics.*
import android.net.Uri
import java.io.File
import java.util.UUID
import org.json.JSONArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlinx.coroutines.tasks.await

data class Pin(val id:String,val title:String,val preview:String,val source:String,val permitted:Boolean)

fun jointAngles(photo:File):String {
    val points=JSONArray(File(photo.path+".points").readText())
    val size=BitmapFactory.Options().apply { inJustDecodeBounds=true }
    BitmapFactory.decodeFile(photo.path,size)
    return listOf("Left elbow" to 11,"Right elbow" to 12,"Left knee" to 23,"Right knee" to 24)
        .mapNotNull { (label,i) ->
            val pivot=points.optJSONArray(i+2) ?: return@mapNotNull null
            fun angle(index:Int):Double? {
                val p=points.optJSONArray(index) ?: return null
                val dy=(p.getDouble(1)-pivot.getDouble(1))*size.outHeight
                val dx=(p.getDouble(0)-pivot.getDouble(0))*size.outWidth
                return if(dx==0.0 && dy==0.0) null else kotlin.math.atan2(dy,dx)
            }
            val a=angle(i) ?: return@mapNotNull null
            val b=angle(i+4) ?: return@mapNotNull null
            val diff=kotlin.math.abs(Math.toDegrees(a-b))
            "$label  ${Math.round(minOf(diff,360-diff))}°"
        }.joinToString("\n").ifEmpty { "No complete limbs visible." }
}

class Library(private val context:Context, previews:Boolean=false) {
    val folder = if(previews) File(context.cacheDir,"studies").apply { mkdirs() }
        else File(context.noBackupFilesDir,"poses").apply { mkdirs() }
    private val albums = context.getSharedPreferences("albums",0)
    fun groups() = albums.all.keys.sorted()
    fun members(name:String) = albums.getStringSet(name,emptySet()).orEmpty().toSet()
    fun group(name:String, ids:Set<String>, previous:String=name) {
        require(name.isNotBlank() && (previous==name || !albums.contains(name)))
        albums.edit().remove(previous).putStringSet(name,ids).apply()
    }
    fun drop(name:String) = albums.edit().remove(name).apply()
    fun photos() = folder.listFiles().orEmpty().filter { it.extension=="jpg" }.sortedByDescending { it.lastModified() }
    fun remove(photo:File) {
        check(photo.delete())
        File(folder,photo.name+".points").delete()
        groups().forEach { group(it,members(it)-photo.name) }
    }

    suspend fun save(uri:Uri?, bytes:ByteArray?=null,id:String=UUID.randomUUID().toString()) = withContext(Dispatchers.IO) {
        require(id.matches(Regex("[a-zA-Z0-9-]+")))
        val file=File(folder,"$id.jpg")
        if(file.exists()) return@withContext file
        val src=if(uri!=null) ImageDecoder.createSource(context.contentResolver,uri)
            else ImageDecoder.createSource(java.nio.ByteBuffer.wrap(requireNotNull(bytes)))
        val bitmap=ImageDecoder.decodeBitmap(src) { decoder,info,_ ->
            decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
            val size=info.size
            val ratio=minOf(1f,1440f/maxOf(size.width,size.height))
            decoder.setTargetSize(maxOf(1,(size.width*ratio).toInt()),maxOf(1,(size.height*ratio).toInt()))
        }
        val temp=File.createTempFile("photo",".tmp",folder)
        try {
            temp.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG,91,it)) }
            check(temp.renameTo(file))
        } finally { bitmap.recycle(); temp.delete() }
        file
    }

    suspend fun skeleton(photo:File) = withContext(Dispatchers.IO) {
        val cache=File(folder,photo.name+".points")
        if(cache.exists()) return@withContext
        val bitmap=requireNotNull(BitmapFactory.decodeFile(photo.path))
        val detector=PoseDetection.getClient(PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.SINGLE_IMAGE_MODE).build())
        try {
            val pose=detector.process(InputImage.fromBitmap(bitmap,0)).await()
            val points=JSONArray()
            for(i in 0..32) {
                val p=pose.getPoseLandmark(i)
                if(p==null || p.inFrameLikelihood<0.45f) points.put(org.json.JSONObject.NULL)
                else points.put(JSONArray(listOf(p.position.x/bitmap.width,p.position.y/bitmap.height)))
            }
            check(points.optJSONArray(11)!=null && points.optJSONArray(12)!=null) { "Try a clearer full-body photo." }
            val tmp=File.createTempFile("pose",".tmp",folder)
            tmp.writeText(points.toString())
            check(tmp.renameTo(cache))
        } finally { detector.close() }
    }
}
