package com.amine.anvil.ui.common

import android.content.Context
import android.opengl.GLES30.*
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.amine.anvil.domain.DayType
import com.amine.anvil.ui.theme.*
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Region ids baked into anatomy.bin. */
private val muscles = mapOf(
    "chest" to setOf(1), "shoulders" to setOf(2), "biceps" to setOf(3), "triceps" to setOf(4),
    "lats" to setOf(5), "middle back" to setOf(6, 16), "traps" to setOf(16), "quadriceps" to setOf(7),
    "hamstrings" to setOf(8), "glutes" to setOf(9), "abductors" to setOf(9), "calves" to setOf(10),
    "abdominals" to setOf(11), "lower back" to setOf(12), "forearms" to setOf(13), "adductors" to setOf(14),
    "neck" to setOf(15),
)
private val backside = setOf(4, 5, 6, 8, 9, 10, 12, 16)
private const val FRONT = -.35f
private const val BACK = 3.45f

private fun targets(day: DayType, quick: Boolean): Set<Int> = when {
    day == DayType.B && quick -> setOf(2, 6, 16, 8, 9)
    day == DayType.B -> setOf(2, 6, 16, 8, 9, 3, 5)
    quick -> setOf(1, 5, 7)
    else -> setOf(1, 5, 7, 2, 3, 4)
}

/** One slider of the figure: the channels of anatomy.bin it moves and the regions it lights up. */
private class Part(val name: String, val regions: Set<Int>, val back: Boolean = false)

private val parts = listOf(
    Part("Traps", setOf(16), true), Part("Shoulders", setOf(2)), Part("Chest", setOf(1)), Part("Arms", setOf(3, 4)),
    Part("Forearms", setOf(13)), Part("Back", setOf(5, 6, 16), true), Part("Waist", setOf(11)),
    Part("Glutes", setOf(9), true), Part("Thighs", setOf(7, 8, 14)), Part("Calves", setOf(10), true),
    Part("Leanness", emptySet()),
)

/** Slider values from -10 to 10. Kept in the no-backup folder, so they never leave the device. */
private object Shape {
    private fun file(context: Context) = File(context.noBackupFilesDir, "body-shape.txt")

    fun load(context: Context): FloatArray {
        val saved = runCatching { file(context).readText().split(',').map { it.trim().toInt() } }.getOrDefault(emptyList())
        return FloatArray(parts.size) { (saved.getOrNull(it) ?: 0).coerceIn(-10, 10).toFloat() }
    }

    fun save(context: Context, values: FloatArray) {
        runCatching { file(context).writeText(values.joinToString(",") { it.roundToInt().toString() }) }
    }
}

@Composable
fun MuscleButton(muscle: String) {
    var open by remember { mutableStateOf(false) }
    val lit = muscles[muscle].orEmpty()
    val shape = remember(open) { mutableStateOf<FloatArray?>(null) }
    val context = LocalContext.current
    TextButton(onClick = { open = true }) { Text("View in 3D  /  ${muscle.uppercase()}") }
    if (open) Dialog(onDismissRequest = { open = false }) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(muscle.uppercase(), style = MaterialTheme.typography.headlineSmall, color = Fire)
                Text("Drag to rotate  ·  Target region", color = Muted)
                Figure(lit, lit.isNotEmpty() && backside.containsAll(lit), shape.value ?: Shape.load(context).also { shape.value = it },
                    Modifier.fillMaxWidth().weight(1f, fill = true))
                Text("Regional anatomy only. Highlighting does not measure activation.", style = MaterialTheme.typography.bodySmall, color = Muted)
                Button({ open = false }, Modifier.fillMaxWidth()) { Text("Done") }
            }
        }
    }
}

@Composable
private fun Figure(lit: Set<Int>, back: Boolean, shape: FloatArray, modifier: Modifier) {
    AndroidView(factory = { AnatomyView(it) }, update = { it.show(lit, back, shape) }, modifier = modifier)
}

class AnatomyView(context: Context) : GLSurfaceView(context) {
    private val body = Body(context.applicationContext)
    private var start = 0f
    private var facing: Boolean? = null

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(Smooth)
        setRenderer(body)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    /** Turns to the side that shows the target, but leaves the angle alone while that side stays the same. */
    fun show(lit: Set<Int>, back: Boolean, shape: FloatArray) {
        if (facing != back) body.angle = if (back) BACK else FRONT
        facing = back
        body.lit = lit
        body.shape = shape.copyOf()
        requestRender()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) parent?.requestDisallowInterceptTouchEvent(true)
        if (event.actionMasked == MotionEvent.ACTION_MOVE) {
            body.angle += (event.x - start) * 5f / width.coerceAtLeast(1)
            requestRender()
        }
        start = event.x
        return true
    }
}

/** Four samples per pixel where the GPU has them, else plain. */
private object Smooth : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        for (samples in intArrayOf(4, 2, 0)) {
            val want = intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, 16,
                EGL10.EGL_RENDERABLE_TYPE, 0x40, EGL10.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0,
                EGL10.EGL_SAMPLES, samples, EGL10.EGL_NONE,
            )
            val found = arrayOfNulls<EGLConfig>(1)
            val count = IntArray(1)
            if (egl.eglChooseConfig(display, want, found, 1, count) && count[0] > 0) return found[0]!!
        }
        error("No OpenGL ES 3 config")
    }
}

/**
 * anatomy.bin, little endian: "BODY", version, vertex, triangle and channel counts, one amplitude in metres per
 * channel, then planar vertex data (position, direction, colour, shadow, shorts, hair, gloss, region, channels)
 * and the triangle indices as differences.
 */
private class Mesh(bytes: ByteArray) {
    val vertices: Int
    val base: FloatArray
    val direction: ByteArray
    val paint: ByteBuffer
    val region: ByteArray
    val channels: Array<ByteArray>
    val amplitude: FloatArray
    val indices: IntArray

    init {
        val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(data.int == 0x59444F42 && data.int == 1) { "Unknown anatomy.bin" }
        val n = data.int
        val triangles = data.int
        val count = data.int
        vertices = n
        amplitude = FloatArray(count) { data.float }
        base = FloatArray(n * 3)
        for (axis in 0..2) for (v in 0 until n) base[v * 3 + axis] = data.short / 38000f
        fun plane() = ByteArray(n).also { data.get(it) }
        val towards = Array(3) { plane() }
        direction = ByteArray(n * 3) { towards[it % 3][it / 3] }
        val planes = Array(7) { plane() }
        paint = ByteBuffer.allocateDirect(n * 8).order(ByteOrder.nativeOrder())
        for (v in 0 until n) {
            for (k in 0..6) paint.put(planes[k][v])
            paint.put(0)
        }
        paint.rewind()
        region = plane()
        channels = Array(count) { plane() }
        var last = 0
        indices = IntArray(triangles * 3) { last += data.int; last }
    }

    /** Moves every vertex along its direction by the weighted channels and rebuilds the normals. */
    fun build(shape: FloatArray, points: FloatArray, normals: FloatArray) {
        base.copyInto(points)
        for (c in channels.indices) {
            val value = weight(c, shape)
            if (value == 0f) continue
            val scale = value * amplitude[c] / 127f / 127f
            val weights = channels[c]
            for (v in 0 until vertices) {
                val w = weights[v].toInt()
                if (w == 0) continue
                val i = v * 3
                points[i] += direction[i] * w * scale
                points[i + 1] += direction[i + 1] * w * scale
                points[i + 2] += direction[i + 2] * w * scale
            }
        }
        normals.fill(0f)
        var t = 0
        while (t < indices.size) {
            val a = indices[t] * 3; val b = indices[t + 1] * 3; val c = indices[t + 2] * 3
            val ux = points[b] - points[a]; val uy = points[b + 1] - points[a + 1]; val uz = points[b + 2] - points[a + 2]
            val vx = points[c] - points[a]; val vy = points[c + 1] - points[a + 1]; val vz = points[c + 2] - points[a + 2]
            val x = uy * vz - uz * vy; val y = uz * vx - ux * vz; val z = ux * vy - uy * vx
            normals[a] += x; normals[a + 1] += y; normals[a + 2] += z
            normals[b] += x; normals[b + 1] += y; normals[b + 2] += z
            normals[c] += x; normals[c + 1] += y; normals[c + 2] += z
            t += 3
        }
        for (i in normals.indices step 3) {
            val length = sqrt(normals[i] * normals[i] + normals[i + 1] * normals[i + 1] + normals[i + 2] * normals[i + 2])
            if (length > 0f) { normals[i] /= length; normals[i + 1] /= length; normals[i + 2] /= length }
        }
    }

    /** The first ten channels have their own slider. Leanness trades the last two, body fat and muscle definition. */
    private fun weight(channel: Int, shape: FloatArray): Float {
        val lean = shape[10] / 10f
        return when (channel) {
            10 -> if (lean > 0) -.35f * lean else -lean
            11 -> if (lean > 0) .9f * lean else .85f * lean
            else -> shape[channel] / 10f
        }
    }

    /** 0 to 1 per vertex, blurred over a few edges so the outline of the highlight is smooth. */
    fun highlight(lit: Set<Int>): FloatArray {
        var now = FloatArray(vertices) { if (region[it].toInt() in lit) 1f else 0f }
        if (lit.isEmpty()) return now
        repeat(3) {
            val sum = FloatArray(vertices)
            val seen = FloatArray(vertices)
            for (t in indices.indices step 3) {
                val a = indices[t]; val b = indices[t + 1]; val c = indices[t + 2]
                val all = now[a] + now[b] + now[c]
                sum[a] += all; sum[b] += all; sum[c] += all
                seen[a] += 3f; seen[b] += 3f; seen[c] += 3f
            }
            now = FloatArray(vertices) { if (seen[it] > 0f) sum[it] / seen[it] else 0f }
        }
        return now
    }

    companion object {
        @Volatile private var cached: Mesh? = null
        fun get(context: Context): Mesh = cached ?: synchronized(this) {
            cached ?: Mesh(context.assets.open("anatomy.bin").use { it.readBytes() }).also { cached = it }
        }
    }
}

private class Body(val context: Context) : GLSurfaceView.Renderer {
    @Volatile var angle = FRONT
    @Volatile var lit: Set<Int> = emptySet()
    @Volatile var shape = FloatArray(parts.size)
    private var ratio = 1f
    private var program = 0
    private var stream = 0
    private var shownShape: FloatArray? = null
    private var shownLit: Set<Int>? = null
    private lateinit var mesh: Mesh
    private lateinit var points: FloatArray
    private lateinit var normals: FloatArray
    private lateinit var glow: FloatArray
    private lateinit var vertexData: ByteBuffer

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        mesh = Mesh.get(context)
        val n = mesh.vertices
        points = FloatArray(n * 3)
        normals = FloatArray(n * 3)
        vertexData = ByteBuffer.allocateDirect(n * 20).order(ByteOrder.nativeOrder())
        shownShape = null
        shownLit = null
        val buffers = IntArray(3)
        glGenBuffers(3, buffers, 0)
        stream = buffers[0]
        glBindBuffer(GL_ARRAY_BUFFER, stream)
        glBufferData(GL_ARRAY_BUFFER, n * 20, null, GL_DYNAMIC_DRAW)
        glEnableVertexAttribArray(0)
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 20, 0)
        glEnableVertexAttribArray(1)
        glVertexAttribPointer(1, 4, GL_SHORT, true, 20, 12)
        glBindBuffer(GL_ARRAY_BUFFER, buffers[1])
        glBufferData(GL_ARRAY_BUFFER, n * 8, mesh.paint, GL_STATIC_DRAW)
        glEnableVertexAttribArray(2)
        glVertexAttribPointer(2, 3, GL_UNSIGNED_BYTE, true, 8, 0)
        glEnableVertexAttribArray(3)
        glVertexAttribPointer(3, 4, GL_UNSIGNED_BYTE, true, 8, 3)
        val order = ByteBuffer.allocateDirect(mesh.indices.size * 4).order(ByteOrder.nativeOrder())
        order.asIntBuffer().put(mesh.indices)
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, buffers[2])
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, mesh.indices.size * 4, order, GL_STATIC_DRAW)
        program = glCreateProgram()
        fun shader(type: Int, code: String) {
            val id = glCreateShader(type)
            glShaderSource(id, code)
            glCompileShader(id)
            glAttachShader(program, id)
            glDeleteShader(id)
        }
        shader(GL_VERTEX_SHADER, """#version 300 es
            layout(location=0) in vec3 pos;
            layout(location=1) in vec4 normal;
            layout(location=2) in vec3 paint;
            layout(location=3) in vec4 matter;
            uniform float a, aspect;
            out vec3 N, base;
            out vec4 m;
            out float hit, high;
            void main(){
                float c=cos(a), s=sin(a);
                mat3 turn=mat3(c,0.,-s, 0.,1.,0., s,0.,c);
                vec3 p=turn*pos;
                gl_Position=vec4(p.x*aspect,p.y,-p.z, max(.915,.475*aspect)*(1.-p.z/4.));
                N=turn*normal.xyz;
                hit=normal.w; high=pos.y; base=paint; m=matter;
            }""")
        shader(GL_FRAGMENT_SHADER, """#version 300 es
            precision highp float;
            in vec3 N, base;
            in vec4 m;
            in float hit, high;
            out vec4 color;
            float ggx(vec3 n, vec3 l, float rough){
                vec3 h=normalize(l+vec3(0.,0.,1.));
                float k=rough*rough, d=max(dot(n,h),0.); d=d*d*(k*k-1.)+1.;
                return k*k/(d*d)*max(dot(n,l),0.);
            }
            float edge(float v){ float w=max(fwidth(v),.02); return smoothstep(.5-w,.5+w,v); }
            void main(){
                vec3 n=normalize(N);
                float shade=m.x*m.x, cloth=edge(m.y), hair=smoothstep(.15,.85,m.z)*.93, eye=m.w, on=edge(hit);
                vec3 skin=pow(base,vec3(2.2));
                vec3 fabric=mix(vec3(.052,.054,.070),vec3(.020,.021,.028),smoothstep(.80,.99,m.y));
                vec3 c=mix(mix(skin,vec3(.030,.021,.016),hair),fabric,cloth);
                c=mix(c,mix(vec3(.33,.17,.83),vec3(.20,.10,.56),cloth*.6),on*.86);
                float soft=(1.-cloth)*(1.-hair)*(1.-eye);
                // Red light travels further through skin, so its shadow edge is wider.
                vec3 wrap=mix(vec3(.08),mix(vec3(.24,.11,.07),vec3(.16,.12,.22),on),soft);
                vec3 key=normalize(vec3(-.52,.80,.42)), fill=normalize(vec3(.85,.10,.55));
                vec3 rimL=normalize(vec3(-.85,.25,-.45)), rimR=normalize(vec3(.80,.45,-.42));
                vec3 lit=max((dot(n,key)+wrap)/(1.+wrap),0.)*vec3(1.72,1.60,1.45)*mix(.35,1.,shade);
                lit+=max((dot(n,fill)+wrap)/(1.+wrap),0.)*vec3(.27,.27,.30)*shade;
                lit+=mix(vec3(.12,.095,.085),vec3(.25,.25,.28),n.y*.5+.5)*shade;
                float side=1.-max(n.z,0.), graze=pow(side,4.);
                vec3 rim=(max(dot(n,rimL),0.)*vec3(.50,.50,.62)+max(dot(n,rimR),0.)*vec3(.72,.66,.64))*shade*smoothstep(.15,.9,side);
                float rough=mix(mix(.52,.62,cloth),.75,hair);
                rough=mix(rough,.12,eye);
                float gloss=(ggx(n,key,rough)*.8+ggx(n,fill,rough)*.35)*(.04+.35*graze)*shade;
                vec3 x=c*(lit+rim*1.1)+vec3(gloss)*mix(1.,.45,max(cloth,hair))+rim*graze*.10;
                x*=.92;
                x=x*(2.51*x+.03)/(x*(2.43*x+.59)+.14);
                color=vec4(pow(clamp(x,0.,1.),vec3(1./2.2)),1.);
            }""")
        glLinkProgram(program)
        glUseProgram(program)
        glEnable(GL_DEPTH_TEST)
        glClearColor(.07f, .067f, .09f, 1f)
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        glViewport(0, 0, w, h)
        ratio = h.toFloat() / w.coerceAtLeast(1)
    }

    private fun refresh() {
        val newShape = shape
        val newLit = lit
        val sameShape = newShape.contentEquals(shownShape)
        if (sameShape && newLit == shownLit) return
        if (!sameShape) mesh.build(newShape, points, normals)
        if (newLit != shownLit) glow = mesh.highlight(newLit)
        shownShape = newShape
        shownLit = newLit
        vertexData.clear()
        for (v in 0 until mesh.vertices) {
            val i = v * 3
            vertexData.putFloat(points[i]).putFloat(points[i + 1]).putFloat(points[i + 2])
            for (k in 0..2) vertexData.putShort((normals[i + k] * 32767f).toInt().toShort())
            vertexData.putShort((glow[v] * 32767f).toInt().toShort())
        }
        vertexData.rewind()
        glBindBuffer(GL_ARRAY_BUFFER, stream)
        glBufferData(GL_ARRAY_BUFFER, vertexData.capacity(), vertexData, GL_DYNAMIC_DRAW)
    }

    override fun onDrawFrame(gl: GL10?) {
        refresh()
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        glUniform1f(glGetUniformLocation(program, "a"), angle)
        glUniform1f(glGetUniformLocation(program, "aspect"), ratio)
        glDrawElements(GL_TRIANGLES, mesh.indices.size, GL_UNSIGNED_INT, 0)
    }
}

@Composable
fun BodyMap(day: DayType, short: Boolean, close: () -> Unit) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(day.takeIf { it in DayType.rotation } ?: DayType.A) }
    var shaping by remember { mutableStateOf(false) }
    var part by remember { mutableIntStateOf(0) }
    var shape by remember { mutableStateOf(Shape.load(context)) }
    Dialog(onDismissRequest = close) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (shaping) "Shape" else "Body map", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                    TextButton({ shaping = !shaping }) { Text(if (shaping) "Map" else "Shape") }
                }
                if (shaping) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    parts.forEachIndexed { i, p -> FilterChip(part == i, { part = i }, { Text(p.name) }) }
                } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayType.rotation.forEach { d -> FilterChip(selected == d, { selected = d }, { Text("Day ${d.name}") }) }
                }
                val quick = selected == day && short
                val lit = if (shaping) parts[part].regions else targets(selected, quick)
                Figure(lit, if (shaping) parts[part].back else selected == DayType.B, shape, Modifier.fillMaxWidth().weight(1f))
                if (shaping) {
                    val value = shape[part].roundToInt()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${parts[part].name}   ${if (value > 0) "+" else ""}$value", Modifier.weight(1f), color = Fire)
                        TextButton({ shape = FloatArray(parts.size); Shape.save(context, shape) }) { Text("Reset all") }
                    }
                    Slider(
                        value = shape[part],
                        onValueChange = { v -> shape = shape.copyOf().also { it[part] = v } },
                        onValueChangeFinished = {
                            shape = FloatArray(parts.size) { shape[it].roundToInt().toFloat() }
                            Shape.save(context, shape)
                        },
                        valueRange = -10f..10f,
                    )
                    Text("Drag the figure to rotate. The shape is saved on this phone only.", style = MaterialTheme.typography.bodySmall, color = Muted)
                } else {
                    Text("${selected.blurb}   ·   Drag to rotate", color = Fire)
                    Text("Selected targets for the ${if (quick) "quick" else "full"} session. Highlighting does not measure activation.", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
                Button(close, Modifier.fillMaxWidth()) { Text("Done") }
            }
        }
    }
}

/** The figure with every one of [names] lit, starting from the front. */
@Composable
fun WeekFigure(names: Set<String>, modifier: Modifier) {
    val context = LocalContext.current
    val shape = remember { Shape.load(context) }
    Figure(names.flatMap { muscles[it].orEmpty() }.toSet(), false, shape, modifier)
}
