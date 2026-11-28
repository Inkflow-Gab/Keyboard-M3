package com.expressive.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.AnimatedImageDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================================
// ЖИВОЙ ФОН: GIF И ANIMATED WEBP
//
// Раньше фон читался через BitmapFactory — от анимированного файла оставался
// один первый кадр, и GIF «замирал». Теперь такой фон рисует AnimatedImageDrawable
// (Android 9+): он сам листает кадры в нужном размере, а клавиатура решает, когда
// их показывать.
//  • кадры не проходят через состояние Compose — перерисовывается только View;
//  • пока клавиатура скрыта, анимация стоит;
//  • ограничение кадров в секунду, нагрев телефона и энергосбережение замедляют
//    живой фон, а не только разрешение шейдеров;
//  • до четырёх файлов в подборке меняются по таймеру с плавным переходом.
//
// Живой фон показывается вместо статичного фото: видео, фото и GIF — три разных
// способа, одновременно нужен один.
// ============================================================================

/** Политика показа подборки и кадров. Чистая логика без Android — покрыта юнит-тестами. */
internal object GifTiming {
    /** Сколько фонов помещается в подборку. */
    const val SLOTS = 4

    /** С этого значения кадры не ограничиваем: drawable идёт с частотой самого файла. */
    const val FREE_FPS = 24

    /**
     * Сколько кадров в секунду показывать. 0 — анимацию выключаем совсем (остаётся первый кадр).
     * Нагрев и энергосбережение только снижают частоту, но не поднимают её выше настройки.
     */
    fun fps(fpsSetting: Int, thermalFps: Int, powerSaver: Boolean, paused: Boolean = false): Int {
        if (paused) return 0
        var fps = fpsSetting.coerceIn(5, 30)
        if (thermalFps in 1 until fps) fps = thermalFps
        if (powerSaver) fps = min(fps, 10)
        return fps
    }

    /** Секунд на один фон подборки; 0 — подборки нет. */
    fun slideSeconds(seconds: Int, count: Int): Int =
        if (count <= 1) 0 else seconds.coerceIn(3, 3600)

    /** Кросс-фейд короче самого перехода, иначе фон не успевает показаться. */
    fun crossFadeMs(seconds: Int, smooth: Boolean, count: Int, fadeMs: Int = 450): Long {
        if (!smooth || count <= 1) return 0L
        val period = slideSeconds(seconds, count) * 1000L
        return min(fadeMs.coerceIn(0, 2000).toLong(), period / 3).coerceAtLeast(0L)
    }

    /** Какой фон подборки показан на этой секунде. */
    fun slotAt(elapsedMs: Long, seconds: Int, count: Int): Int {
        if (count <= 1) return 0
        val period = slideSeconds(seconds, count) * 1000L
        return ((elapsedMs.coerceAtLeast(0L) / period) % count).toInt()
    }
}

/** Импорт живого фона: проверяем, что файл действительно анимированный, и кладём его в слот. */
internal object GifBackgroundImporter {
    /** Android 9 — первый, где AnimatedImageDrawable читает кадры из обычного файла. */
    val supported: Boolean get() = Build.VERSION.SDK_INT >= 28

    private val MIME = setOf("image/gif", "image/webp", "image/png")

    /** Формат может быть анимированным: GIF, WebP, APNG. */
    fun accepts(mime: String?): Boolean = mime != null && MIME.contains(mime.lowercase())

    /**
     * Возвращает номер слота, в который попал файл, или null.
     * Битый и статичный файл не занимает место фона: подборка не должна показывать пустоту.
     */
    fun import(context: Context, uri: Uri, slot: Int): Int? = runCatching {
        if (!supported) return null
        val target = slot.coerceIn(0, GifTiming.SLOTS - 1)
        // копируем во временный файл: доступ к чужому uri теряется сразу после выбора
        val tmp = File(context.filesDir, "${KeyboardPrefs.BG_GIF_PREFIX}$target.tmp")
        tmp.delete()
        try {
            var total = 0L
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmp).use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        // клавиатура живёт в тесной памяти: фону больше 32 МБ не нужно
                        if (total > 32L * 1024 * 1024) return@runCatching null
                        out.write(buf, 0, n)
                    }
                }
                true
            } ?: false
            if (!copied || total < 64L) return@runCatching null
            if (!isAnimated(tmp)) return@runCatching null
            if (!tmp.renameTo(File(context.filesDir, KeyboardPrefs.bgGifName(target)))) return@runCatching null
            target
        } finally {
            runCatching { tmp.delete() }
        }
    }.getOrNull()

    /** Обычная картинка (не анимация) — ей место в «Фото», а не в подборке живых фонов. */
    private fun isAnimated(file: File): Boolean = runCatching {
        android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(file)) { decoder, _, _ ->
            decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
        } is AnimatedImageDrawable
    }.getOrDefault(false)
}

/**
 * Один живой фон. View, а не Compose-картинка: drawable сам просит перерисовку
 * на каждом кадре, и нам не нужно гонять состояние Compose двадцать раз в секунду.
 */
@Composable
internal fun GifBackgroundFile(file: File, settings: KeyboardSettings, modifier: Modifier, alpha: Float = 1f) {
    val fps = GifTiming.fps(settings.bgGifFps, GlThermal.fpsCap(), PowerState.saver, settings.bgGifPaused)
    val blur = settings.bgBlurDp
    val blurMod = if (blur > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(blur.dp) else Modifier
    AndroidView(
        factory = { GifBackgroundView(it, file) },
        modifier = modifier.then(blurMod),
        onRelease = { it.release() },
        update = { view ->
            view.alpha = alpha.coerceIn(0f, 1f)
            view.frame = settings.photoFrame
            view.setPlaying(fps)
        }
    )
}

/** Подборка: до четырёх живых фонов по кругу. */
@Composable
internal fun GifBackground(settings: KeyboardSettings, modifier: Modifier, alpha: Float) {
    val context = LocalContext.current
    val files = remember(settings.bgGifVersion, settings.bgGifSlots) { settings.bgGifFiles(context) }
    if (files.isEmpty() || alpha <= 0.01f) return
    // анимация живёт, только пока окно клавиатуры на экране
    var started by remember { mutableStateOf(false) }
    LifecycleStartEffect(Unit) {
        started = true
        onStopOrDispose { started = false }
    }
    if (!started) return

    val count = files.size
    val seconds = GifTiming.slideSeconds(settings.bgSlideSeconds, count)
    val fadeMs = GifTiming.crossFadeMs(settings.bgSlideSeconds, settings.bgCrossFade, count)
    var index by remember(files) { mutableIntStateOf(0) }
    var previous by remember(files) { mutableStateOf(-1) }
    val fade = remember(files) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // подборка листается, только пока клавиатура на экране: таймер не тикает в фоне
    LaunchedEffect(files, seconds, fadeMs, started) {
        if (seconds <= 0) return@LaunchedEffect
        while (true) {
            delay(seconds * 1000L)
            // оба изменения — в одном кадре: старый фон остаётся на месте, пока новый проявляется
            previous = index
            index = (index + 1) % count
            scope.launch {
                if (fadeMs > 0L) {
                    fade.snapTo(1f)
                    fade.animateTo(0f, tween(fadeMs.toInt()))
                } else {
                    fade.snapTo(0f)
                }
            }
        }
    }

    Box(modifier) {
        // уходящий фон рисуем первым и гасим — переход без вспышки и пустого кадра
        if (previous in files.indices && previous != index) {
            key(files[previous]) {
                GifBackgroundFile(files[previous], settings, Modifier.fillMaxSize(), alpha * fade.value)
            }
        }
        key(files[index]) {
            GifBackgroundFile(files[index], settings, Modifier.fillMaxSize(), alpha)
        }
    }
}

private class GifBackgroundView(context: Context, private val file: File) : View(context) {
    private var drawable: AnimatedImageDrawable? = null
    private var source = Size.Zero
    // -1 — частота ещё не задана: первое setPlaying() должно запустить анимацию, а не совпасть с ней
    private var playing = -1
    private val main = Handler(Looper.getMainLooper())

    var frame = PhotoFrame()
        set(value) {
            field = value
            invalidate()
        }

    /**
     * Ограничение частоты кадров. Drawable листает кадры с частотой файла, поэтому
     * при низкой настройке (нагрев, экономия заряда) мы даём ему один интервал
     * на кадр, а остальное время держим на паузе.
     */
    private val tick = object : Runnable {
        override fun run() {
            val d = drawable ?: return
            main.removeCallbacks(stopOnce)
            runCatching { d.start() }
            val interval = 1000L / playing.coerceAtLeast(1)
            main.postDelayed(stopOnce, interval)
            main.postDelayed(this, interval)
        }
    }

    private val stopOnce = Runnable { runCatching { drawable?.stop() } }

    init {
        // isOpaque у View только для чтения — прозрачность задаёт альфа в Compose
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        if (Build.VERSION.SDK_INT >= 28) {
            runCatching {
                val d = android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(file)) { decoder, info, _ ->
                    decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    // фон за клавишами крупнее 720 px не нужен: память клавиатуры — самая тесная
                    val edge = maxOf(info.size.width, info.size.height)
                    if (edge > 720) {
                        val k = 720f / edge
                        decoder.setTargetSize(
                            (info.size.width * k).roundToInt().coerceAtLeast(1),
                            (info.size.height * k).roundToInt().coerceAtLeast(1)
                        )
                    }
                } as? AnimatedImageDrawable ?: return@runCatching
                d.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                // View сам перерисовывается на каждый кадр drawable
                d.callback = this
                drawable = d
                source = Size(d.intrinsicWidth.toFloat(), d.intrinsicHeight.toFloat())
            }
        }
    }

    /** Частота кадров: 0 — стоит на текущем кадре, 24 и выше — как в файле. */
    fun setPlaying(fps: Int) {
        if (playing == fps) return
        playing = fps
        val d = drawable ?: return
        main.removeCallbacks(tick)
        main.removeCallbacks(stopOnce)
        if (fps <= 0) {
            runCatching { d.stop() }
            invalidate()
        } else if (fps >= GifTiming.FREE_FPS) {
            runCatching { if (!d.isRunning) d.start() }
        } else {
            main.post(tick)
        }
    }

    fun release() {
        main.removeCallbacks(tick)
        main.removeCallbacks(stopOnce)
        runCatching { drawable?.stop() }
        drawable = null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val fps = playing
        if (fps <= 0) return
        // после отсоединения drawable остановлен: заново включаем ту же частоту, минуя проверку «не изменилось»
        playing = -1
        setPlaying(fps)
    }

    override fun onDetachedFromWindow() {
        main.removeCallbacks(tick)
        main.removeCallbacks(stopOnce)
        runCatching { drawable?.stop() }
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val d = drawable ?: return
        if (source.width <= 0f || source.height <= 0f || width == 0 || height == 0) return
        val bounds = backgroundFrame(source, Size(width.toFloat(), height.toFloat()), frame)
        canvas.save()
        canvas.clipRect(0, 0, width, height)
        d.setBounds(
            bounds.left.roundToInt(), bounds.top.roundToInt(),
            bounds.right.roundToInt(), bounds.bottom.roundToInt()
        )
        d.draw(canvas)
        canvas.restore()
    }
}
