package com.amine.anvil.ui.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.amine.anvil.TrainingWidget
import com.amine.anvil.domain.DayType
import com.amine.anvil.ui.theme.*

@Composable
fun WidgetPreview() {
    val context = LocalContext.current
    val manager = AppWidgetManager.getInstance(context)
    var live by remember { mutableStateOf(false) }
    var wide by remember { mutableStateOf(true) }
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        if (wide) FilterChip(live,{ live=!live },{ Text("Live") })
        FilterChip(wide,{ wide=true },{ Text("4 × 2") })
        FilterChip(!wide,{ wide=false },{ Text("2 × 2") })
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        for (running in if (wide) listOf(live) else listOf(false,true)) {
            key(wide,running) {
                AndroidView(factory = { ctx ->
                    TrainingWidget.render(ctx,wide,DayType.A,"Barbell bench press","60 kg × 5",1,14,
                        if(running) System.currentTimeMillis()-934000L else null)
                        .apply(ctx,android.widget.FrameLayout(ctx))
                }, modifier=Modifier.weight(1f).height(if (wide) 135.dp else 150.dp))
            }
        }
    }
    Text("Tap Start to begin your next day. Tap the widget background to change workouts.",style=MaterialTheme.typography.bodySmall,color=Muted)
    if(manager.isRequestPinAppWidgetSupported) {
        Button(onClick={ manager.requestPinAppWidget(ComponentName(context,TrainingWidget::class.java),null,null) }) {
            Text("Add to home screen")
        }
    }
}

@Composable
fun Evidence() {
    val context = LocalContext.current
    val opener = LocalUriHandler.current
    var credits by remember { mutableStateOf(false) }
    listOf(
        Triple("Strength & volume","Train regularly. Use heavier loads for strength and build weekly volume gradually. RIR means clean reps left in reserve. The first six sessions are a conservative starting point.","https://pubmed.ncbi.nlm.nih.gov/41843416/"),
        Triple("Warming up","Rehearse the lift at lighter loads. Keep heavier warm-up sets short. The exact ramp in the guide is an example.","https://pubmed.ncbi.nlm.nih.gov/39593476/"),
        Triple("Effort on small lifts","On curls, triceps, side and rear shoulders and leg extensions, only the last set goes to 0–1 reps left. Muscle grows a little more close to failure, strength does not depend on it.","https://pubmed.ncbi.nlm.nih.gov/38970765/"),
        Triple("Pulldown grip","Pick a comfortable grip and repeat it for several sessions. Change it in workout B before logging your first pulldown.","https://pubmed.ncbi.nlm.nih.gov/24662157/"),
        Triple("Muscle maps","Highlighting shows a target region. An electrical activity reading alone cannot tell you how much muscle you will gain.","https://pubmed.ncbi.nlm.nih.gov/35006527/")
    ).forEach { (name,note,url) ->
        TextButton({ opener.openUri(url) }) { Text("$name  ↗") }
        Text(note, style=MaterialTheme.typography.bodyMedium,color=Muted)
    }
    TextButton({ opener.openUri("https://www.youtube.com/shorts/s7c2XRX4y70") }) { Text("Jeff Nippard · Pulldown grips  ↗") }
    Text("Illustrations by Open Exercise Illustrations (CC0). Anatomy adapted from Écorché, BodyParts3D and Z-Anatomy (CC BY-SA 4.0).",style=MaterialTheme.typography.bodySmall,color=Muted)
    TextButton({ credits = !credits }) { Text("Model credits & license") }
    if(credits) Text(remember { context.assets.open("anatomy.md").bufferedReader().use { it.readText() } },style=MaterialTheme.typography.bodySmall)
}
