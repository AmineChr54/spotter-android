package com.amine.anvil.ui.common

import android.content.Context
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.amine.anvil.R
import com.amine.anvil.data.db.ExerciseEntity
import com.amine.anvil.ui.theme.*
import kotlinx.coroutines.*

/** Endless loop of one movement. [slug] is a file in assets/moves, see tools/make-loops.py. */
@Composable
fun Movement(slug: String, modifier: Modifier) {
    val context = LocalContext.current
    val clip by produceState<Drawable?>(null, slug) {
        value = null
        value = withContext(Dispatchers.IO) {
            runCatching { ImageDecoder.decodeDrawable(ImageDecoder.createSource(context.assets, "moves/$slug.webp")) }.getOrNull()
        }
    }
    DisposableEffect(clip) {
        val loop = clip as? AnimatedImageDrawable
        loop?.start()
        onDispose { loop?.stop() }
    }
    Box(modifier.background(Ink).semantics { contentDescription = slug.removePrefix("3d-").replace('-', ' ') }) {
        AndroidView({ ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } }, Modifier.fillMaxSize()) {
            if (it.drawable !== clip) it.setImageDrawable(clip)
        }
    }
}

private var moves: Map<String, String>? = null
private var similar: Map<String, String>? = null
private fun Context.table(file: String) = assets.open(file).bufferedReader().useLines { rows ->
    rows.filter { it.isNotBlank() }.associate { it.substringBefore(" ") to it.substringAfter(" ") }
}

/** Exercise id to clip name, for exercises whose clip shows a close relative. */
@Composable
fun similarPictures(): Map<String, String> {
    val context = LocalContext.current
    return remember { similar ?: context.table("similar.txt").also { similar = it } }
}

/** Exercise id to clip name. Warm-up steps, cardio and skill drills are in there too. */
@Composable
fun pictures(): Map<String, String> {
    val context = LocalContext.current
    val near = similarPictures()
    return remember { moves ?: (near + context.table("moves.txt")).also { moves = it } }
}

private val thumbs = android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(80)

/** Small still picture for lists. Your own exercises get the dumbbell. */
@Composable
fun Thumb(id: String, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 52.dp) {
    val context = LocalContext.current
    val slug = pictures()[id]
    val still by produceState(slug?.let { thumbs[it] }, slug) {
        value = slug?.let { name -> thumbs[name] ?: withContext(Dispatchers.IO) {
            runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.assets, "moves/$name.webp")) { decoder, info, _ ->
                    // Half size is plenty for a thumbnail.
                    decoder.setTargetSize((info.size.width / 2).coerceAtLeast(1), (info.size.height / 2).coerceAtLeast(1))
                }.asImageBitmap()
            }.getOrNull()?.also { thumbs.put(name, it) }
        } }
    }
    Box(modifier.size(size).clip(MaterialTheme.shapes.small).background(Ink), contentAlignment = Alignment.Center) {
        val picture = still
        if (picture != null) Image(picture, null, Modifier.fillMaxSize(),
            // Wide clips have empty sides, tall ones would lose the head.
            contentScale = if (picture.width > picture.height) ContentScale.Crop else ContentScale.Fit)
        else if (slug == null) Image(painterResource(R.drawable.object0), null, Modifier.fillMaxSize().padding(6.dp))
    }
}

@Composable
fun ExercisePicture(id: String, name: String, onOpen: () -> Unit) {
    val slug = pictures()[id]
    if (slug == null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Thumb(id, size = 72.dp)
        ShortButton(id, name)
    }
    else Box {
        Movement(slug, Modifier.fillMaxWidth().height(200.dp).clip(MaterialTheme.shapes.medium).clickable(onClick = onOpen))
        ShortButton(id, name, Modifier.align(Alignment.TopEnd).padding(8.dp))
    }
}

/** Exercises without a clip of their own, and how the borrowed one differs. */
private val shownAs = mapOf(
    "One_Arm_Lat_Pulldown" to "Shown with both arms. Do one side at a time.",
    "Cable_Rear_Delt_Fly" to "Shown with dumbbells. Same arm path on the cable.",
    "Cable_Preacher_Curl" to "Shown with a barbell. Same arm path on the cable.",
    "Leverage_Deadlift" to "Shown with a free bar. Same movement, the machine guides it.",
    "Single-Leg_Leg_Extension" to "Shown with both legs. Do one side at a time.",
    "Seated_Barbell_Military_Press" to "Shown standing. You sit.",
)

/** The first [n] sentences, enough to set up and move. */
private fun String.brief(n: Int) = split(Regex("(?<=[.!?])\\s+")).take(n).joinToString(" ")

@Composable
fun Guide(exercise: ExerciseEntity) {
    val slug = pictures()[exercise.id]
    var all by remember(exercise.id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (slug != null) Movement(slug, Modifier.fillMaxWidth().height(260.dp).clip(MaterialTheme.shapes.medium))
        val note = shownAs[exercise.id] ?: if (exercise.id in similarPictures()) "This picture shows a very similar exercise. Watch the video for the exact one." else null
        note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Muted) }
        ShortButton(exercise.id, exercise.name)
        if (exercise.primaryMuscle != "other") MuscleButton(exercise.primaryMuscle)
        com.amine.anvil.domain.tipFor(exercise.id)?.let { tip ->
            Hint("Grip", tip.grip)
            Hint("Common mistakes", tip.mistakes.joinToString("\n") { "✕  $it" })
            Hint("Yours looks different?", tip.differs)
        }
        if (exercise.instructions.isNotBlank()) {
            val short = exercise.instructions.brief(2)
            Text(if (all) exercise.instructions else short, style = MaterialTheme.typography.bodyMedium, color = Muted)
            if (short.length < exercise.instructions.length) TextButton({ all = !all }) { Text(if (all) "Less" else "Full steps") }
        }
    }
}

/** The reason behind a lift, one tap away. */
@Composable
fun WhyButton(slot: String) {
    val why = com.amine.anvil.domain.whyFor(slot) ?: return
    val opener = androidx.compose.ui.platform.LocalUriHandler.current
    var open by remember(slot) { mutableStateOf(false) }
    if (open) Surface(shape = MaterialTheme.shapes.medium, color = Ink, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp)) {
            Text(why.text, style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton({ runCatching { opener.openUri(why.url) } }, contentPadding = PaddingValues(0.dp)) { Text("${why.study}  ↗") }
                TextButton({ open = false }) { Text("Close", color = Muted) }
            }
        }
    } else TextButton({ open = true }, contentPadding = PaddingValues(0.dp)) { Text("Why this exercise?") }
}

@Composable
private fun Hint(title: String, text: String) = Column {
    Text(title, style = MaterialTheme.typography.labelLarge, color = Fire)
    Text(text, style = MaterialTheme.typography.bodyLarge)
}
