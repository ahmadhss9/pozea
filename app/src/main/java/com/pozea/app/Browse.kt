package com.pozea.app

import android.net.Uri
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

@Composable fun HomeBar(enabled:Boolean=true,login:(()->Unit)?=null,search:(String)->Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val focus=remember { FocusRequester() }
    fun submit() {
        if(enabled) {
            open=false
            search(query.trim())
        }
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
            if(login!=null) TextButton(onClick=login) { Text("Log in") }
        }
        IconButton({if(open) submit() else open=true},enabled=enabled) {
            Icon(painterResource(R.drawable.search),if(open) "Submit search" else "Search")
        }
    }
}

@Composable fun Browse(history:android.os.Bundle,onDownload:(Uri)->Unit) {
    val paper=MaterialTheme.colorScheme.background
    val dark=paper.luminance()<0.5f
    var browser by remember { mutableStateOf<WebView?>(null) }
    var back by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val download by rememberUpdatedState(onDownload)
    val home="https://www.pinterest.com/"
    fun address(query:String):String {
        val q=query.trim()
        return if(q.isBlank()) home else home+"search/pins/?q="+Uri.encode(if(Regex("(?i)\\bposes?$").containsMatchIn(q)) q else "$q pose")
    }
    val loginUrl=home+"login/"
    var loginHelp by remember { mutableStateOf(false) }
    fun navigate(url:String) {
        failed=false
        browser?.loadUrl(url)
    }
    BackHandler(back) { browser?.goBack() }
    HomeBar(login={ navigate(loginUrl) }) { navigate(address(it)) }
    if(loginHelp) AlertDialog(
        onDismissRequest={loginHelp=false},
        title={Text("Sign in on Pinterest")},
        text={Text("Google sign-in requires a separate browser. To stay in POZEA, use your Pinterest email and Pinterest password. If needed, choose Forgot your password on Pinterest.")},
        confirmButton={TextButton({loginHelp=false; navigate(loginUrl)}) {Text("Pinterest login")}},
        dismissButton={TextButton({loginHelp=false}) {Text("Cancel")}}
    )
    if(failed) Text("Page unavailable. Retry or use Collections to import a photo.")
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
            CookieManager.getInstance().setAcceptCookie(true)
            settings.allowFileAccess=false
            settings.allowContentAccess=false
            webViewClient=object:WebViewClient() {
                override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean {
                    val uri=request.url
                    if(uri.belongsTo("pinterest.com") || uri.belongsTo("pin.it")) return false
                    if(request.isForMainFrame) {
                        if(uri.belongsTo("accounts.google.com")) loginHelp=true
                        else if(request.hasGesture()) android.widget.Toast.makeText(
                            context,"External links are disabled in POZEA.",android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                    return true
                }
                override fun onPageFinished(view:WebView,url:String) {
                    back=view.canGoBack()
                    if(Uri.parse(url).pathSegments.firstOrNull()=="login")
                        android.widget.Toast.makeText(context,"Use your Pinterest email and password to stay in POZEA.",android.widget.Toast.LENGTH_LONG).show()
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
            if(restoreState(history)==null) loadUrl(home)
        }
    },onRelease={ CookieManager.getInstance().flush(); it.saveState(history); it.stopLoading(); it.destroy() })
}
