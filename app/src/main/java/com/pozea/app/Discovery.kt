package com.pozea.app

import android.app.Activity
import androidx.credentials.*
import com.google.android.libraries.identity.googleid.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*
import org.json.JSONArray

class Discovery {
    private var token:String?=null
    suspend fun connect(activity:Activity):List<Pin> {
        check(BuildConfig.GOOGLE_CLIENT_ID.isNotBlank() && BuildConfig.POSE_FEED.startsWith("https://")) {
            "Online discovery needs POZEA server setup. Gallery imports work offline."
        }
        val option=GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_CLIENT_ID).build()
        val request=GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result=CredentialManager.create(activity).getCredential(activity,request)
        token=GoogleIdTokenCredential.createFrom(result.credential.data).idToken
        return search("")
    }
    suspend fun search(query:String):List<Pin> {
        val terms=query.trim().take(100)
        val path=if(terms.isBlank()) "/pins" else "/pins?q="+java.net.URLEncoder.encode(terms,"UTF-8")
        val pins=JSONArray(fetch(path).decodeToString())
        return List(pins.length()) {
            val p=pins.getJSONObject(it)
            Pin(p.getString("id"),p.getString("title"),p.getString("preview"),p.getString("source"),p.getBoolean("permitted"))
        }
    }
    suspend fun fetch(path:String)=withContext(Dispatchers.IO) {
        val connection=URL(BuildConfig.POSE_FEED.trimEnd('/')+path).openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects=false
            connection.connectTimeout=12000
            connection.readTimeout=20000
            connection.setRequestProperty("Authorization","Bearer "+requireNotNull(token))
            check(connection.responseCode==200) { "Could not load poses. Sign in again or retry later." }
            connection.inputStream.use { input ->
                val out=java.io.ByteArrayOutputStream()
                val buf=ByteArray(8192)
                while(true) {
                    val count=input.read(buf)
                    if(count<0) break
                    check(out.size()+count<=12000000)
                    out.write(buf,0,count)
                }
                out.toByteArray()
            }
        } finally { connection.disconnect() }
    }
}
