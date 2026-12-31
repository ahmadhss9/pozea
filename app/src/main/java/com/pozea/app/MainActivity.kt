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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.io.File
import kotlinx.coroutines.launch
import com.pozea.app.overlay.PoseOverlayService

class MainActivity:ComponentActivity() {
    private var refresh by mutableIntStateOf(0)
    override fun onResume() {
        super.onResume()
        refresh++
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val stylePrefs=remember { getSharedPreferences("guide",0) }
            var look by remember { mutableStateOf(Look.entries.firstOrNull { it.name==stylePrefs.getString("look","SYSTEM") } ?: Look.SYSTEM) }
            val colors=look.palette()
            SideEffect {
                val bars=androidx.core.view.WindowCompat.getInsetsController(window,window.decorView)
                bars.isAppearanceLightStatusBars=colors.background.luminance()>0.5f
                bars.isAppearanceLightNavigationBars=colors.background.luminance()>0.5f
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
        val scope=rememberCoroutineScope()
        var photos by remember { mutableStateOf(library.photos()) }
        var groups by remember { mutableStateOf(library.groups()) }
        var album by remember { mutableStateOf<String?>(null) }
        var photo by remember { mutableStateOf<File?>(null) }
        var tab by rememberSaveable { mutableIntStateOf(1) }
        val settings=tab==2
        var all by rememberSaveable { mutableStateOf(true) }

        var assigning by rememberSaveable { mutableStateOf<String?>(null) }
        val prefs=remember { getSharedPreferences("guide",0) }

        var welcome by rememberSaveable { mutableStateOf(!prefs.getBoolean("introSeen",false)) }
        var tree by remember { mutableStateOf(prefs.getString("pinsTree",null)?.let(Uri::parse)) }
        var pins by remember { mutableStateOf(emptyList<PinFile>()) }
        var folderError by remember { mutableStateOf(false) }
        val flag=Intent.FLAG_GRANT_READ_URI_PERMISSION
        fun changeFolder(next:Uri?) {
            val old=tree
            if(next!=null) {
                try { contentResolver.takePersistableUriPermission(next,flag) }
                catch(e:SecurityException) {
                    android.widget.Toast.makeText(this,"Choose a folder that allows access.",android.widget.Toast.LENGTH_LONG).show()
                    return
                }
            }
            if(old!=null && old!=next) runCatching { contentResolver.releasePersistableUriPermission(old,flag) }
            prefs.edit().putString("pinsTree",next?.toString()).apply()
            pins=emptyList()
            tree=next
            refresh++
        }
        val folderPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if(uri!=null) { changeFolder(uri); album=null; all=true }
        }
        fun chooseFolder() {
            val pictures=android.provider.DocumentsContract.buildDocumentUri("com.android.externalstorage.documents","primary:Pictures")
            folderPicker.launch(tree ?: pictures)
        }
        fun dismissIntro() { prefs.edit().putBoolean("introSeen",true).apply();welcome=false }
        if(welcome && assigning==null) Welcome({dismissIntro()},{dismissIntro();chooseFolder()})
        LaunchedEffect(tree,refresh,tab) {
            folderError=false
            val folder=tree ?: return@LaunchedEffect
            if(tab==1) try { pins=readPins(folder) }
            catch(e:kotlinx.coroutines.CancellationException) { throw e }
            catch(e:Exception) { pins=emptyList(); folderError=true }
        }
        val localNames=remember(photos) { photos.map { it.name }.toSet() }
        val linked=remember(pins,localNames) { pins.filterNot { it.id+".jpg" in localNames } }
        val count=photos.size+linked.size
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
        BackHandler(photo!=null || album!=null || settings || !all) {
            if(photo!=null) photo=null else if(album!=null) album=null else {tab=1;all=true}
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            if(tab==2) Text("P O Z E A",Modifier.padding(vertical=10.dp),style=MaterialTheme.typography.titleLarge)
            if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            val current=photo
            if(settings) {
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                    Text("Settings",style=MaterialTheme.typography.headlineLarge)
                    ThemeChoices(look,choose)
                    HorizontalDivider()
                    Text("Floating guide",style=MaterialTheme.typography.titleLarge)
                    var opacity by remember { mutableFloatStateOf(prefs.getInt("opacity",25).toFloat()) }
                    Text("Opacity  ·  "+opacity.toInt()+"%")
                    Slider(opacity,{opacity=it; prefs.edit().putInt("opacity",it.toInt()).apply()},valueRange=10f..100f)
                    Text("Tap the floating icon to adjust opacity, hide or close. Drag the icon to move. High opacity may block camera touches.")
                    OutlinedButton({perform { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName"))) }}) {Text("Overlay permission")}
                    HorizontalDivider()
                    Text("Pins folder",style=MaterialTheme.typography.titleLarge)
                    Text(tree?.let {android.provider.DocumentsContract.getTreeDocumentId(it).substringAfterLast('/')} ?: "No folder connected")
                    OutlinedButton({chooseFolder()}) {Text(if(tree==null) "Choose folder" else "Change folder")}
                    if(tree!=null) TextButton({changeFolder(null)}) {Text("Disconnect folder")}
                    TextButton({welcome=true}) {Text("How POZEA works")}
                    Text("Privacy",style=MaterialTheme.typography.titleLarge)
                    Text("Imported photos are stored on this device. Remove a saved copy without changing the original.")
                    Text("POZEA  ·  0.1.0",color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else if(current!=null) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TextButton({photo=null}) { Text("‹ Collections") }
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
                        text={ Text("This removes the offline copy from every collection. Your original stays in your gallery and may still appear in All from your linked folder.") },
                        confirmButton={ TextButton({
                            removing=false
                            perform { library.remove(current); photo=null }
                        }) { Text("Remove") } },
                        dismissButton={ TextButton({ removing=false }) { Text("Cancel") } }
                    )
                }
            } else {
                if(tab==1) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        Text("Your collections",Modifier.weight(1f),style=MaterialTheme.typography.headlineSmall)
                        FilledTonalIconButton({picker.launch("image/*")},Modifier.size(48.dp),enabled=!busy) {
                            Icon(painterResource(R.drawable.add_photo),"Add image",Modifier.size(26.dp))
                        }
                    }

                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        FilterChip(all && album==null,{album=null;all=true},{Text("All · $count")})
                        FilterChip(!all || album!=null,{album=null;all=false},{Text("Albums")})
                        TextButton({edit=""}) {Text("+ New collection")}
                    }
                    if(album==null && !all) {
                        if(groups.isEmpty()) Text("Create a collection to organize your photos.")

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
                    if(album==null) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text(when {
                                tree==null -> "Show your Pinterest downloads"
                                folderError -> "Folder unavailable. Choose it again."
                                else -> "${android.provider.DocumentsContract.getTreeDocumentId(tree!!).substringAfterLast('/')} · ${pins.size} photos"
                            },Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
                            TextButton({if(tree==null || folderError) chooseFolder() else refresh++}) {
                                Text(if(tree==null || folderError) "Choose folder" else "Refresh")
                            }
                        }
                    }
                    if(visible.isEmpty() && (album!=null || linked.isEmpty())) Text("Use the photo + button to add a picture.")
                    LazyVerticalGrid(GridCells.Fixed(2)) {
                        if(album==null) items(linked,key={it.id}) { pin ->
                            AsyncImage(pin.uri,"Open folder photo",Modifier.padding(4.dp).aspectRatio(.76f).clickable(enabled=!busy) {
                                perform { photo=library.save(pin.uri,id=pin.id) }
                            },contentScale=ContentScale.Crop)
                        }
                        items(visible,key={it.name}) { file ->
                            AsyncImage(file,"Open pose",Modifier.padding(4.dp).aspectRatio(.76f).clickable {photo=file},contentScale=ContentScale.Crop)
                        }
                    }
                    }
                }
            }
        }
        HorizontalDivider()
            NavigationBar(Modifier.fillMaxWidth().height(64.dp),containerColor=Color.Transparent,windowInsets=WindowInsets(0)) {
                listOf("Collections" to R.drawable.albums,"Settings" to R.drawable.controls).forEachIndexed { index,item ->
                    NavigationBarItem(tab==index+1,{tab=index+1;photo=null;album=null;all=true},
                        icon={Icon(painterResource(item.second),null)},label={Text(item.first,maxLines=1,style=MaterialTheme.typography.labelSmall)})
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
