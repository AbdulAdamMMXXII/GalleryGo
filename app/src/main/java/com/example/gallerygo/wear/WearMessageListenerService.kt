package com.example.gallerygo.wear

import android.content.ComponentName
import android.util.Log
import com.example.gallerygo.audio.PlaybackService
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import android.os.Handler
import android.os.Looper

class WearMessageListenerService : WearableListenerService() {

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path == "/playback_command") {
            val command = String(messageEvent.data)
            Log.d("WearListener", "Command received: $command")
            
            Handler(Looper.getMainLooper()).post {
                handleCommand(command)
            }
        }
    }

    private fun handleCommand(command: String) {
        val context = applicationContext
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        
        controllerFuture.addListener({
            try {
                val controller = controllerFuture.get()
                when (command) {
                    "toggle_play" -> {
                        if (controller.isPlaying) controller.pause() else controller.play()
                    }
                    "next" -> controller.seekToNext()
                    "previous" -> controller.seekToPrevious()
                }
                
                // Immediately notify watch of the change
                Handler(Looper.getMainLooper()).postDelayed({
                    val serviceIntent = android.content.Intent("com.example.gallerygo.SYNC_WEAR")
                    serviceIntent.setPackage(packageName)
                    // We can't easily call service method, but PlaybackService is listening to player changes
                }, 100)

                MediaController.releaseFuture(controllerFuture)
            } catch (e: Exception) {
                Log.e("WearListener", "Error executing command", e)
            }
        }, MoreExecutors.directExecutor())
    }
}
