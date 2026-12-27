package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.example.data.ReminderSound

class SoundPreviewPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var currentSoundId: String? = null

    fun playPreview(sound: ReminderSound, onComplete: () -> Unit = {}) {
        stop()
        try {
            val uri = Uri.parse("android.resource://${context.packageName}/${sound.rawResId}")
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = false
                setOnCompletionListener {
                    if (currentSoundId == sound.id) {
                        currentSoundId = null
                    }
                    it.release()
                    if (mediaPlayer === it) {
                        mediaPlayer = null
                    }
                    onComplete()
                }
                setOnErrorListener { mp, _, _ ->
                    mp.release()
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                    }
                    currentSoundId = null
                    onComplete()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            currentSoundId = sound.id
        } catch (e: Exception) {
            Log.e(TAG, "Unable to preview sound ${sound.id}", e)
            currentSoundId = null
            onComplete()
        }
    }

    fun stop() {
        val player = mediaPlayer
        mediaPlayer = null
        currentSoundId = null
        try {
            if (player != null) {
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (_: Exception) {
            // Safe ignore if player already released
        }
    }

    companion object {
        private const val TAG = "SoundPreviewPlayer"
    }
}
