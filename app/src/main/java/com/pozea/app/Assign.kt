package com.pozea.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File

@Composable fun Assign(file:File,groups:List<String>,initial:String?,finish:(String?)->Unit) {
    var choice by remember(file) { mutableStateOf(initial) }
    var creating by remember(file) { mutableStateOf(groups.isEmpty()) }
    var name by remember(file) { mutableStateOf("") }
    val duplicate=name.trim() in groups
    AlertDialog(onDismissRequest={finish(null)},shape=RoundedCornerShape(22.dp),
        title={Text("Save to a collection")},
        text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    AsyncImage(file,null,Modifier.size(62.dp).clip(RoundedCornerShape(12.dp)),contentScale=ContentScale.Crop)
                    Text("Saved offline in All photos",Modifier.padding(start=14.dp))
                }
                if(groups.isNotEmpty()) OutlinedButton({creating=!creating},Modifier.fillMaxWidth()) {
                    Text(if(creating) "Choose existing" else "+ New collection")
                }
                if(creating) OutlinedTextField(name,{name=it},Modifier.fillMaxWidth(),singleLine=true,
                    label={Text(if(duplicate) "Name already used" else "Collection name")},isError=duplicate)
                if(!creating) groups.forEach { group ->
                    val selected=choice==group
                    Surface(onClick={choice=group},shape=RoundedCornerShape(12.dp),
                        color=if(selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface) {
                        Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
                            Text(group,Modifier.weight(1f))
                            RadioButton(selected,null)
                        }
                    }
                }
            }
        },
        confirmButton={Button({finish(if(creating) name.trim() else choice)},
            enabled=if(creating) name.isNotBlank() && !duplicate else choice!=null) {
            Text(if(creating) "Create & add" else "Add photo")
        }},
        dismissButton={TextButton({finish(null)}) {Text("Later")}})
}
