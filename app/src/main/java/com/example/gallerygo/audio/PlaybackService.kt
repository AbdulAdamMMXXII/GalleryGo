package com.example.gallerygo.audio

import android.content.Intent
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.gallerygo.wear.WearDataManager
import android.os.Handler
import android.os.Looper

/**
 * Service responsible for background audio playback using Media3.
 * Audio continues smoothly even when the user navigates between fragments.
 */
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private lateinit var wearDataManager: WearDataManager
    private val handler = Handler(Looper.getMainLooper())
    
    private val updateWearRunnable = object : Runnable {
        override fun run() {
            syncStateToWear()
            handler.postDelayed(this, 2000) // Update every 2 seconds while service is running
        }
    }

    override fun onCreate() {
        super.onCreate()
        wearDataManager = WearDataManager(this)
        
        val player = ExoPlayer.Builder(this).build()
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncStateToWear()
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncStateToWear()
            }
        })
        
        mediaSession = MediaSession.Builder(this, player).build()
        handler.post(updateWearRunnable)
    }

    private fun syncStateToWear() {
        val player = mediaSession?.player ?: return
        val currentMediaItem = player.currentMediaItem
        val title = currentMediaItem?.mediaMetadata?.title?.toString() ?: "Audio Guide"
        
        val currentPos = player.currentPosition
        val duration = player.duration
        
        val progress = if (duration > 0) currentPos.toFloat() / duration.toFloat() else 0f
        
        wearDataManager.syncAudioState(
            title, 
            formatTime(currentPos), 
            formatTime(duration), 
            player.isPlaying,
            progress
        )
    }

    private fun formatTime(millis: Long): String {
        if (millis < 0) return "0:00"
        val seconds = (millis / 1000) % 60
        val minutes = (millis / (1000 * 60)) % 60
        return java.util.Locale.getDefault().let {
            String.format(it, "%d:%02d", minutes, seconds)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
