package com.example.grandliftbarbell.ui.form

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview as ComposePreview
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.common.TopBarIconButton
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import kotlinx.coroutines.awaitCancellation
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

@Composable
fun FormAnalysisRoute(
    onBack: () -> Unit,
    viewModel: FormAnalysisViewModel = viewModel(factory = FormAnalysisViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FormAnalysisScreen(state = state, onBack = onBack)
}

/**
 * Form analizi kamera ekranı (Faz 7).
 *
 * Şu anki hâli **sadece gösteriyor**: kameradan gelen görüntünün üstüne bulunan iskelet çiziliyor,
 * form hakkında hiçbir hüküm verilmiyor. Tekrar sayma ve hareket bazlı kurallar sonraki adımlar;
 * iskeletin kadrajla hizalı durduğunu gözle doğrulamak onların dayanağı.
 *
 * Görüntü cihazdan çıkmıyor (karar 55): ne kaydediliyor ne gönderiliyor, analiz uygulamanın içinde.
 */
@Composable
fun FormAnalysisScreen(
    state: FormAnalysisUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var lensFacing by rememberSaveable { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    val hasFrontCamera = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            GrandLiftTopBar(
                title = state.exerciseName,
                onBack = onBack,
                actions = {
                    if (hasFrontCamera) {
                        TopBarIconButton(
                            icon = R.drawable.ic_camera_flip,
                            contentDescription = stringResource(R.string.form_analysis_switch_camera),
                        ) {
                            lensFacing = when (lensFacing) {
                                CameraSelector.LENS_FACING_BACK -> CameraSelector.LENS_FACING_FRONT
                                else -> CameraSelector.LENS_FACING_BACK
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            contentAlignment = Alignment.Center,
        ) {
            CameraPermissionGate { PoseCamera(lensFacing = lensFacing) }
        }
    }
}

/**
 * Kamera izni verilmişse [content]'i gösterir, verilmemişse açıklama ve izin düğmesi.
 *
 * İzin ekrana girilir girilmez bir kez isteniyor: ekrana gelmenin tek yolu "formu analiz et"
 * düğmesi, yani kullanıcı kamerayı zaten kendi istedi, araya bir "şimdi izin isteyeceğim" adımı
 * koymak boşuna bir dokunuş olurdu. Reddedildikten sonra tekrar istemek işe yaramıyor (sistem
 * diyaloğu ikinci redden sonra hiç açılmıyor), o yüzden düğme ayarlara yönlendiriyor.
 */
@Composable
private fun CameraPermissionGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var isGranted by remember { mutableStateOf(context.hasCameraPermission) }
    var wasDenied by rememberSaveable { mutableStateOf(false) }
    var wasAsked by rememberSaveable { mutableStateOf(false) }

    val requestPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        isGranted = granted
        wasDenied = !granted
    }

    // Ayarlardan izin verilip geri dönülmüş olabilir; ekran her öne geldiğinde yeniden bakılıyor.
    LaunchedEffect(Unit) {
        isGranted = context.hasCameraPermission
        if (!isGranted && !wasAsked) {
            wasAsked = true
            requestPermission.launch(Manifest.permission.CAMERA)
        }
    }

    if (isGranted) {
        content()
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(
            text = stringResource(R.string.form_analysis_permission_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.form_analysis_permission_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (wasDenied) {
            Button(onClick = { context.openAppSettings() }, shape = MaterialTheme.shapes.small) {
                Text(stringResource(R.string.form_analysis_permission_settings))
            }
        } else {
            Button(
                onClick = { requestPermission.launch(Manifest.permission.CAMERA) },
                shape = MaterialTheme.shapes.small,
            ) {
                Text(stringResource(R.string.form_analysis_permission_grant))
            }
        }
    }
}

/**
 * Kamera önizlemesi + üstünde iskelet.
 *
 * Önizleme Compose yerine [PreviewView] ile: iskeletin görüntüyle hizalı durması kadrajın nasıl
 * kırpıldığını bilmeyi gerektiriyor, `ScaleType.FILL_CENTER` de [PoseOverlay] içinde birebir
 * tekrarlanabilen bilinen bir kırpma. Compose'un viewfinder'ı bu hesabı kendi dönüşüm matrisiyle
 * yapıyor; onu çözmek yerine kırpmayı iki tarafta da açıkça yazmak daha az sürpriz üretti.
 *
 * Bulunan poz [MutableState] olarak taşınıyor ve çizim aşamasında okunuyor: kare başına besteleme
 * olmuyor (gerekçe [PoseOverlay] içinde).
 */
@Composable
private fun PoseCamera(lensFacing: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val pose: MutableState<PoseFrame?> = remember { mutableStateOf(null) }

    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }

    // Analiz tek bir arka plan iş parçacığında koşuyor; ekrandan çıkınca kapanıyor.
    val analysisExecutor: ExecutorService = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(analysisExecutor) {
        onDispose { analysisExecutor.shutdown() }
    }

    // Kullanıcı sayacı kendi tutmuyor, ekranda bir şey de okumuyor: ekran kapanırsa analiz durur.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(lensFacing) {
        pose.value = null
        val provider = context.awaitCameraProvider()
        val analyzer = PoseAnalyzer(
            mirrored = lensFacing == CameraSelector.LENS_FACING_FRONT,
        ) { frame -> pose.value = frame }

        val preview = Preview.Builder().build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }
        val analysis = ImageAnalysis.Builder()
            // Model bir kareyi çözerken biriken kareler atılıyor: analiz kameraya yetişemezse
            // gecikmeli bir kuyruk değil, en yeni kare işlenmeli.
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { it.setAnalyzer(analysisExecutor, analyzer) }

        try {
            provider.unbindAll()
            provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.Builder().requireLensFacing(lensFacing).build(),
                preview,
                analysis,
            )
            // Ekranda kalındığı sürece bağlı kalsın; temizlik iptal edilince finally'de.
            awaitCancellation()
        } finally {
            provider.unbindAll()
            analysis.clearAnalyzer()
            analyzer.close()
            pose.value = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        PoseOverlay(frame = { pose.value }, modifier = Modifier.fillMaxSize())
    }
}

private val Context.hasCameraPermission: Boolean
    get() = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

/**
 * CameraX'in sağlayıcısı `ListenableFuture` ile geliyor; onu beklemek için Guava interop'u
 * eklemek yerine tek seferlik bir köprü. Sonuç ana iş parçacığında dönüyor.
 */
private suspend fun Context.awaitCameraProvider(): ProcessCameraProvider =
    suspendCancellableCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener(
            {
                try {
                    continuation.resume(future.get())
                } catch (e: Exception) {
                    continuation.resumeWithException(e)
                }
            },
            ContextCompat.getMainExecutor(this),
        )
    }

@ComposePreview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun FormAnalysisPermissionPreview() {
    GrandLiftBarbellTheme {
        // Önizlemede kamera yok; izin kapısının reddedilmiş hâli görünür.
        FormAnalysisScreen(state = FormAnalysisUiState(isLoading = false, exerciseName = "Squat"), onBack = {})
    }
}


