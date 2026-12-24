package com.amine.anvil.ui.common

import android.graphics.BitmapFactory
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.amine.anvil.data.db.ExerciseEntity
import com.amine.anvil.ui.theme.*
import kotlinx.coroutines.*

@Composable
fun Movement(id: String, modifier: Modifier, frame: String = "start") {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, id, frame) {
        value = withContext(Dispatchers.IO) {
            context.assets.open("moves/$id-$frame.webp").use {
                BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply { inSampleSize=2 })
            }
        }
    }
    Box(modifier.background(Ink)) {
        bitmap?.let { Image(it.asImageBitmap(), "$id · $frame", Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
    }
}

@Composable
fun pictures(): Map<String,String> {
    val assets = LocalContext.current.assets
    return remember { assets.open("moves.txt").bufferedReader().useLines { rows ->
        rows.associate { it.substringBefore(" ") to it.substringAfter(" ") }
    } }
}

@Composable
fun ExercisePicture(id: String, onOpen: () -> Unit) {
    pictures()[id]?.let {
        Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick=onOpen),
            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Movement(it, Modifier.weight(1f).height(90.dp))
            Movement(it, Modifier.weight(1f).height(90.dp),"end")
        }
    }
}

@Composable
fun Guide(exercise: ExerciseEntity) {
    val slug = pictures()[exercise.id]
    var end by remember(exercise.id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (slug != null) {
            Movement(slug, Modifier.fillMaxWidth().height(166.dp).clickable { end = !end }, if (end) "end" else "start")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!end, { end = false }, { Text("01   Start") })
                FilterChip(end, { end = true }, { Text("02   Finish") })
            }
            if (exercise.id in listOf("Cable_Seated_Lateral_Raise", "V-Bar_Pulldown", "Triceps_Pushdown_-_Rope_Attachment"))
                Text("Movement reference · seat or attachment can differ.", style = MaterialTheme.typography.bodySmall)
        }
        if (exercise.primaryMuscle != "other") MuscleButton(exercise.primaryMuscle)
        if (exercise.instructions.isNotBlank()) Text(exercise.instructions, style = MaterialTheme.typography.bodyMedium, color = Muted)
    }
}
