package com.pozea.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import org.json.JSONArray

private data class Study(val code:String,val collection:String,val category:String,val title:String,val paths:List<String>)
private val angles=listOf("Front","Above","Below","Side","Diagonal")

@Composable
fun Catalog(onSave:(String,String)->Unit,onUse:(String)->Unit) {
    val assets=LocalContext.current.assets
    val poses=remember {
        val data=JSONArray(assets.open("catalog.json").bufferedReader().use { it.readText() })
        List(data.length()) { index ->
            val row=data.getJSONArray(index)
            Study(row.getString(0),row.getString(1),row.getString(2),row.getString(3),
                List(5) { if(row.getJSONArray(4).isNull(it)) "" else "poses/"+row.getJSONArray(4).getString(it) })
        }
    }
    var line by rememberSaveable { mutableStateOf<String?>(null) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var angle by rememberSaveable { mutableIntStateOf(0) }
    val current=poses.find { it.code==selected }
    val grid=rememberLazyGridState()
    fun back() {
        if(selected!=null) selected=null else { line=null; category=null }
    }
    BackHandler(line!=null) {back()}
    if(line==null) {
        Text("288 poses  ·  1,439 views  ·  Offline",style=MaterialTheme.typography.bodyMedium)
        LazyVerticalGrid(GridCells.Fixed(2),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            items(listOf("Everyday","Portrait","Duo","Glamour")) { name ->
                val group=poses.filter {it.collection==name}
                Tile(group.first().paths.first(),name,"${group.size} poses") {line=name}
            }
        }
    } else if(current!=null) {
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            TextButton({back()}) { Text("‹  ${current.collection}  /  ${current.category}") }
            Text(current.title,style=MaterialTheme.typography.titleLarge)
            val path=current.paths[angle]
            AsyncImage("file:///android_asset/$path",current.title+" · "+angles[angle],
                Modifier.fillMaxWidth().height(300.dp),contentScale=ContentScale.Fit)
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                angles.forEachIndexed { i,label -> if(current.paths[i].isNotEmpty()) FilterChip(angle==i,{angle=i},{Text(label)}) }
            }
            Button({onUse(path)},Modifier.fillMaxWidth()) {Text("Use this angle")}
            OutlinedButton({onSave(path,current.code+"-"+angle)},Modifier.fillMaxWidth()) {Text("Add to my collections")}
        }
    } else {
        TextButton({back()}) { Text("‹  Built-in  /  $line") }
        val group=poses.filter {it.collection==line}
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            FilterChip(category==null,{category=null},{Text("All")})
            group.map {it.category}.distinct().forEach {name ->
                FilterChip(category==name,{category=name},{Text(name)})
            }
        }
        LazyVerticalGrid(GridCells.Fixed(2),state=grid,horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            items(group.filter {category==null || it.category==category},key={it.code}) {pose ->
                Tile(pose.paths.first(),pose.title,pose.category) { angle=0; selected=pose.code }
            }
        }
    }
}

@Composable private fun Tile(path:String,title:String,caption:String,open:()->Unit) {
    Column(Modifier.clickable(onClick=open)) {
        AsyncImage("file:///android_asset/$path",title,Modifier.fillMaxWidth().aspectRatio(.82f)
            .clip(RoundedCornerShape(12.dp)).background(androidx.compose.ui.graphics.Color.White),contentScale=ContentScale.Fit)
        Text(title,Modifier.padding(top=6.dp),style=MaterialTheme.typography.titleMedium,maxLines=2)
        Text(caption,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
