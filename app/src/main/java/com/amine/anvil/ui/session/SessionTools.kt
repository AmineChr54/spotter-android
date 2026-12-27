package com.amine.anvil.ui.session

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.amine.anvil.R
import com.amine.anvil.domain.*
import com.amine.anvil.ui.theme.*
import com.amine.anvil.ui.common.formatDuration

@Composable
fun BarLoad(total: Double) {
    val plates=platesFor(total) ?: return
    Row(Modifier.fillMaxWidth().padding(top=8.dp).clip(RoundedCornerShape(18.dp))
        .background(Ink).padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("20 kg bar   ·   Each side",style=MaterialTheme.typography.bodySmall,color=Muted)
            Text(if(plates.isEmpty()) "Empty bar" else plates.joinToString(" + "){
                if(it==1.25) "1.25" else it.formatKg()
            }+" kg",fontFamily=Sans,fontWeight=FontWeight.Bold,color=Paper)
        }
        PlateStack(plates)
    }
}

/** Weight with the plates for one side of the bar next to it. */
@Composable
fun BarTarget(label: String, total: Double) {
    val plates=platesFor(total)
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text(label,color=Fire,style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f))
        if(plates!=null) Column(horizontalAlignment=Alignment.End) {
            PlateStack(plates)
            Text(if(plates.isEmpty()) "Empty bar" else plates.joinToString(" + ") { if(it==1.25) "1.25" else it.formatKg() } + " each side",
                style=MaterialTheme.typography.bodySmall,color=Paper)
        }
    }
}

@Composable
private fun PlateStack(plates: List<Double>) {
    Box(Modifier.width(92.dp).height(54.dp),contentAlignment=Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth().height(8.dp).background(Muted,RoundedCornerShape(2.dp)))
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
            Box(Modifier.width(5.dp).height(18.dp).background(Paper))
            plates.take(7).forEach { size ->
                val color=when(size){20.0->Color(0xff84acff);15.0->Color(0xffffc363);10.0->Color(0xff91d6ad);else->Fire}
                Box(Modifier.width(if(size>=10)10.dp else 6.dp).height((20+size*1.6).dp)
                    .background(color,RoundedCornerShape(3.dp)))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Recap(state: SessionState, dismiss: () -> Unit, finish: () -> Unit) {
    val rows=state.exercises.filter { it.workingSets.isNotEmpty() }
    val next=DayType.next(listOf(state.dayType.name))
    ModalBottomSheet(onDismissRequest=dismiss,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()).padding(horizontal=22.dp),
            verticalArrangement=Arrangement.spacedBy(13.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Your session",style=MaterialTheme.typography.headlineMedium)
                    Text(state.dayType.label,color=Fire)
                }
                Image(painterResource(R.drawable.object2),null,Modifier.size(88.dp))
            }
            Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Ink).padding(18.dp),
                horizontalArrangement=Arrangement.SpaceBetween){
                listOf("Time" to formatDuration(state.startedAt,null),"Sets" to state.totalSets.toString(),
                    "Reps" to rows.sumOf { ex -> ex.workingSets.sumOf { it.reps } }.toString()).forEach { (k,v) ->
                    Column { Text(v,style=MaterialTheme.typography.titleLarge);Text(k,color=Muted) }
                }
            }
            rows.forEach { entry ->
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                  com.amine.anvil.ui.common.Thumb(entry.exercise.id,size=46.dp)
                  Column(Modifier.weight(1f)) {
                    Text(entry.lift?.title ?: entry.exercise.name,fontWeight=FontWeight.SemiBold)
                    Text(entry.workingSets.joinToString("   ·   ") {
                        (if(it.assisted)"Assisted" else if(it.weightKg==0.0)"BW" else it.weightKg.formatKg()+" kg") + " × " + it.reps
                    },style=MaterialTheme.typography.bodyMedium,color=Muted)
                  }
                }
            }
            if(state.dayType in DayType.rotation) Text("Up next    ${next.label}",color=Fire)
        }
        // Outside the scrolling part, so a long workout cannot push it off the screen.
        Column(Modifier.padding(horizontal=22.dp).padding(top=12.dp,bottom=20.dp)) {
            Button(finish,Modifier.fillMaxWidth().height(54.dp)) {Text("Save & finish")}
            TextButton(dismiss,Modifier.fillMaxWidth()){Text("Keep training")}
        }
    }
}
