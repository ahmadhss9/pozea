package com.pozea.app

import android.os.Bundle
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
            MaterialTheme(colorScheme=lightColorScheme(
                primary=Color(0xff252421),background=Color(0xfffaf9f6),
                surface=Color(0xfffaf9f6),secondaryContainer=Color(0xff252421),
                onSecondaryContainer=Color.White,outline=Color(0xff928d84),
                outlineVariant=Color(0xffd9d5cd),onSurfaceVariant=Color(0xff57534e)
            )) {
                Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) { Gallery() }
            }
        }
    }

    @Composable fun Gallery() {
        val library=remember { Library(applicationContext) }
        val discovery=remember { Discovery() }
        val scope=rememberCoroutineScope()
        var pins by remember { mutableStateOf(emptyList<Pin>()) }
        var photos by remember { mutableStateOf(library.photos()) }
        var groups by remember { mutableStateOf(library.groups()) }
        var album by remember { mutableStateOf<String?>(null) }
        var photo by remember { mutableStateOf<File?>(null) }
        var saved by remember { mutableStateOf(false) }
        var category by remember { mutableStateOf("All") }
        var settings by remember { mutableStateOf(false) }
        val previews=remember { Library(applicationContext,true) }
        var query by remember { mutableStateOf("") }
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
            album?.let { library.group(it,library.members(it)+file.name) }
            photo=file
            saved=true
        }
        val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if(uri!=null) perform { select(library.save(uri)) }
        }
        BackHandler(photo!=null || album!=null || settings) {
            if(settings) settings=false else if(photo!=null) photo=null else album=null
        }
        Column(Modifier.safeDrawingPadding().padding(horizontal=18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Text("P O Z E A",Modifier.padding(top=12.dp),style=MaterialTheme.typography.titleLarge)
                TextButton({ picker.launch("image/*") },enabled=!busy) { Text("+ Gallery") }
                TextButton({settings=!settings}) { Text(if(settings) "Done" else "Settings") }
            }
            if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            val current=photo
            if(settings) {
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                    Text("Settings",style=MaterialTheme.typography.headlineLarge)
                    Text("Floating guide",style=MaterialTheme.typography.titleLarge)
                    Text("Use the floating handle to move, resize or hide a guide. Lower opacity if your camera stops responding.")
                    OutlinedButton({perform { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName"))) }}) {Text("Overlay permission")}
                    HorizontalDivider()
                    Text("On-device processing",style=MaterialTheme.typography.titleLarge)
                    Text("ML Kit detects one person at a time. Imported photos and joint positions stay on this device. Built-in studies use hand-drawn points.")
                    Text("Clear temporary previews without removing collections or saved photos.")
                    OutlinedButton({ perform {
                        previews.photos().forEach { previews.remove(it) }
                        coil.Coil.imageLoader(applicationContext).memoryCache?.clear()
                        android.widget.Toast.makeText(applicationContext,"Previews cleared",android.widget.Toast.LENGTH_SHORT).show()
                    } }) { Text("Clear previews") }
                    Text("POZEA  ·  0.1.0",color=Color.DarkGray)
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
                    Text("Allow display over other apps, then tap again. Tap the floating icon for controls.")
                    var angles by remember(current) { mutableStateOf("") }
                    TextButton({ perform {
                        library.skeleton(current)
                        angles=jointAngles(current)
                    } },enabled=!busy) { Text("Show joint angles") }
                    if(angles.isNotEmpty()) Text(angles)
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
                Row {
                    FilterChip(!saved,{saved=false;album=null},{Text("Explore")})
                    Spacer(Modifier.width(10.dp))
                    FilterChip(saved,{saved=true},{Text("Saved · "+photos.size)})
                }
                if(saved) {
                    Text("Your collections",style=MaterialTheme.typography.headlineSmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        TextButton({edit=""}) { Text("+ New collection") }
                        FilterChip(album==null,{album=null},{Text("All photos")})
                        groups.forEach { name -> FilterChip(album==name,{album=name},{Text(name)}) }
                    }
                    album?.let { name ->
                        Row {
                            TextButton({edit=name}) { Text("Rename") }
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
                    val visible=photos.filter { file -> album?.let { file.name in library.members(it) } ?: true }
                    if(visible.isEmpty()) Text("Add a gallery photo or open a saved photo to choose its collections.")
                    LazyVerticalGrid(GridCells.Fixed(2)) {
                        items(visible,key={it.name}) { file ->
                            AsyncImage(file,"Open pose",Modifier.padding(4.dp).aspectRatio(.76f).clickable {photo=file},contentScale=ContentScale.Crop)
                        }
                    }
                } else {
                    Text("Find your pose",style=MaterialTheme.typography.headlineLarge)
                    if(BuildConfig.GOOGLE_CLIENT_ID.isNotBlank() && BuildConfig.POSE_FEED.isNotBlank())
                        Button({perform { pins=discovery.connect(this@MainActivity) }}) { Text("Sign in with Google") }
                    OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Search poses")})
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        (listOf("All")+studies.map { it.category }).forEach { name ->
                            FilterChip(category==name,{category=name},{Text(name)})
                        }
                    }
                    LazyVerticalGrid(GridCells.Fixed(2),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                        items(studies.filter { (category=="All" || category==it.category) && (it.title+" "+it.category).contains(query,true) },key={it.title}) { item ->
                            val preview by produceState<File?>(null,item) {
                                value=runCatching { previews.study(item) }.getOrNull()
                            }
                            val existing=photos.find { it.name=="study-"+studies.indexOf(item)+".jpg" }
                            Column(Modifier.clickable(enabled=!busy) { perform { select(existing ?: library.study(item)) } }) {
                                Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(10.dp),color=Color(item.color)) {
                                    AsyncImage(preview,item.title,Modifier.fillMaxWidth().aspectRatio(.75f))
                                }
                                Text(item.title,Modifier.padding(top=6.dp),style=MaterialTheme.typography.titleMedium)
                                Text(if(existing==null) "+ Save & open" else "✓ Saved",color=Color.DarkGray,style=MaterialTheme.typography.bodySmall)
                            }
                        }
                        items(pins.filter { it.title.contains(query,true) }) { pin ->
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
