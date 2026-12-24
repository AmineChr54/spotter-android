package com.amine.anvil.ui.common

import android.content.Context
import com.amine.anvil.domain.DayType
import android.opengl.GLES30.*
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.amine.anvil.ui.theme.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

private val regions = listOf("chest", "shoulders", "biceps", "triceps", "lats", "middle back",
    "quadriceps", "hamstrings", "glutes", "calves", "abdominals", "lower back", "forearms", "adductors", "neck")

@Composable
fun MuscleButton(muscle: String) {
    var open by remember { mutableStateOf(false) }
    val group = when (muscle) { "abductors" -> 9; "traps" -> 6; else -> regions.indexOf(muscle) + 1 }
    TextButton(onClick = { open = true }) { Text("View in 3D  /  ${muscle.uppercase()}") }
    if (open) Dialog(onDismissRequest = { open = false }) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(muscle.uppercase(), style = MaterialTheme.typography.headlineSmall, color = Fire)
                Text("Drag to rotate  ·  Target region", color = Muted)
                AndroidView(factory = { AnatomyView(it, group) }, modifier = Modifier.fillMaxWidth().weight(1f, fill = true))
                Text("Regional anatomy only. Highlighting does not measure activation.", style = MaterialTheme.typography.bodySmall, color = Muted)
                Button({ open = false }, Modifier.fillMaxWidth()) { Text("Done") }
            }
        }
    }
}

class AnatomyView(context: Context, group: Int) : GLSurfaceView(context) {
    private val mesh = Body(context.applicationContext, group)
    private var start = 0f
    init {
        setEGLContextClientVersion(3)
        setRenderer(mesh)
        renderMode = RENDERMODE_WHEN_DIRTY
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_MOVE) {
            mesh.angle += (event.x - start) * 5f / width.coerceAtLeast(1)
            requestRender()
        }
        start = event.x
        return true
    }
}

// anatomy.bin uses a little-endian vertex count followed by 12-byte vertices
// (xyz and region as shorts, then signed normal and padding) and uint indices.
private class Body(val context: Context, val region: Int) : GLSurfaceView.Renderer {
    @Volatile var angle = if (region in listOf(4,5,6,8,9,10,12,32,35)) 3.35f else -.28f
    var program = 0
    var count = 0
    var ratio = 1f
    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        val bytes = context.assets.open("anatomy.bin").use { it.readBytes() }
        val data = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.LITTLE_ENDIAN)
        data.put(bytes).rewind()
        val length = data.int * 12
        val buffers = IntArray(2)
        glGenBuffers(2, buffers, 0)
        glBindBuffer(GL_ARRAY_BUFFER, buffers[0])
        glBufferData(GL_ARRAY_BUFFER, length, data, GL_STATIC_DRAW)
        glEnableVertexAttribArray(0)
        glVertexAttribPointer(0,4,GL_SHORT,false,12,0)
        glEnableVertexAttribArray(1)
        glVertexAttribPointer(1,3,GL_BYTE,true,12,8)
        data.position(4 + length)
        count = data.remaining() / 4
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, buffers[1])
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, count*4, data, GL_STATIC_DRAW)
        program = glCreateProgram()
        fun shader(type: Int, code: String) {
            val id = glCreateShader(type)
            glShaderSource(id, code)
            glCompileShader(id)
            glAttachShader(program,id)
            glDeleteShader(id)
        }
        shader(GL_VERTEX_SHADER, """#version 300 es
            layout(location=0) in vec4 pos;
            layout(location=1) in vec3 normal;
            uniform float a, aspect, region;
            out vec3 N, base;
            void main(){
                float c=cos(a), s=sin(a);
                mat3 turn=mat3(c,0.,-s, 0.,1.,0., s,0.,c);
                vec3 p=turn*(pos.xyz-vec3(0.,8600.,0.));
                gl_Position=vec4(p.x*aspect,p.y,-p.z, max(8950.,3400.*aspect));
                N=turn*normal;
                base=abs(pos.w-region)<0.1?vec3(.69,.49,1.):vec3(.55,.59,.65);
                if(region>=31.) {
                    bool hit=(region==32.||region==35.)?(pos.w==2.||pos.w==6.||pos.w==8.||pos.w==9.):
                        (pos.w==1.||pos.w==5.||pos.w==7.);
                    if(region==31.||region==33.) hit=hit||pos.w==2.||pos.w==3.||pos.w==4.;
                    if(region==32.) hit=hit||pos.w==3.||pos.w==5.;
                    base=hit?vec3(.69,.49,1.):vec3(.48,.53,.60);
                }
            }""")
        shader(GL_FRAGMENT_SHADER, """#version 300 es
            precision highp float;
            in vec3 N, base;
            out vec4 color;
            void main(){
                vec3 n=normalize(N);
                float key=max(0.,dot(n,normalize(vec3(-.6,.7,.8))));
                float edge=pow(1.-abs(n.z),3.);
                color=vec4(base*(.36+.84*key)+vec3(.19,.21,.23)*edge,1.);
            }""")
        glLinkProgram(program)
        glUseProgram(program)
        glEnable(GL_DEPTH_TEST)
        glClearColor(.07f,.067f,.09f,1f)
    }
    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        glViewport(0,0,w,h)
        ratio = h.toFloat()/w.coerceAtLeast(1)
    }
    override fun onDrawFrame(gl: GL10?) {
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        glUniform1f(glGetUniformLocation(program,"a"),angle)
        glUniform1f(glGetUniformLocation(program,"aspect"),ratio)
        glUniform1f(glGetUniformLocation(program,"region"),region.toFloat())
        glDrawElements(GL_TRIANGLES,count,GL_UNSIGNED_INT,0)
    }
}

@Composable
fun BodyMap(day: DayType, short: Boolean, close: () -> Unit) {
    var selected by remember { mutableStateOf(day.takeIf { it in DayType.rotation } ?: DayType.A) }
    Dialog(onDismissRequest = close) {
        Surface(shape=MaterialTheme.shapes.large) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("Body map",style=MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    DayType.rotation.forEach { d -> FilterChip(selected==d,{selected=d},{Text("Day ${d.name}")}) }
                }
                val quick = selected == day && short
                val code = DayType.rotation.indexOf(selected)+if(quick)34 else 31
                key(code) { AndroidView(factory = { AnatomyView(it,code) },modifier=Modifier.fillMaxWidth().weight(1f)) }
                Text("${selected.blurb}   ·   Drag to rotate", color=Fire)
                Text("Selected targets for the ${if(quick) "quick" else "full"} session. Highlighting does not measure activation.",style=MaterialTheme.typography.bodySmall,color=Muted)
                Button(close,Modifier.fillMaxWidth()){Text("Done")}
            }
        }
    }
}
