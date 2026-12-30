package com.pozea.app

import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.io.File
import android.webkit.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.text.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.saveable.rememberSaveable
import android.view.ContextThemeWrapper
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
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

@Composable fun HomeBar(search:(String)->Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val focus=remember { FocusRequester() }
    fun submit() {
        open=false
        search(query.trim())
    }
    BackHandler(open) { open=false }
    Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
        if(open) {
            LaunchedEffect(Unit) { focus.requestFocus() }
            OutlinedTextField(query,{query=it.take(100)},Modifier.weight(1f).focusRequester(focus),
                singleLine=true,placeholder={Text("Search poses")},
                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
                keyboardActions=KeyboardActions(onSearch={submit()}),
                trailingIcon={IconButton({open=false}) {Text("×",style=MaterialTheme.typography.headlineSmall)}})
        } else {
            Text("P O Z E A",Modifier.weight(1f).padding(start=8.dp),style=MaterialTheme.typography.titleMedium)
        }
        IconButton({if(open) submit() else open=true}) {
            Icon(painterResource(R.drawable.search),if(open) "Submit search" else "Search")
        }
    }
}

@Composable fun Browse(photos:List<File>,openPhoto:(File)->Unit,collections:()->Unit,onDownload:(Uri)->Unit) {
    val paper=MaterialTheme.colorScheme.background
    val dark=paper.luminance()<0.5f
    var browser by remember { mutableStateOf<WebView?>(null) }
    var back by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val download by rememberUpdatedState(onDownload)
    val home="https://www.pinterest.com/search/pins/?q="
    fun address(query:String):String {
        val q=query.trim()
        return if(q.isBlank()) home+"photography%20poses" else home+Uri.encode(if(Regex("(?i)\\bposes?$").containsMatchIn(q)) q else "$q pose")
    }
    var restricted by remember { mutableStateOf(false) }
    var browsing by remember { mutableStateOf(false) }
    var lastSearch by rememberSaveable { mutableStateOf("") }
    fun search(term:String) {
        lastSearch=term
        failed=false
        restricted=false
        if(browser!=null) browser?.loadUrl(address(term)) else browsing=true
    }
    BackHandler(browsing) {
        if(back && !restricted && !failed) browser?.goBack() else browsing=false
    }
    HomeBar { search(it) }
    if(!browsing || restricted || failed) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Text("Find your pose",style=MaterialTheme.typography.headlineLarge)
            if(restricted || failed) {
                Text(if(restricted) "Pinterest limits guest access here. Your saved photos are still available."
                     else "Pinterest is unavailable. You can still use your saved photos.")
            } else {
                Text("Browse Pinterest as a guest or use your own photos.")
                Button({search("")},Modifier.fillMaxWidth()) {Text("Browse pose ideas")}
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    listOf("Portrait","Friends","Couple","Family","Outdoor").forEach { term ->
                        SuggestionChip({search(term)},{Text(term)})
                    }
                }
            }
            HorizontalDivider()
            Text("Recently saved",style=MaterialTheme.typography.titleLarge)
            if(photos.isEmpty()) Text("Add a photo in Collections to use it as a floating guide.")
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                photos.take(8).forEach { file ->
                    AsyncImage(file,"Open reference",Modifier.size(128.dp,168.dp).clip(RoundedCornerShape(12.dp))
                        .clickable {openPhoto(file)},contentScale=ContentScale.Crop)
                }
            }
            OutlinedButton(collections,Modifier.fillMaxWidth()) {Text("Open collections")}
        }
        return
    }
    AndroidView(modifier=Modifier.fillMaxSize(),factory={ context ->
        val style=if(dark) android.R.style.Theme_Material_NoActionBar else android.R.style.Theme_Material_Light_NoActionBar
        WebView(ContextThemeWrapper(context,style)).apply {
            setBackgroundColor(paper.toArgb())
            isForceDarkAllowed=false
            if(android.os.Build.VERSION.SDK_INT>=33) settings.isAlgorithmicDarkeningAllowed=false
            // Use the device's mobile user agent and the actual width of this view.
            settings.useWideViewPort=false
            settings.loadWithOverviewMode=false
            settings.builtInZoomControls=true
            settings.displayZoomControls=false
            settings.javaScriptEnabled=true
            settings.domStorageEnabled=true
            settings.javaScriptCanOpenWindowsAutomatically=false
            settings.setSupportMultipleWindows(false)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this,false)
            settings.allowFileAccess=false
            settings.allowContentAccess=false
            webViewClient=object:WebViewClient() {
                override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean {
                    val uri=request.url
                    if(request.isForMainFrame && uri.pathSegments.firstOrNull() in setOf("login","signup")) {
                        restricted=true
                        return true
                    }
                    if(uri.belongsTo("pinterest.com") || uri.belongsTo("pin.it")) return false
                    if(request.isForMainFrame) {
                        if(uri.belongsTo("accounts.google.com")) restricted=true
                        else if(request.hasGesture()) android.widget.Toast.makeText(
                            context,"External links are disabled in POZEA.",android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                    return true
                }
                override fun onPageFinished(view:WebView,url:String) {
                    back=view.canGoBack()
                    if(Uri.parse(url).pathSegments.firstOrNull() in setOf("login","signup")) restricted=true
                }
                override fun onReceivedError(view:WebView,request:WebResourceRequest,error:WebResourceError) {
                    if(request.isForMainFrame) failed=true
                }
            }
            setDownloadListener { url,_,_,_,_ ->
                val uri=Uri.parse(url)
                if(uri.belongsTo("pinimg.com")) download(uri)
                else android.widget.Toast.makeText(context,"Use Collections → Add image to import a permitted photo from your gallery.",android.widget.Toast.LENGTH_LONG).show()
            }
            browser=this
            loadUrl(address(lastSearch))
        }
    },onRelease={ CookieManager.getInstance().flush(); browser=null; back=false; it.stopLoading(); it.destroy() })
}
