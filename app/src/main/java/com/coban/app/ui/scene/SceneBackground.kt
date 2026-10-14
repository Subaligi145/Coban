package com.coban.app.ui.scene

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.view.TextureView
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer

private const val SCENES_DIR = "scenes"
private val POSTER_EXTENSIONS = listOf("webp", "jpg", "png")

/**
 * Her ekranın arkasındaki fotogerçekçi sahne. Video ve afiş dosyaları isteğe bağlıdır:
 * `assets/scenes/<dosyaAdı>.mp4` varsa sessiz oynatılır (döngülü sahnelerde sonsuz), yoksa
 * `<dosyaAdı>.webp/jpg/png` afişi, o da yoksa sahnenin renklerinden bir degrade gösterilir.
 * Böylece uygulama, videolar henüz üretilmemişken de düzgün görünür.
 */
@Composable
fun SceneBackground(
    scene: CobanScene,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        Crossfade(targetState = scene, animationSpec = tween(700), label = "scene") { current ->
            SceneLayer(current)
        }
        // Yazıların her videoda okunabilmesi için üstte hafif, altta (menü ve butonlar) koyu perde.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.35f),
                        0.3f to Color.Black.copy(alpha = 0.08f),
                        0.6f to Color.Black.copy(alpha = 0.25f),
                        1f to Color.Black.copy(alpha = 0.75f)
                    )
                )
        )
        content()
    }
}

@Composable
private fun SceneLayer(scene: CobanScene) {
    val context = LocalContext.current
    val files = remember { SceneFiles.list(context) }
    val hasVideo = "${scene.fileName}.mp4" in files
    val posterName = POSTER_EXTENSIONS.map { "${scene.fileName}.$it" }.firstOrNull { it in files }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(scene.topColor, scene.bottomColor)))
    ) {
        if (posterName != null) {
            val poster = remember(posterName) {
                runCatching {
                    context.assets.open("$SCENES_DIR/$posterName").use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
            poster?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        if (hasVideo) SceneVideo(scene)
    }
}

@Composable
private fun SceneVideo(scene: CobanScene) {
    val context = LocalContext.current
    var firstFrameShown by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(if (firstFrameShown) 1f else 0f, tween(600), label = "videoIn")

    val player = remember(scene) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri("asset:///$SCENES_DIR/${scene.fileName}.mp4"))
            repeatMode = if (scene.loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }
    val textureView = remember { TextureView(context) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrameShown = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                textureView.centerCrop(videoSize.width, videoSize.height)
            }
        }
        player.addListener(listener)
        player.setVideoTextureView(textureView)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Uygulama arka plandayken video boşuna pil yemesin.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_START -> if (scene.loop || player.playbackState != Player.STATE_ENDED) player.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        factory = { textureView },
        modifier = Modifier.fillMaxSize().alpha(alpha),
        update = { view ->
            player.videoSize.takeIf { it.width > 0 }?.let { view.centerCrop(it.width, it.height) }
        }
    )
}

// TextureView videoyu varsayılan olarak ekrana sündürür; bu dönüşüm "ContentScale.Crop" gibi
// en-boy oranını koruyup taşan kenarları kırpar.
private fun TextureView.centerCrop(videoWidth: Int, videoHeight: Int) {
    if (width == 0 || height == 0) {
        post { if (width > 0) centerCrop(videoWidth, videoHeight) }
        return
    }
    val viewW = width.toFloat()
    val viewH = height.toFloat()
    val scale = maxOf(viewW / videoWidth, viewH / videoHeight)
    val matrix = Matrix().apply {
        setScale(videoWidth * scale / viewW, videoHeight * scale / viewH, viewW / 2f, viewH / 2f)
    }
    setTransform(matrix)
}

private object SceneFiles {
    @Volatile
    private var cached: Set<String>? = null

    fun list(context: Context): Set<String> =
        cached ?: (runCatching { context.assets.list(SCENES_DIR)?.toSet() }.getOrNull() ?: emptySet())
            .also { cached = it }
}
