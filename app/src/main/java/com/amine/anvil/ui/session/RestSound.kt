package com.amine.anvil.ui.session

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.amine.anvil.domain.CHIME_RATE
import com.amine.anvil.domain.Chime
import kotlinx.coroutines.delay

internal object RestSound {

    fun headphones(context: Context): AudioDeviceInfo? = context.getSystemService(AudioManager::class.java)
        .getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type in HEADPHONES }

    /** Without [device] it plays wherever the phone wants. Only right when you tapped to hear it. */
    suspend fun play(chime: Chime, device: AudioDeviceInfo?) {
        val samples = chime.samples()
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(CHIME_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        try {
            track.write(samples, 0, samples.size)
            if (device != null && !track.setPreferredDevice(device)) return
            track.play()
            delay(samples.size * 1000L / CHIME_RATE + 300)
        } finally {
            track.release()
        }
    }

    private val HEADPHONES = setOf(
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_USB_HEADSET,
    )
}
