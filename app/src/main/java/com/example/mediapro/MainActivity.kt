package com.example.mediapro

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class MainActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null
    private var equalizer: Equalizer? = null
    private var statusText: TextView? = null
    private var speedIndex = 0
    private val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(24, 24, 24, 24)
        }

        val title = TextView(this).apply {
            text = "MediaPro Player"
            setTextColor(Color.WHITE)
            textSize = 22f
            gravity = Gravity.CENTER
        }

        statusText = TextView(this).apply {
            text = "Tayari kucheza"
            setTextColor(Color.LTGRAY)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 12)
        }

        val playerView = PlayerView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                600
            )
            setBackgroundColor(Color.BLACK)
        }

        val btnPlaySample = Button(this).apply {
            text = "Play Sample Stream"
            setOnClickListener { playSample() }
        }

        val btnSpeed = Button(this).apply {
            text = "Speed: 1.0x"
            setOnClickListener {
                speedIndex = (speedIndex + 1) % speeds.size
                val newSpeed = speeds[speedIndex]
                player?.setPlaybackSpeed(newSpeed)
                text = "Speed: ${newSpeed}x"
            }
        }

        val btnVoice = Button(this).apply {
            text = "Voice Command"
            setOnClickListener { startVoiceCommand() }
        }

        root.addView(title)
        root.addView(statusText)
        root.addView(playerView)
        root.addView(btnPlaySample)
        root.addView(btnSpeed)
        root.addView(btnVoice)
        setContentView(root)

        initPlayerSafely(playerView)
        requestBasicPermissions()
    }

    private fun initPlayerSafely(playerView: PlayerView) {
        try {
            val exo = ExoPlayer.Builder(this).build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        statusText?.text = "Kosa la media: ${error.errorCodeName}"
                    }
                })
            }
            playerView.player = exo
            player = exo

            val sessionId = exo.audioSessionId
            if (sessionId > 0) {
                try {
                    equalizer = Equalizer(0, sessionId).apply { enabled = true }
                } catch (_: Exception) {
                    equalizer = null
                }
            }
        } catch (e: Exception) {
            statusText?.text = "Imeshindwa kuanzisha player: ${e.message}"
        }
    }

    private fun playSample() {
        val exo = player ?: return
        val sampleUrl = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4"
        exo.setMediaItem(MediaItem.fromUri(sampleUrl))
        exo.prepare()
        exo.play()
        statusText?.text = "Inacheza video ya mfano..."
    }

    private fun startVoiceCommand() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText?.text = "Voice recognition haipatikani kwenye kifaa hiki"
            return
        }
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            }
            startActivityForResult(intent, 202)
        } catch (e: Exception) {
            statusText?.text = "Imeshindwa kufungua sauti: ${e.message}"
        }
    }

    private fun requestBasicPermissions() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.READ_MEDIA_AUDIO)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED) {
                needed.add(Manifest.permission.READ_MEDIA_VIDEO)
            }
        }
        if (needed.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toTypedArray(), 101)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        player?.release()
        player = null
    }
}
