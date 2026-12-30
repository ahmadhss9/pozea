package com.pozea.app

import android.content.Context
import android.graphics.*
import android.net.Uri
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Pin(val id:String,val title:String,val preview:String,val source:String,val permitted:Boolean)

class Library(private val context:Context) {
    val folder=File(context.noBackupFilesDir,"poses").apply { mkdirs() }
    private val albums = context.getSharedPreferences("albums",0)
    fun groups() = albums.all.keys.sorted()
    fun members(name:String) = albums.getStringSet(name,emptySet()).orEmpty().toSet()
    fun group(name:String, ids:Set<String>, previous:String=name) {
        require(name.isNotBlank() && (previous==name || !albums.contains(name)))
        albums.edit().remove(previous).putStringSet(name,ids).apply()
    }
    fun drop(name:String) = albums.edit().remove(name).apply()
    fun photos() = folder.listFiles().orEmpty().filter { it.extension=="jpg" && !it.name.startsWith("study-") }.sortedByDescending { it.lastModified() }
    fun remove(photo:File) {
        check(photo.delete())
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

}
