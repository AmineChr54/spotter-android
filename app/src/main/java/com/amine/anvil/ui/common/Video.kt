package com.amine.anvil.ui.common

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.amine.anvil.ui.theme.*

/** Plays a Short inside the app. Exercises without a picked Short open a YouTube search instead. */
@Composable
fun ShortButton(id: String, name: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val shorts = remember { context.assets.open("shorts.txt").bufferedReader().useLines { rows ->
        rows.associate { it.substringBefore(" ") to it.substringAfter(" ") }
    } }
    val video = shorts[id]
    var playing by remember { mutableStateOf(false) }
    fun open(url: String) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
    Surface({
        if (video != null) playing = true
        else open("https://www.youtube.com/results?search_query=" + Uri.encode("$name form #shorts"))
    }, modifier, shape = MaterialTheme.shapes.small, color = Panel) {
        Text("▶  Video", Modifier.padding(horizontal = 12.dp, vertical = 9.dp), style = MaterialTheme.typography.labelLarge)
    }
    if (playing && video != null) Dialog({ playing = false }) {
        Surface(shape = MaterialTheme.shapes.large, color = Panel) {
            Column(Modifier.padding(12.dp)) {
                Player(video, Modifier.fillMaxWidth().weight(1f, fill = false).aspectRatio(9f / 16f, matchHeightConstraintsFirst = true))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton({ open("https://www.youtube.com/shorts/$video") }) { Text("Open in YouTube") }
                    TextButton({ playing = false }) { Text("Close") }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun Player(video: String, modifier: Modifier) {
    AndroidView({ context ->
        WebView(context).apply {
            // Wrapping its content would give the page a height of zero and a black player.
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            settings.javaScriptEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webChromeClient = WebChromeClient()
            // Only the player may load here. Taps on links in it do nothing.
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = request.isForMainFrame
                // Without this a crash of the player would close the whole app.
                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail) = true
            }
            // YouTube refuses players that do not say which app they are in.
            loadDataWithBaseURL("https://${context.packageName}", """
                <html><head><meta name="viewport" content="width=device-width"><style>body{margin:0;background:#000}
                iframe{border:0;width:100vw;height:100vh;display:block}</style></head><body>
                <iframe src="https://www.youtube-nocookie.com/embed/$video?autoplay=1&mute=1&playsinline=1&loop=1&playlist=$video&rel=0"
                referrerpolicy="strict-origin-when-cross-origin" allow="autoplay; encrypted-media"></iframe></body></html>
            """.trimIndent(), "text/html", "utf-8", null)
        }
    }, modifier, onRelease = { it.destroy() })
}
