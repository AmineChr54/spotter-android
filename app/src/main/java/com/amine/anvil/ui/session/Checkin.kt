package com.amine.anvil.ui.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.amine.anvil.data.db.CheckinEntity
import com.amine.anvil.domain.*
import com.amine.anvil.ui.theme.*

private val moods = listOf(Color(0xFFFF8E8E), Color(0xFFFFB27A), Color(0xFFFFDC7C), Color(0xFFB4E88D), Color(0xFFCAB2FF))

/** One required tap. The rest only shows up after it, and all of it can be skipped. */
@Composable
fun Checkin(workoutId: Long, onSave: (CheckinEntity) -> Unit, onSkip: () -> Unit) {
    var energy by remember { mutableIntStateOf(0) }
    var meal by remember { mutableStateOf<String?>(null) }
    var coffee by remember { mutableStateOf<String?>(null) }
    var crowd by remember { mutableStateOf<String?>(null) }
    val mood by animateColorAsState(moods.getOrElse(energy - 1) { Fire }, label = "mood")
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .background(Brush.verticalGradient(listOf(lerp(Panel, mood, .24f), Panel)))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("How do you feel today?", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(onSkip, Modifier.offset(x = 8.dp)) { Icon(Icons.Outlined.Close, "Skip check-in", tint = Muted) }
        }
        Row(Modifier.fillMaxWidth()) {
            energyLabels.forEachIndexed { n, label ->
                Face(n, label, energy == n + 1, energy == 0, Modifier.weight(1f)) { energy = n + 1 }
            }
        }
        AnimatedVisibility(energy > 0) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Question(Icons.Outlined.Restaurant, "Last meal", mealLabels, meal, mood) { meal = it }
                Question(Icons.Outlined.Coffee, "Last coffee", coffeeLabels, coffee, mood) { coffee = it }
                Question(Icons.Outlined.Groups, "How full is the gym?", crowdLabels, crowd, mood) { crowd = it }
                Button(
                    onClick = { onSave(CheckinEntity(workoutId, energy, meal, coffee, crowd, System.currentTimeMillis())) },
                    colors = ButtonDefaults.buttonColors(containerColor = mood, contentColor = Ink),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(52.dp),
                ) { Text("Let's go") }
            }
        }
    }
}

/** Drawn, so it fits the app on every phone. [level] runs from 0 (flat) to 4 (great). */
@Composable
private fun Face(level: Int, label: String, picked: Boolean, fresh: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val size by animateFloatAsState(if (picked) 1.14f else if (fresh) 1f else .86f, label = "size")
    val color by animateColorAsState(if (picked || fresh) moods[level] else lerp(Panel, moods[level], .35f), label = "color")
    Column(
        modifier.clip(MaterialTheme.shapes.medium).selectable(picked, role = Role.RadioButton, onClick = onPick)
            .semantics { contentDescription = "Energy: $label" }.padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(Modifier.size(50.dp).graphicsLayer { scaleX = size; scaleY = size }) {
            val w = this.size.width
            drawCircle(color)
            val line = Stroke(w * .065f, cap = StrokeCap.Round)
            listOf(.33f, .67f).forEach { x ->
                when (level) {
                    // Tired eyes are lines, happy ones are arches.
                    0 -> drawLine(Ink, Offset(w * (x - .08f), w * .43f), Offset(w * (x + .08f), w * .43f), line.width, StrokeCap.Round)
                    4 -> drawArc(Ink, 180f, 180f, false, Offset(w * (x - .09f), w * .33f), Size(w * .18f, w * .18f), style = line)
                    else -> drawRoundRect(Ink, Offset(w * (x - .045f), w * .33f), Size(w * .09f, w * .15f), CornerRadius(w * .045f))
                }
            }
            val bend = listOf(-.09f, -.05f, 0f, .1f, .17f)[level] * w
            val y = w * .65f
            val mouth = Path().apply {
                moveTo(w * .31f, y - bend / 2)
                quadraticTo(w * .5f, y + bend * 1.5f, w * .69f, y - bend / 2)
                if (level == 4) close()
            }
            if (level == 4) drawPath(mouth, Ink)
            drawPath(mouth, Ink, style = line)
        }
        Text(label, color = if (picked) moods[level] else Muted, style = MaterialTheme.typography.labelLarge)
    }
}

/** Tapping the picked answer again clears it. */
@Composable
private fun Question(icon: ImageVector, title: String, labels: List<String>, picked: String?, mood: Color, onPick: (String?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = mood, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        Row(Modifier.fillMaxWidth().clip(CircleShape).background(Ink.copy(alpha = .55f)).padding(4.dp)) {
            labels.forEach { label ->
                val on = label == picked
                Box(
                    Modifier.weight(1f).clip(CircleShape).background(if (on) mood else Color.Transparent)
                        .selectable(on, role = Role.RadioButton) { onPick(label.takeIf { !on }) }.padding(vertical = 11.dp),
                    Alignment.Center,
                ) { Text(label, color = if (on) Ink else Paper, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
            }
        }
    }
}
