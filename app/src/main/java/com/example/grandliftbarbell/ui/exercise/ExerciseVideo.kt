package com.example.grandliftbarbell.ui.exercise

import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.grandliftbarbell.R

/**
 * Hareketin form videosu: sessiz, döngüde, ekran öne gelince oynar.
 *
 * Videoyu kullanıcı kendi çektiği için sesin bir anlamı yok; tam ekranda ses açılır.
 * Dosya kaybolmuşsa bu bileşen hiç çağrılmaz, çağıran `videoUri`'yi `null` görür
 * ([com.example.grandliftbarbell.data.media.ExerciseVideoStore.resolve]).
 *
 * @param onClick verilirse dokununca çalışır (tam ekran). `null` ise video tıklanamaz.
 * @param playing `false` ise durur. Tam ekran açıkken arkadaki oynatıcı boşuna çalışmasın diye.
 */
@Composable
fun ExerciseVideo(
    uri: Uri,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    playing: Boolean = true,
) {
    val player = rememberExoPlayer(uri = uri, muted = true, playing = playing)
    var aspectRatio by remember(uri) { mutableFloatStateOf(DEFAULT_ASPECT_RATIO) }

    DisposableEffect(player) {
        // Dikey çekilmiş videoyu 16:9 kutuya sokmak iki yanında koca boşluk bırakıyor; kutu
        // videonun kendi oranını alıyor.
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val width = videoSize.width * videoSize.pixelWidthHeightRatio
                val height = videoSize.height
                if (width > 0f && height > 0) {
                    aspectRatio = (width / height).coerceIn(MIN_ASPECT_RATIO, MAX_ASPECT_RATIO)
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    val clickLabel = stringResource(R.string.exercise_video_fullscreen)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(MaterialTheme.shapes.medium)
            .background(Color.Black)
            .then(
                if (onClick == null) Modifier else Modifier.clickable(onClickLabel = clickLabel, onClick = onClick),
            ),
    ) {
        VideoSurface(player = player, showController = false, modifier = Modifier.fillMaxSize())
    }
}

/** Tam ekran oynatma: kontroller açık, ses açık. Baştan başlar. */
@Composable
fun ExerciseVideoDialog(uri: Uri, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val player = rememberExoPlayer(uri = uri, muted = false)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onDismiss),
        ) {
            VideoSurface(player = player, showController = true, modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * Oynatıcıyı [uri] başına bir kez kurar, ekran arka plana gidince durdurur, bileşen kalkınca bırakır.
 */
@Composable
private fun rememberExoPlayer(uri: Uri, muted: Boolean, playing: Boolean = true): ExoPlayer {
    val context = LocalContext.current
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_ALL
            volume = if (muted) 0f else 1f
            prepare()
        }
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }
    LifecycleResumeEffect(player, playing) {
        if (playing) player.play() else player.pause()
        onPauseOrDispose { player.pause() }
    }

    return player
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoSurface(player: ExoPlayer, showController: Boolean, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            PlayerView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                useController = showController
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShutterBackgroundColor(Color.Black.toArgb())
            }
        },
        update = { view -> view.player = player },
        onRelease = { view -> view.player = null },
    )
}

/** Video ölçüsü gelene kadar kullanılan oran; çoğu telefon videosu yatay 16:9. */
private const val DEFAULT_ASPECT_RATIO = 16f / 9f
private const val MIN_ASPECT_RATIO = 0.5f
private const val MAX_ASPECT_RATIO = 2f
