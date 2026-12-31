package com.pozea.app

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.util.UUID

data class PinFile(val uri:Uri,val modified:Long) {
    val id="pin-"+UUID.nameUUIDFromBytes(uri.toString().toByteArray())
}

suspend fun Context.readPins(tree:Uri)=withContext(Dispatchers.IO) {
    val root=DocumentsContract.getTreeDocumentId(tree)
    val children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,root)
    val columns=arrayOf(Document.COLUMN_DOCUMENT_ID,Document.COLUMN_MIME_TYPE,Document.COLUMN_LAST_MODIFIED)
    val result=mutableListOf<PinFile>()
    requireNotNull(contentResolver.query(children,columns,null,null,null)).use { cursor ->
        while(cursor.moveToNext()) {
            ensureActive()
            if(cursor.getString(1)?.startsWith("image/")!=true) continue
            val uri=DocumentsContract.buildDocumentUriUsingTree(tree,cursor.getString(0))
            result.add(PinFile(uri,cursor.getLong(2)))
        }
    }
    result.sortedByDescending { it.modified }
}

@Composable fun Welcome(onClose:()->Unit,onConnect:()->Unit) {
    AlertDialog(onDismissRequest=onClose,title={Text("Welcome to POZEA")},
        text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text("1   Choose your Pins folder",style=MaterialTheme.typography.titleMedium)
                Text("Save an image in Pinterest. Look in Pictures for Pins or Pin, or choose the folder where your downloads appear. Tap Use this folder.")
                Text("2   Build your collections",style=MaterialTheme.typography.titleMedium)
                Text("Folder photos appear in All. Open a photo to keep a private copy and add it to your own albums. The photo + button imports individual pictures.")
                Text("3   Try a pose",style=MaterialTheme.typography.titleMedium)
                Text("Tap Use this pose and allow display over other apps. Tap again, open your camera and use the floating icon to move, resize or fade the photo.")
            }
        },
        confirmButton={Button(onClick=onConnect) {Text("Choose folder")}},
        dismissButton={TextButton(onClick=onClose) {Text("Later")}})
}
