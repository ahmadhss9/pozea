package com.pozea.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class Look(val title:String,val paper:Color,val ink:Color,val tint:Color,val isDark:Boolean=false) {
    SYSTEM("System default",Color.White,Color.Black,Color.LightGray),
    LINEN("Warm linen",Color(0xfffffaf3),Color(0xff78432e),Color(0xffffe2ce)),
    SAGE("Soft sage",Color(0xfff5f8f3),Color(0xff315849),Color(0xffd9eade)),
    BLUE("Coastal blue",Color(0xfff5f9ff),Color(0xff264d79),Color(0xffdceaff)),
    ROSE("Dusty rose",Color(0xfffff7f8),Color(0xff77394f),Color(0xffffdee6)),
    LILAC("Lilac mist",Color(0xfffaf7ff),Color(0xff574681),Color(0xffe9e0fc)),
    HONEY("Honey",Color(0xfffff9e8),Color(0xff73510c),Color(0xffffe5a4)),
    SEA("Sea glass",Color(0xfff1fbfa),Color(0xff145b63),Color(0xffc8eeea)),
    GRAPHITE("Graphite",Color(0xff181818),Color(0xffefefef),Color(0xff353535),true),
    PINE("Night forest",Color(0xff111f1c),Color(0xffa2e4cb),Color(0xff244039),true),
    INDIGO("Blue hour",Color(0xff141c30),Color(0xffb5ceff),Color(0xff273957),true),
    NIGHT("Midnight",Color(0xff17191e),Color(0xffffc9a5),Color(0xff363941),true);

    @Composable fun palette():ColorScheme {
        if(this==SYSTEM) return (if(isSystemInDarkTheme()) NIGHT else LINEN).palette()
        val dark=isDark
        val base=if(dark) darkColorScheme() else lightColorScheme()
        val text=if(dark) Color(0xfff8f5ef) else Color(0xff252422)
        return base.copy(background=paper,surface=paper,onBackground=text,onSurface=text,
            primary=ink,onPrimary=paper,secondary=ink,onSecondary=paper,surfaceTint=ink,
            primaryContainer=tint,onPrimaryContainer=ink,secondaryContainer=tint,onSecondaryContainer=ink,
            surfaceContainerHigh=paper,surfaceContainer=paper,surfaceVariant=tint,
            onSurfaceVariant=if(dark) Color(0xffd4d3d0) else Color(0xff514e4a))
    }
}

@Composable fun ThemeChoices(current:Look,choose:(Look)->Unit) {
    Text("Appearance",style=MaterialTheme.typography.titleLarge)
    Column {
        Look.entries.forEach { look ->
            val palette=look.palette()
            Row(Modifier.fillMaxWidth().clickable {choose(look)}.heightIn(min=48.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(30.dp).background(palette.secondaryContainer,CircleShape),
                    contentAlignment=Alignment.Center) {
                    Box(Modifier.size(14.dp).background(palette.primary,CircleShape))
                }
                Text(look.title,Modifier.weight(1f))
                RadioButton(current==look,null)
            }
        }
    }
}
