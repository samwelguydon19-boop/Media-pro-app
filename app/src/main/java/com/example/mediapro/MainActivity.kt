package com.example.mediapro

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var player: ExoPlayer
    private var equalizer: Equalizer? = null
    private var isZoomed = false
    private var speedIndex = 0
    private val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)
    private var repeatModeIndex = 0
    private val repeatModes = listOf(Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ONE, Player.REPEAT_MODE_ALL)

    private val pickMedia = registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            player.setMediaItems(uris.map { MediaItem.fromUri(it) })
            player.prepare()
            player.play()
        }
    }

    private val voicePick = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val cmd = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.lowercase(Locale.getDefault()) ?: ""
        when {
            cmd.contains("next") || cmd.contains("ifuata") -> player.seekToNext()
            cmd.contains("prev") || cmd.contains("nyuma") -> player.seekToPrevious()
            cmd.contains("repeat") || cmd.contains("rudia") -> {
                repeatModeIndex = (repeatModeIndex + 1) % repeatModes.size
                player.repeatMode = repeatModes[repeatModeIndex]
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPerms()

        player = ExoPlayer.Builder(this).build().apply {
            addListener(object : Player.Listener {
                override fun onAudioSessionIdChanged(id: Int) {
                    if (id != 0) {
                        runCatching {
                            equalizer?.release()
                            equalizer = Equalizer(0, id).apply { enabled = true }
                        }
                    }
                }
            })
        }

        val playerView = PlayerView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 620)
            player = this@MainActivity.player
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            addView(playerView)
            addView(Button(this@MainActivity).apply {
                text = "Chagua Muziki / Video"
                setOnClickListener { pickMedia.launch("*/*") }
            })
            addView(Button(this@MainActivity).apply {
                text = "Speed: 1.0x"
                setOnClickListener {
                    speedIndex = (speedIndex + 1) % speeds.size
                    player.setPlaybackSpeed(speeds[speedIndex])
                    text = "Speed: ${speeds[speedIndex]}x"
                }
            })
            addView(Button(this@MainActivity).apply {
                text = "Zoom: Normal"
                setOnClickListener {
                    isZoomed = !isZoomed
                    playerView.resizeMode = if (isZoomed) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                    text = if (isZoomed) "Zoom: ON" else "Zoom: Normal"
                }
            })
            addView(Button(this@MainActivity).apply {
                text = "Repeat: OFF"
                setOnClickListener {
                    repeatModeIndex = (repeatModeIndex + 1) % repeatModes.size
                    player.repeatMode = repeatModes[repeatModeIndex]
                    text = "Repeat Mode: ${repeatModeIndex}"
                }
            })
            addView(Button(this@MainActivity).apply {
                text = "Ruhusa Overlay"
                setOnClickListener {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this@MainActivity)) {
                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                    }
                }
            })
            addView(Button(this@MainActivity).apply {
                text = "Voice (Next / Prev / Repeat)"
                setOnClickListener {
                    if (SpeechRecognizer.isRecognitionAvailable(this@MainActivity)) {
                        voicePick.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        })
                    }
                }
            })
        }
        setContentView(root)
    }

    private fun requestPerms() {
        val list = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) list.add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) != PackageManager.PERMISSION_GRANTED) list.add(Manifest.permission.READ_MEDIA_AUDIO)
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED) list.add(Manifest.permission.READ_MEDIA_VIDEO)
        }
        if (list.isNotEmpty()) ActivityCompat.requestPermissions(this, list.toTypedArray(), 101)
    }

    override fun onDestroy() {
        super.onDestroy()
        equalizer?.release()
        player.release()
    }
}
