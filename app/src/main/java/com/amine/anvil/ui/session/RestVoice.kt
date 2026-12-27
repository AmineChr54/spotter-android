package com.amine.anvil.ui.session

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

/**
 * Says the next set. The phone's own speech engine writes a file first, because
 * only a file can be pinned to the headphones and kept off the speaker.
 */
internal object RestVoice {

    /** Null if the phone has no English voice. */
    suspend fun record(context: Context, text: String): File? {
        val ready = CompletableDeferred<Boolean>()
        val tts = TextToSpeech(context) { ready.complete(it == TextToSpeech.SUCCESS) }
        try {
            if (!ready.await() || tts.setLanguage(Locale.US) < TextToSpeech.LANG_AVAILABLE) return null
            tts.setSpeechRate(1.2f)
            val done = CompletableDeferred<Boolean>()
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) { done.complete(true) }
                @Deprecated("Replaced by the version with a code")
                override fun onError(id: String?) { done.complete(false) }
                override fun onError(id: String?, code: Int) { done.complete(false) }
            })
            val file = File(context.cacheDir, "rest.wav")
            if (tts.synthesizeToFile(text, null, file, "rest") != TextToSpeech.SUCCESS) return null
            return file.takeIf { done.await() }
        } finally {
            tts.shutdown()
        }
    }

    suspend fun play(context: Context, file: File, device: AudioDeviceInfo?) {
        val sound = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        val audio = context.getSystemService(AudioManager::class.java)
        // Turns music down while speaking. Android ignores this while another app is open.
        val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(sound).build()
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(sound)
            player.setDataSource(file.path)
            if (device != null && !player.setPreferredDevice(device)) return
            player.prepare()
            audio.requestAudioFocus(focus)
            player.start()
            delay(player.duration + 300L)
        } finally {
            player.release()
            audio.abandonAudioFocusRequest(focus)
        }
    }
}
