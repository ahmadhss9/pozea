package com.pozea.app

import android.content.Intent
import android.net.Uri
import android.webkit.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection

private fun Uri.belongsTo(domain:String)=scheme=="https" && (host==domain || host?.endsWith("."+domain)==true)

suspend fun downloadPhoto(uri:Uri)=withContext(Dispatchers.IO) {
    require(uri.belongsTo("pinimg.com") && uri.port in listOf(-1,443))
    val connection=URL(uri.toString()).openConnection() as HttpsURLConnection
    try {
        connection.instanceFollowRedirects=false
        connection.connectTimeout=10000
        connection.readTimeout=15000
        check(connection.responseCode==200 && connection.contentType?.startsWith("image/")==true) { "This Pin does not offer a direct photo." }
        connection.inputStream.use { input ->
            val output=java.io.ByteArrayOutputStream()
            val buffer=ByteArray(8192)
            while(true) {
                val n=input.read(buffer)
                if(n<0) break
                check(output.size()+n<=12000000) { "Choose a photo under 12 MB." }
                output.write(buffer,0,n)
            }
            output.toByteArray()
        }
    } finally { connection.disconnect() }
}

@Composable fun Browse(history:android.os.Bundle,onDownload:(Uri)->Unit) {
    var query by remember { mutableStateOf("") }
    var browser by remember { mutableStateOf<WebView?>(null) }
    var back by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val download by rememberUpdatedState(onDownload)
    val home="https://www.pinterest.com/"
    fun address():String {
        val q=query.trim()
        return if(q.isBlank()) home else home+"search/pins/?q="+Uri.encode(if(Regex("(?i)\\bposes?$").containsMatchIn(q)) q else "$q pose")
    }
    BackHandler(back) { browser?.goBack() }
    Row(Modifier.fillMaxWidth(),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
        OutlinedTextField(query,{query=it.take(100)},Modifier.weight(1f),singleLine=true,placeholder={Text("Search Pinterest")})
        TextButton({failed=false; browser?.loadUrl(address())}) { Text("Search") }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
        TextButton({failed=false; browser?.loadUrl(home)}) { Text("Pinterest home") }
        TextButton({
            browser?.let { web ->
                val url=Uri.parse(web.url ?: home)
                runCatching { web.context.startActivity(Intent(Intent.ACTION_VIEW,if(url.belongsTo("pinterest.com")) url else Uri.parse(home))) }
            }
        }) { Text("Open externally ↗") }
    }
    if(failed) Text("Page unavailable. Retry or use Collections to import a photo.")
    AndroidView(modifier=Modifier.fillMaxSize(),factory={ context ->
        WebView(context).apply {
            settings.javaScriptEnabled=true
            settings.domStorageEnabled=true
            settings.allowFileAccess=false
            settings.allowContentAccess=false
            webViewClient=object:WebViewClient() {
                override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean {
                    val uri=request.url
                    if(uri.belongsTo("pinterest.com")) return false
                    if(request.isForMainFrame && request.hasGesture() && uri.scheme=="https")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,uri)) }
                    return true
                }
                override fun onPageFinished(view:WebView,url:String) { back=view.canGoBack() }
                override fun onReceivedError(view:WebView,request:WebResourceRequest,error:WebResourceError) {
                    if(request.isForMainFrame) failed=true
                }
            }
            setDownloadListener { url,_,_,_,_ ->
                val uri=Uri.parse(url)
                if(uri.belongsTo("pinimg.com")) download(uri)
                else android.widget.Toast.makeText(context,"Use + to import a permitted photo from your gallery.",android.widget.Toast.LENGTH_LONG).show()
            }
            browser=this
            if(restoreState(history)==null) loadUrl(home)
        }
    },onRelease={ it.saveState(history); it.stopLoading(); it.destroy() })
}
