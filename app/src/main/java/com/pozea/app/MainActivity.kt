package com.pozea.app

import android.os.Bundle
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.content.IntentCompat
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.io.File
import kotlinx.coroutines.launch
import com.pozea.app.overlay.PoseOverlayService

class MainActivity:ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val stylePrefs=remember { getSharedPreferences("guide",0) }
            var look by remember { mutableStateOf(Look.entries.firstOrNull { it.name==stylePrefs.getString("look","SYSTEM") } ?: Look.SYSTEM) }
            val colors=look.palette()
            SideEffect {
                val bars=androidx.core.view.WindowCompat.getInsetsController(window,window.decorView)
                bars.isAppearanceLightStatusBars=colors.background!=Look.NIGHT.paper
                bars.isAppearanceLightNavigationBars=colors.background!=Look.NIGHT.paper
            }
            MaterialTheme(colorScheme=colors) {
                Surface(Modifier.fillMaxSize(),color=colors.background) {
                    Gallery(look) { next ->
                        look=next
                        stylePrefs.edit().putString("look",next.name).apply()
                    }
                }
            }
        }
    }

    @Composable fun Gallery(look:Look,choose:(Look)->Unit) {
        val library=remember { Library(applicationContext) }
        val discovery=remember { Discovery() }
        val scope=rememberCoroutineScope()
        var pins by remember { mutableStateOf(emptyList<Pin>()) }
        var photos by remember { mutableStateOf(library.photos()) }
        var groups by remember { mutableStateOf(library.groups()) }
        var album by remember { mutableStateOf<String?>(null) }
        var photo by remember { mutableStateOf<File?>(null) }
        val online=BuildConfig.GOOGLE_CLIENT_ID.isNotBlank() && BuildConfig.POSE_FEED.startsWith("https://")
        var tab by rememberSaveable { mutableIntStateOf(0) }
        var connected by remember { mutableStateOf(false) }
        val settings=tab==2
        var all by rememberSaveable { mutableStateOf(false) }
        val history=remember { Bundle() }
        var assigning by rememberSaveable { mutableStateOf<String?>(null) }
        var requested by remember { mutableStateOf<Uri?>(null) }
        val prefs=remember { getSharedPreferences("guide",0) }

        var edit by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(false) }
        var revision by remember { mutableIntStateOf(0) }
        fun perform(action:suspend ()->Unit) {
            if(busy) return
            busy=true
            scope.launch {
                try { action() }
                catch(e:Exception) {
                    android.widget.Toast.makeText(this@MainActivity,
                        if(e is IllegalStateException) e.message else "Action cancelled or unavailable. Please retry.",
                        android.widget.Toast.LENGTH_LONG).show()
                } finally {
                    photos=library.photos()
                    groups=library.groups()
                    revision++
                    busy=false
                }
            }
        }
        fun select(file:File) {
            if(tab!=1) album=null
            tab=1
            photo=null
            assigning=file.name
        }
        val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if(uri!=null) perform { select(library.save(uri)) }
        }
        var consumed by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if(!consumed && intent.action==Intent.ACTION_SEND) {
                consumed=true
                val uri=IntentCompat.getParcelableExtra(intent,Intent.EXTRA_STREAM,Uri::class.java)
                if(uri?.scheme=="content" && checkUriPermission(uri,android.os.Process.myPid(),android.os.Process.myUid(),Intent.FLAG_GRANT_READ_URI_PERMISSION)==android.content.pm.PackageManager.PERMISSION_GRANTED)
                    perform { select(library.save(uri)) }
            }
        }
        requested?.let { uri ->
            AlertDialog(onDismissRequest={requested=null},title={Text("Download photo?")},
                text={Text("Save a private offline copy only if you have permission to use this image.")},
                confirmButton={Button({requested=null; perform {select(library.save(null,downloadPhoto(uri)))}}) {Text("Download")}},
                dismissButton={TextButton({requested=null}) {Text("Cancel")}})
        }
        assigning?.let { id ->
            Assign(File(library.folder,id),groups,album) { name ->
                if(name!=null) library.group(name,library.members(name)+id)
                groups=library.groups()
                album=name
                all=name==null
                assigning=null
                revision++
            }
        }
        BackHandler(photo!=null || album!=null || tab!=0) {
            if(photo!=null) photo=null else if(album!=null) album=null else if(tab==1 && all) all=false else tab=0
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal=if(tab==0) 0.dp else 16.dp),verticalArrangement=Arrangement.spacedBy(if(tab==0) 0.dp else 6.dp)) {
            if(tab!=0) Text("P O Z E A",Modifier.padding(vertical=10.dp),style=MaterialTheme.typography.titleLarge)
            if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            val current=photo
            if(settings) {
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                    Text("Settings",style=MaterialTheme.typography.headlineLarge)
                    ThemeChoices(look,choose)
                    HorizontalDivider()
                    var desktop by remember { mutableStateOf(prefs.getBoolean("desktop",true)) }
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text("Pinterest desktop layout",Modifier.weight(1f))
                        Switch(desktop,{desktop=it; prefs.edit().putBoolean("desktop",it).apply(); history.clear()})
                    }
                    Text("Floating guide",style=MaterialTheme.typography.titleLarge)
                    var opacity by remember { mutableFloatStateOf(prefs.getInt("opacity",25).toFloat()) }
                    Text("Opacity  ·  "+opacity.toInt()+"%")
                    Slider(opacity,{opacity=it; prefs.edit().putInt("opacity",it.toInt()).apply()},valueRange=10f..100f)
                    Text("Tap the floating icon to adjust opacity, hide or close. Drag the icon to move. High opacity may block camera touches.")
                    OutlinedButton({perform { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName"))) }}) {Text("Overlay permission")}
                    HorizontalDivider()
                    Text("Privacy",style=MaterialTheme.typography.titleLarge)
                    Text("Imported photos are stored on this device. Remove a saved copy without changing the original.")
                    Text("POZEA  ·  0.1.0",color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else if(current!=null) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TextButton({photo=null}) { Text("‹ Saved") }
                    AsyncImage(current,"Reference",Modifier.fillMaxWidth().height(320.dp))
                    Button({ perform {
                        if(!Settings.canDrawOverlays(this@MainActivity)) {
                            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))
                        } else {
                            startForegroundService(Intent(this@MainActivity,PoseOverlayService::class.java).putExtra("photo",current.name))
                        }
                    } }) { Text("Use this pose") }
                    Text("Allow display over other apps, then tap again. Tap the floating icon for opacity and visibility. Drag to move.")
                    Text("Collections",Modifier.padding(top=18.dp),style=MaterialTheme.typography.titleLarge)
                    TextButton({edit=""}) { Text("+ New collection") }
                    key(revision) {
                        groups.forEach { name ->
                            val ids=library.members(name)
                            Row {
                                Checkbox(current.name in ids,{ add ->
                                    library.group(name,if(add) ids+current.name else ids-current.name)
                                    revision++
                                })
                                Text(name,Modifier.padding(top=12.dp))
                            }
                        }
                    }
                    var removing by remember(current) { mutableStateOf(false) }
                    TextButton({ removing=true },enabled=!busy) { Text("Remove offline copy") }
                    if(removing) AlertDialog(
                        onDismissRequest={ removing=false },
                        title={ Text("Remove from Saved?") },
                        text={ Text("This removes the offline copy from every collection. Your original stays in your gallery.") },
                        confirmButton={ TextButton({
                            removing=false
                            perform { library.remove(current); photo=null }
                        }) { Text("Remove") } },
                        dismissButton={ TextButton({ removing=false }) { Text("Cancel") } }
                    )
                }
            } else {
                if(tab==1) {
                    Text("Your collections",style=MaterialTheme.typography.headlineSmall)

                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        TextButton({album=null;all=false}) {Text("Albums")}
                        TextButton({album=null;all=true}) {Text("All photos · "+photos.size)}
                        TextButton({edit=""}) {Text("+ New collection")}
                    }
                    if(album==null && !all && groups.isNotEmpty()) {
                        LazyVerticalGrid(GridCells.Fixed(2),Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                            items(groups,key={it}) { group ->
                                val members=library.members(group)
                                val files=photos.filter {it.name in members}
                                Column(Modifier.clickable {album=group}) {
                                    Box(Modifier.fillMaxWidth().aspectRatio(1.25f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.secondaryContainer),contentAlignment=Alignment.Center) {
                                        if(files.isEmpty()) Icon(painterResource(R.drawable.albums),null)
                                        else AsyncImage(files.first(),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                                    }
                                    Text(group,Modifier.padding(top=6.dp),style=MaterialTheme.typography.titleMedium)
                                    Text("${files.size} photos",style=MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    } else {
                    album?.let { name ->
                        Row {
                            Text(name,Modifier.weight(1f).padding(top=12.dp)); TextButton({edit=name}) { Text("Rename") }
                            var deleting by remember(name) { mutableStateOf(false) }
                            TextButton({deleting=true}) { Text("Delete collection") }
                            if(deleting) AlertDialog(
                                onDismissRequest={deleting=false},
                                title={Text("Delete $name?")},
                                text={Text("All photos will stay in Saved.")},
                                confirmButton={TextButton({
                                    library.drop(name)
                                    groups=library.groups()
                                    album=null
                                }) {Text("Delete")} },
                                dismissButton={TextButton({deleting=false}) {Text("Cancel")} }
                            )
                        }
                    }
                    val members=album?.let(library::members)
                    val visible=photos.filter { members==null || it.name in members }
                    if(visible.isEmpty()) Text("Add a gallery photo or open a saved photo to choose its collections.")
                    LazyVerticalGrid(GridCells.Fixed(2)) {
                        items(visible,key={it.name}) { file ->
                            AsyncImage(file,"Open pose",Modifier.padding(4.dp).aspectRatio(.76f).clickable {photo=file},contentScale=ContentScale.Crop)
                        }
                    }
                    }
                } else {
                    if(!online || !connected) {
                        if(online) Button({perform { pins=discovery.connect(this@MainActivity); connected=true }},enabled=!busy) { Text("Sign in with Google") }
                        Browse(history) { requested=it }
                    } else {
                        HomeBar(enabled=!busy) { term -> perform {pins=discovery.search(term)} }
                        if(!busy && pins.isEmpty()) Text("No poses found. Try another search.")
                    LazyVerticalGrid(GridCells.Fixed(2)) {
                        items(pins) { pin ->
                            Column(Modifier.padding(4.dp)) {
                                AsyncImage(pin.preview,pin.title,Modifier.fillMaxWidth().aspectRatio(.76f),contentScale=ContentScale.Crop)
                                Text(pin.title)
                                TextButton({perform { startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(pin.source))) }}) { Text("Pinterest ↗") }
                                if(pin.permitted) Button({perform {
                                    val file=photos.find { it.name==pin.id+".jpg" }
                                    select(file ?: library.save(null,discovery.fetch("/image/"+pin.id),pin.id))
                                }}) { Text(if(photos.any { it.name==pin.id+".jpg" }) "♥ Saved" else "♡ Like") }
                            }
                        }
                    }
                }
            }
        }
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().padding(end=if(tab==1) 12.dp else 0.dp),verticalAlignment=Alignment.CenterVertically) {
            NavigationBar(Modifier.weight(1f).height(64.dp),containerColor=Color.Transparent,windowInsets=WindowInsets(0)) {
                listOf("Home" to R.drawable.home,"Collections" to R.drawable.albums,"Settings" to R.drawable.controls).forEachIndexed { index,item ->
                    NavigationBarItem(tab==index,{tab=index;photo=null;album=null;all=false},
                        icon={Icon(painterResource(item.second),null)},label={Text(item.first,maxLines=1,style=MaterialTheme.typography.labelSmall)})
                }
            }
            if(tab==1) FilledIconButton({picker.launch("image/*")},Modifier.size(50.dp),enabled=!busy) {
                Icon(painterResource(R.drawable.plus),"Add image")
            }
        }
        }
        edit?.let { old ->
            var input by remember(old) { mutableStateOf(old) }
            val name=input.trim()
            val duplicate=name in groups && name!=old
            AlertDialog(onDismissRequest={edit=null},title={Text(if(old=="") "New collection" else "Rename collection")},
                text={OutlinedTextField(input,{input=it},singleLine=true,isError=duplicate,
                    label={Text(if(duplicate) "Name already used" else "Collection name")})},
                confirmButton={TextButton({
                    val ids=if(old.isEmpty()) setOfNotNull(photo?.name) else library.members(old)
                    library.group(name,ids,old)
                    groups=library.groups()
                    album=name
                    edit=null
                },enabled=name.isNotEmpty() && !duplicate) {Text("Save")} },
                dismissButton={TextButton({edit=null}) { Text("Cancel") }})
        }
    }
}
