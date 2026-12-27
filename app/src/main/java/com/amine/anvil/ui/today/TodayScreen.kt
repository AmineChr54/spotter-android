package com.amine.anvil.ui.today

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.amine.anvil.R
import com.amine.anvil.domain.*
import com.amine.anvil.ui.common.*
import com.amine.anvil.ui.session.*
import com.amine.anvil.ui.theme.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun Tag(text:String,color:Color=Muted) {
    Text(text,fontFamily=Sans,fontSize=11.sp,fontWeight=FontWeight.Bold,letterSpacing=.9.sp,color=color)
}

@Composable
private fun Tile(index:Int,label:String,value:String,caption:String,modifier:Modifier,action:()->Unit) {
    val accent=listOf(Color(0xffc7adff),Color(0xffd9f592),Color(0xffffc57c),Color(0xff97c6ff))[index]
    val icon=listOf(R.drawable.object0,R.drawable.object1,R.drawable.object2,R.drawable.object3)[index]
    val tall=index==0||index==3
    val fg=if(index==0) Ink else Paper
    Surface(action,modifier.fillMaxWidth(),shape=RoundedCornerShape(28.dp),
        border=BorderStroke(1.dp,accent.copy(.16f)),color=if(index==0)accent else Panel) {
        Column(Modifier.background(Brush.linearGradient(listOf(
            if(index==0) Color(0xffe6dcff) else accent.copy(.15f),Color.Transparent)))) {
            Row(Modifier.fillMaxWidth().padding(15.dp,13.dp,13.dp,0.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(label,Modifier.weight(1f),fontFamily=Sans,fontSize=13.sp,fontWeight=FontWeight.Medium,
                    color=if(index==0)Ink.copy(.74f) else accent)
                Icon(if(index==0) Icons.Outlined.PlayCircle else Icons.Outlined.NorthEast,null,
                    modifier=Modifier.size(if(index==0)24.dp else 17.dp),tint=fg)
            }
            Text(value,Modifier.padding(start=15.dp,end=6.dp,top=3.dp),color=fg,fontFamily=Sans,
                fontSize=if(value.length>8)22.sp else 25.sp,lineHeight=28.sp,letterSpacing=(-.8).sp,fontWeight=FontWeight.Bold)
            if(caption.isNotEmpty()) Text(caption,Modifier.padding(start=15.dp,top=2.dp),color=fg.copy(.74f),
                fontFamily=Sans,fontSize=12.sp,lineHeight=15.sp)
            Box(Modifier.fillMaxWidth().height(if(tall) 137.dp else 92.dp)) {
                Image(painterResource(icon),null,Modifier.align(Alignment.BottomCenter).fillMaxHeight().fillMaxWidth()
                    .graphicsLayer { scaleX=if(tall)1.03f else .94f;scaleY=scaleX;translationY=if(tall) 5f else -5f })
            }
        }
    }
}

@Composable
private fun Week(state:TodayState,onHistory:()->Unit) {
    val date=java.time.LocalDate.now()
    val days=state.recent.map { java.time.Instant.ofEpochMilli(it.startedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate() }
    Row(Modifier.fillMaxWidth().clickable(onClick=onHistory).padding(vertical=14.dp),horizontalArrangement=Arrangement.SpaceBetween){
        repeat(7){ i ->
            val d=date.minusDays((date.dayOfWeek.value-1-i).toLong())
            val today=d==date
            Column(Modifier.clip(CircleShape).background(if(today) Fire else Color.Transparent)
                .padding(vertical=8.dp).width(39.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Text(d.dayOfWeek.name.take(1),color=if(today) Ink else Muted,fontFamily=Sans,fontSize=11.sp)
                Text(d.dayOfMonth.toString(),color=if(today) Ink else Paper,fontWeight=FontWeight.Bold,fontFamily=Sans,fontSize=16.sp)
                Box(Modifier.size(4.dp).background(if(d in days) (if(today)Ink else Fire) else Color.Transparent,CircleShape))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(state: TodayState, onPick: (DayType, Boolean) -> Unit, onResume: (Long) -> Unit,
                onOpenRecord: () -> Unit, onHistory: () -> Unit, onCancel: () -> Unit) {
    if (!state.ready) return
    val active=state.active
    var choice by remember(state.suggestion,active?.id,state.coach.lastId) { mutableStateOf(state.suggestion) }
    val day=active?.let { DayType.from(it.dayType) } ?: choice
    var quick by remember(day) { mutableStateOf(false) }
    val short=if(active==null) quick else active.note?.contains("short")==true
    val plan = remember(state,day,short) {
        state.coach.plan(day, short, state.swaps, state.live, active?.note?.contains("intro") ?: state.coach.intro, state.strictPullups).arrange(active?.note, state.live)
    }
    val moves = plan.map { it.lift }
    val current = plan.firstNotNullOfOrNull { rx ->
        val done = state.live.count { it.exerciseId == rx.lift.id }
        rx.targets.getOrNull(done)?.let { rx.lift.title to it.label(rx.each) }
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(active?.id) {
        while(active != null) { now=System.currentTimeMillis(); delay(1000) }
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val cardio by remember { (context.applicationContext as com.amine.anvil.AnvilApp).settings.cardio }.collectAsState(com.amine.anvil.domain.Cardio.JACKS)
    var sheet by remember { mutableStateOf("") }
    var body by remember { mutableStateOf(false) }
    var cancelling by remember { mutableStateOf(false) }
    val date=LocalDateTime.now()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=17.dp)) {
        Row(Modifier.fillMaxWidth().padding(top=14.dp),verticalAlignment=Alignment.CenterVertically){
            Icon(painterResource(R.drawable.mark),null,tint=Fire,modifier=Modifier.size(33.dp))
            Text("Spotter",Modifier.padding(start=6.dp).weight(1f),fontFamily=Sans,fontSize=30.sp,letterSpacing=(-1.5).sp,fontWeight=FontWeight.Black)
            Text(date.format(DateTimeFormatter.ofPattern("MMM yyyy",Locale.ENGLISH)),fontFamily=Sans,fontSize=14.sp,color=Muted)
        }
        Week(state,onHistory)
        Text("${state.streak.thisWeek} of $WEEK_GOAL this week" + if(state.streak.weeks>0) "  ·  ${state.streak.weeks}-week streak" else "",
            Modifier.padding(bottom=12.dp),color=if(state.streak.thisWeek>=WEEK_GOAL) Fire else Muted,fontFamily=Sans,fontSize=13.sp)
        Row(Modifier.fillMaxWidth().padding(bottom=14.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(if(active!=null) "In progress" else "Up next",Modifier.weight(1f),fontFamily=Sans,fontSize=25.sp,
                fontWeight=FontWeight.Bold,letterSpacing=(-.8).sp)
            Surface({ sheet="plan" },shape=CircleShape,color=Panel) {
                Row(Modifier.padding(12.dp,7.dp),verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Tune,null,tint=Fire,modifier=Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(if (active != null) "View workout" else if (moves.isEmpty()) day.label else if(short) "Quick · Change" else "Change workout",color=Paper,fontFamily=Sans,fontSize=13.sp)
                }
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Tile(0,if(active==null)"Workout ${day.name}" else "Resume",if(day in DayType.rotation) day.blurb else day.label,
                    if(active!=null) gymTime(active.startedAt,now) else "${moves.sumOf{it.sets}} sets · ~${sessionMinutes(moves,day.warmup(cardio).sumOf { it.seconds })} min",Modifier){
                    if(active!=null) onResume(active.id) else onPick(day,short)
                }
                Tile(2,if(state.bench==null) "Bench goal" else "Bench · kg",state.bench?.let { "${it.formatKg()} / 100" } ?: "100 kg","",Modifier) { sheet="progress" }
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Tile(1,"Warm-up","${day.warmup(cardio).sumOf { it.seconds } / 60} min","",Modifier) {sheet="warm"}
                Tile(3,"Anatomy","Body map","Drag to rotate",Modifier){body=true}
            }
        }
        Spacer(Modifier.height(17.dp))
        Surface({ if(active!=null) onResume(active.id) else onPick(day,short) },
            shape=RoundedCornerShape(22.dp),color=Fire,modifier=Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp,13.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if(active==null) "Start ${if(short) "Quick " else ""}${day.name}  ·  ${state.coach.stage}"
                        else "Resume   ${gymTime(active.startedAt,now)}",fontFamily=Sans,fontWeight=FontWeight.Bold)
                    Text(current?.let { "${it.first}   ${it.second}" } ?: "Review workout",style=MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Outlined.PlayCircle,null,Modifier.size(28.dp))
            }
        }
        if (active != null) TextButton({ cancelling=true },Modifier.fillMaxWidth()) { Text("Cancel workout",color=MaterialTheme.colorScheme.error) }
        else Spacer(Modifier.height(14.dp))
        if (cancelling) com.amine.anvil.ui.session.CancelDialog(state.live.size,{ cancelling=false }) { cancelling=false; onCancel() }
        Surface({sheet="progress"},shape=RoundedCornerShape(20.dp),color=Panel){
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text("20-session challenge",Modifier.weight(1f),fontFamily=Sans,fontWeight=FontWeight.Bold)
                    Text("${state.count} / 20",color=Fire,fontFamily=Sans)
                }
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    repeat(20){i-> Box(Modifier.weight(1f).height(12.dp).clip(CircleShape).background(if(i<state.count)Fire else Color(0xff423f4c))) }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        OutlinedButton({sheet="free"},Modifier.fillMaxWidth(),enabled=active==null) {
            Text("Muscle-up practice & cardio")
        }
        Spacer(Modifier.height(12.dp))
        Text("Recent workouts",fontFamily=Sans,fontWeight=FontWeight.Bold,fontSize=21.sp)
        Spacer(Modifier.height(10.dp))
        state.recent.take(3).forEach { row ->
            Surface(onHistory,shape=RoundedCornerShape(18.dp),color=Panel,modifier=Modifier.fillMaxWidth()) {
                Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(38.dp).background(Coral,CircleShape),contentAlignment=Alignment.Center) {
                        Icon(Icons.Outlined.FitnessCenter,null,tint=Ink,modifier=Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f).padding(horizontal=12.dp)){
                        Text(DayType.from(row.dayType).label,fontFamily=Sans)
                        Text("${row.setCount} set${if(row.setCount==1) "" else "s"} · ${row.volumeKg.roundToInt()} kg",color=Muted,fontSize=13.sp)
                    }
                    Text(formatDate(row.startedAt),color=Muted,fontSize=12.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if(state.recent.isEmpty()) Text("Your finished sessions will appear here.",color=Muted)
        Spacer(Modifier.height(22.dp))
    }
    if(body) BodyMap(day,short) { body=false }
    if(sheet.isNotBlank()) ModalBottomSheet(onDismissRequest={sheet=""},sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=22.dp).padding(bottom=36.dp),
            verticalArrangement=Arrangement.spacedBy(13.dp)) {
            when(sheet) {
                "plan" -> {
                    Text(day.blurb,style=MaterialTheme.typography.headlineMedium)
                    if(active==null) {
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            DayType.rotation.forEach { d ->
                                FilterChip(day==d,{choice=d},{Text(if(d==state.suggestion)"${d.name} · Next" else "Day ${d.name}")})
                            }
                        }
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Text("Quick session · first three lifts",Modifier.weight(1f))
                            Switch(short,{quick=it})
                        }
                    }
                    if(moves.isNotEmpty()) {
                        Text(state.coach.stage,color=Fire,fontWeight=FontWeight.Bold)
                        plan.forEach { rx ->
                            Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                                Thumb(rx.lift.id)
                                Column(Modifier.weight(1f)) {
                                    Text(rx.lift.title,fontWeight=FontWeight.SemiBold)
                                    Text(rx.summary,color=Fire,style=MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    Button({
                        sheet=""
                        if(active!=null) onResume(active.id) else onPick(day,short)
                    },Modifier.fillMaxWidth().height(55.dp)) {Text(if(active!=null)"Resume workout" else "Start workout")}
                    if(active==null) TextButton({sheet="free"}) {Text("Optional day or freestyle")}
                }
                "free" -> {
                    Text("Extra day",style=MaterialTheme.typography.headlineMedium)
                    SkillPractice(state.coach.pullupBest)
                    Text("Easy cardio",style=MaterialTheme.typography.titleLarge)
                    Text("20–25 min. You can still talk in full sentences.",color=Muted)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        listOf("Walk" to "warmup_treadmill","Stairs" to "warmup_stairs","Bike" to "cardio_bike","Row" to "cardio_rower","Cross" to "cardio_elliptical").forEach { (name,id) ->
                            Column(horizontalAlignment=Alignment.CenterHorizontally) { Thumb(id,size=58.dp); Text(name,style=MaterialTheme.typography.bodySmall,color=Muted) }
                        }
                    }
                    Text("Or pick your own exercises",style=MaterialTheme.typography.titleLarge)
                    DayType.freestyle.forEach { d -> FilledTonalButton({sheet="";onPick(d,false)},Modifier.fillMaxWidth()){Text(d.label)} }
                }
                "progress" -> {
                    Text("Road to 100 kg",style=MaterialTheme.typography.headlineMedium)
                    Text("Heaviest bench set    ${state.bench?.let { it.formatKg()+" kg" } ?: "—"}")
                    LinearProgressIndicator({((state.bench ?: 0.0)/100).toFloat().coerceIn(0f,1f)},Modifier.fillMaxWidth())
                    Text("Estimated max    ${state.estimate?.let { it.roundToInt().toString()+" kg" } ?: "—"}")
                    val f = state.forecast
                    if(f is Forecast.Around) Text("100 kg around ${java.time.Instant.ofEpochMilli(f.date).atZone(java.time.ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMMM yyyy",Locale.ENGLISH))}",
                        color=Fire,style=MaterialTheme.typography.titleLarge)
                    Text(when(f) {
                        is Forecast.Around -> "+${"%.1f".format(Locale.US,f.kgPerMonth)} kg a month"
                        is Forecast.NeedsData -> "Forecast after $FORECAST_SESSIONS bench days (${f.sessions} so far)"
                        Forecast.NoTrend -> "No clear trend yet"
                        Forecast.Reached -> "Ready to try 100 kg. Use a spotter."
                    },color=Muted)
                    Text("Best bodyweight pull-ups    ${state.pullups ?: "—"}")
                    Text("${state.count} of 20 sessions",style=MaterialTheme.typography.titleLarge)
                    Button({sheet="";onOpenRecord()},Modifier.fillMaxWidth()){Text("See all records")}
                }
                "warm" -> {
                    Text("Warm up with me",style=MaterialTheme.typography.headlineMedium)
                    Warmup(day, plan.firstOrNull()?.lift, plan.firstOrNull()?.targets?.firstOrNull()?.kg) { sheet="" }
                }
            }
        }
    }
}

@Composable
private fun SkillPractice(best: Int) {
    val strong = best >= 5
    Text("Muscle-up practice", style=MaterialTheme.typography.titleLarge)
    Text("Best strict set · $best reps",color=Fire)
    Text("When fresh, on a low bar, feet supported.",color=Muted)
    val drills = listOf(
        Triple("skill_hang","Active hang","2 × 10 seconds"),
        Triple("skill_scap","Scapular pull","2 × 5, elbows straight"),
        Triple("Pullups","Chest-high pull",if (strong) "3 × 2 fast strict pulls" else "2 × 3 foot-assisted"),
        Triple("Dips_-_Triceps_Version","Straight-bar dip","2 × 4 with foot support"),
        Triple("skill_transition","Low-bar transition",if (strong) "2 × 3 slow, feet on the floor" else "2 × 3 supported, once pulls and dips feel solid")
    )
    drills.forEach { (id,title,details) ->
        var done by rememberSaveable { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth().clickable { done=!done },verticalAlignment=Alignment.CenterVertically){
            Thumb(id)
            Column(Modifier.weight(1f).padding(start=12.dp)) { Text(title,fontWeight=FontWeight.Bold); Text(details,color=Muted,style=MaterialTheme.typography.bodySmall) }
            Checkbox(done,{done=it})
        }
    }
    Text("Rest 60–90 s between sets.",color=Muted,style=MaterialTheme.typography.bodySmall)
}
