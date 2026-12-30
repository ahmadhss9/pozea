package com.pozea.app

import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.net.Uri
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val WarmWhite = Color(0xFFFAF9F7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { PozeaApp() } }
}

@Composable fun PozeaApp() {
    var selected by remember { mutableIntStateOf(0) }
    var galleryUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { galleryUri = it }
    val tabs = listOf("Explore", "Saved", "Settings")
    MaterialTheme(colorScheme = lightColorScheme(background = WarmWhite, surface = WarmWhite, primary = Color(0xFF202020))) {
        Scaffold(containerColor = WarmWhite, bottomBar = {
            NavigationBar(containerColor = WarmWhite) {
                listOf(Icons.Outlined.Explore, Icons.Outlined.BookmarkBorder, Icons.Outlined.Settings).forEachIndexed { i, icon ->
                    NavigationBarItem(selected == i, { selected = i }, icon = { Icon(icon, tabs[i]) }, label = { Text(tabs[i]) })
                }
            }
        }) { padding -> Column(Modifier.padding(padding).padding(horizontal = 20.dp).fillMaxSize()) {
            Spacer(Modifier.height(28.dp)); Text("POZEA", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp)); when (selected) { 0 -> ExploreScreen { picker.launch("image/*") }; 1 -> if (galleryUri != null) { Text("Saved poses", style = MaterialTheme.typography.headlineMedium); Spacer(Modifier.height(20.dp)); AsyncImage(galleryUri, "Selected pose", Modifier.fillMaxWidth().height(300.dp), contentScale = ContentScale.Crop) } else EmptyScreen("Your saved poses", "Choose a photo from your gallery to start your personal pose library."); else -> SettingsScreen() }
        }}
    }
}

@Composable private fun ExploreScreen(onPick: () -> Unit) { Text("Find your next pose", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 26.dp)); Text("Simple guides for better photographs.", color = Color.Gray); Spacer(Modifier.height(24.dp)); OutlinedTextField(value = "", onValueChange = {}, placeholder = { Text("Search poses") }, leadingIcon = { Icon(Icons.Outlined.Search, null) }, modifier = Modifier.fillMaxWidth()); Spacer(Modifier.height(20.dp)); Button(onClick = onPick) { Icon(Icons.Outlined.AddPhotoAlternate, null); Spacer(Modifier.width(8.dp)); Text("Add from gallery") }; Spacer(Modifier.height(28.dp)); Text("Categories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(12.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Standing", "Portrait", "Outdoor").forEach { AssistChip(onClick = {}, label = { Text(it) }) } }; Spacer(Modifier.height(36.dp)); EmptyScreen("Pinterest inspiration", "Connect Pinterest to browse and save permitted Pins.") }
@Composable private fun SettingsScreen() { val context = androidx.compose.ui.platform.LocalContext.current; Text("Settings", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 26.dp)); Spacer(Modifier.height(20.dp)); ListItem(headlineContent = { Text("Pinterest account") }, supportingContent = { Text("Not connected") }, leadingContent = { Icon(Icons.Outlined.Link, null) }); ListItem(headlineContent = { Text("Overlay permission") }, supportingContent = { Text("Allow POZEA to float over your camera") }, leadingContent = { Icon(Icons.Outlined.Layers, null) }, trailingContent = { Button(onClick = { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + context.packageName))) }) { Text("Allow") } }); ListItem(headlineContent = { Text("Start guide") }, supportingContent = { Text("Show the floating POZEA guide") }, leadingContent = { Icon(Icons.Outlined.PlayArrow, null) }, trailingContent = { Button(onClick = { context.startService(Intent(context, com.pozea.app.overlay.PoseOverlayService::class.java)) }) { Text("Start") } }); ListItem(headlineContent = { Text("Privacy") }, supportingContent = { Text("Pose processing is designed for local use") }, leadingContent = { Icon(Icons.Outlined.Lock, null) }) }
@Composable private fun EmptyScreen(title: String, message: String) { Column { Spacer(Modifier.height(28.dp)); Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp)); Text(message, color = Color.Gray) } }
