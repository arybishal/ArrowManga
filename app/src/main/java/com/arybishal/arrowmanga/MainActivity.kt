package com.arybishal.arrowmanga

/*
 * ArrowManga v0.3.0 — Kotlin/Jetpack Compose port of the open-source
 * gtxPrime/arrow-escape game (MIT License, ported with authorization;
 * credit in Settings). Game logic lives in Levels.kt, self-update in
 * Update.kt. All 500 levels ship in assets/levels.bin (LVLB v2).
 */

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------- palette

// Fredoka gaming font everywhere (OFL): Medium body, SemiBold/Bold
// headings+buttons. Never thin/light weights — readability locked
// 2026-12-20 after user feedback on the old thin font.
private val GameFont = FontFamily(
    Font(R.font.fredoka_medium, FontWeight.Normal),
    Font(R.font.fredoka_medium, FontWeight.Medium),
    Font(R.font.fredoka_semibold, FontWeight.SemiBold),
    Font(R.font.fredoka_bold, FontWeight.Bold),
    Font(R.font.fredoka_bold, FontWeight.ExtraBold),
    Font(R.font.fredoka_bold, FontWeight.Black)
)

private data class Palette(
    val dark: Boolean,
    val bg: Color, val bgEnd: Color, val surface: Color, val surfaceLight: Color,
    val primary: Color, val primaryDark: Color, val text: Color, val textSecondary: Color,
    val arrow: Color, val heartEmpty: Color
)

// Manga palette (locked 2026-12-20): pure white page, thick ink,
// bold red + electric blue. NO yellowish/cream/sage backgrounds ever.
// Dark mode = true ink navy/black, never sage.
private fun palette(dark: Boolean) = if (dark) Palette(
    dark = true,
    bg = Color(0xFF0B1026), bgEnd = Color(0xFF05070F), surface = Color(0xFF151D3D),
    surfaceLight = Color(0xFF2A3768), primary = Color(0xFF4D8DFF),
    primaryDark = Color(0xFFDCEBFF), text = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFC7D2FE), arrow = Color(0xFFDCEBFF),
    heartEmpty = Color(0xFF3A4670)
) else Palette(
    dark = false,
    bg = Color(0xFFFFFFFF), bgEnd = Color(0xFFEFF4FF), surface = Color(0xFFFFFFFF),
    surfaceLight = Color(0xFFDCE8FF), primary = Color(0xFF1E6BFF),
    primaryDark = Color(0xFF0B1E4B), text = Color(0xFF101828),
    textSecondary = Color(0xFF344054), arrow = Color(0xFF0A1F5C),
    heartEmpty = Color(0xFFCBD5E1)
)

private val BlockedRed = Color(0xFFE50914)
private val CoinGold = Color(0xFFF1C40F)
// Deflector coins (v0.3.9): electric-blue disc + thick white arrow so
// they can never be mistaken for plain gold collect coins. The gold
// outer ring says "still collectible (+1)".
private val DeflectorBlue = Color(0xFF1E6BFF)
private val DeflectorBlueDark = Color(0xFF0B3D99)

// ---------------------------------------------------------------- progress store

private class Store(context: Context) {
    private val prefs = context.getSharedPreferences("arrowmanga_progress", Context.MODE_PRIVATE)

    var coins by mutableIntStateOf(prefs.getInt("coins", 0))
    // 5 free hints for everyone: new players and existing players
    // upgrading, granted once via the freeHintsGranted migration flag.
    var freeHints by mutableIntStateOf(
        if (prefs.getBoolean("freeHintsGranted", false)) prefs.getInt("freeHints", 0)
        else Economy.FREE_HINTS_AT_START
    )
    var totalScore by mutableIntStateOf(prefs.getInt("totalScore", 0))
    var currentLevel by mutableIntStateOf(prefs.getInt("currentLevel", 1).coerceIn(1, 500))
    var highestUnlocked by mutableIntStateOf(prefs.getInt("highestUnlockedLevel", 1).coerceIn(1, 500))
    var streakDays by mutableIntStateOf(prefs.getInt("streakDays", 0))
    /** Winning streak: first-completion wins in a row; loss resets. */
    var winStreak by mutableIntStateOf(prefs.getInt("winStreak", 0))
    var bestWinStreak by mutableIntStateOf(prefs.getInt("bestWinStreak", 0))
    var stars by mutableStateOf<Map<Int, Int>>(parseStars(prefs.getString("stars", "") ?: ""))
    var soundOn by mutableStateOf(prefs.getBoolean("soundEnabled", true))
    var musicOn by mutableStateOf(prefs.getBoolean("musicEnabled", true))
    var musicVolume by mutableIntStateOf(
        AudioVolume.clampPercent(prefs.getInt("musicVolume", AudioVolume.DEFAULT_MUSIC_PERCENT)))
    var sfxVolume by mutableIntStateOf(
        AudioVolume.clampPercent(prefs.getInt("sfxVolume", AudioVolume.DEFAULT_SFX_PERCENT)))
    var vibrationOn by mutableStateOf(prefs.getBoolean("vibrationEnabled", true))
    /** 0 = follow system, 1 = light, 2 = dark. */
    var themeMode by mutableIntStateOf(prefs.getInt("themeMode", 0))
    // Interstitial cadence: wins since last interstitial + when it showed.
    // Daily Challenge (v0.4.1): per-date attempts/completion/reward.
    var dailyEpochDay by mutableStateOf(prefs.getLong("dailyEpochDay", -1L))
    var dailyAttempts by mutableIntStateOf(prefs.getInt("dailyAttempts", 0))
    var dailyCompleted by mutableStateOf(prefs.getBoolean("dailyCompleted", false))
    var dailyEarned by mutableIntStateOf(prefs.getInt("dailyEarned", 0))
    var dailyReward by mutableIntStateOf(prefs.getInt("dailyReward", 0))
    var lastRewardedEpochDay by mutableStateOf(prefs.getLong("lastRewardedEpochDay", -1L))
    var winsSinceInterstitial by mutableIntStateOf(prefs.getInt("winsSinceInterstitial", 0))
    var lastInterstitialMs by mutableStateOf(prefs.getLong("lastInterstitialMs", 0L))

    init {
        if (!prefs.getBoolean("freeHintsGranted", false)) {
            prefs.edit().putBoolean("freeHintsGranted", true)
                .putInt("freeHints", freeHints).apply()
        }
        recordDailyPlay()
        ensureDaily()
    }

    /** Roll the Daily Challenge to today (never backwards). */
    fun ensureDaily() {
        val effective = DailyChallenge.effectiveEpochDay(
            LocalDate.now().toEpochDay(), dailyEpochDay, lastRewardedEpochDay)
        if (effective != dailyEpochDay) {
            dailyEpochDay = effective
            dailyAttempts = 0
            dailyCompleted = lastRewardedEpochDay >= effective
            dailyEarned = 0
            dailyReward = 0
            save()
        }
    }

    val dailyLevel: Int get() = DailyChallenge.levelFor(dailyEpochDay)

    /** Each fresh daily board start counts as one attempt. */
    fun startDailyAttempt() {
        ensureDaily()
        if (!dailyCompleted) { dailyAttempts++; save() }
    }

    /**
     * Daily win: board coins bank + 100 first-try / 50 later,
     * once per day. Returns the daily reward part.
     */
    fun recordDailyWin(collectedCoins: Int): Int {
        ensureDaily()
        val reward = if (dailyCompleted) 0 else DailyChallenge.reward(
            dailyAttempts, lastRewardedEpochDay, dailyEpochDay)
        coins += collectedCoins.coerceAtLeast(0) + reward
        dailyCompleted = true
        dailyReward = reward
        dailyEarned = collectedCoins.coerceAtLeast(0) + reward
        if (reward > 0) lastRewardedEpochDay = dailyEpochDay
        winsSinceInterstitial++
        save()
        return reward
    }

    private fun parseStars(raw: String): Map<Int, Int> =
        raw.split(",").mapNotNull { part ->
            val kv = part.split(":")
            if (kv.size == 2) kv[0].toIntOrNull()?.let { l -> kv[1].toIntOrNull()?.let { l to it } }
            else null
        }.toMap()

    private fun save() {
        prefs.edit()
            .putInt("coins", coins).putInt("freeHints", freeHints)
            .putInt("totalScore", totalScore)
            .putInt("currentLevel", currentLevel)
            .putInt("highestUnlockedLevel", highestUnlocked)
            .putInt("streakDays", streakDays)
            .putInt("winStreak", winStreak).putInt("bestWinStreak", bestWinStreak)
            .putString("stars", stars.entries.joinToString(",") { "${it.key}:${it.value}" })
            .putBoolean("soundEnabled", soundOn).putBoolean("musicEnabled", musicOn)
            .putInt("musicVolume", musicVolume).putInt("sfxVolume", sfxVolume)
            .putBoolean("vibrationEnabled", vibrationOn).putInt("themeMode", themeMode)
            .putLong("dailyEpochDay", dailyEpochDay)
            .putInt("dailyAttempts", dailyAttempts)
            .putBoolean("dailyCompleted", dailyCompleted)
            .putInt("dailyEarned", dailyEarned)
            .putInt("dailyReward", dailyReward)
            .putLong("lastRewardedEpochDay", lastRewardedEpochDay)
            .putInt("winsSinceInterstitial", winsSinceInterstitial)
            .putLong("lastInterstitialMs", lastInterstitialMs)
            .apply()
    }

    private fun recordDailyPlay() {
        val today = LocalDate.now().toEpochDay()
        val last = prefs.getLong("lastPlayedDay", -1L)
        if (last == today) return
        streakDays = if (last == today - 1) streakDays + 1 else 1
        prefs.edit().putLong("lastPlayedDay", today).apply()
        save()
    }

    fun selectLevel(level: Int) {
        if (level in 1..highestUnlocked) { currentLevel = level; save() }
    }

    /**
     * Records a win; returns (stars, score, coin reward). Score is
     * unchanged, but coins are NOT the score anymore (2026-12-22):
     * ONLY collected board coins (+1 each) bank, only on first
     * completion; replays bank 0. Completing a level pays no
     * bonus coins (v0.3.10 user order).
     */
    fun recordComplete(
        level: Int, livesLost: Int, livesRemaining: Int, collectedCoins: Int
    ): Triple<Int, Int, Economy.WinReward> {
        val earnedStars = starsFor(livesLost)
        val score = scoreFor(level, livesRemaining)
        val reward = Economy.winReward(
            collectedCoins,
            Economy.isFirstCompletion(level, stars.keys, highestUnlocked)
        )
        winStreak = Economy.nextWinStreak(winStreak, reward.firstCompletion)
        if (winStreak > bestWinStreak) bestWinStreak = winStreak
        if (earnedStars > (stars[level] ?: 0)) stars = stars + (level to earnedStars)
        totalScore += score
        coins += reward.bankedCoins
        winsSinceInterstitial++
        highestUnlocked = maxOf(highestUnlocked, minOf(500, level + 1))
        if (level >= currentLevel) currentLevel = minOf(500, level + 1)
        save()
        return Triple(earnedStars, score, reward)
    }

    /** Pay for one hint: free hints first, then 100 coins. */
    fun chargeHint(cost: Int = Economy.HINT_COST_COINS): Economy.HintCharge {
        val charge = Economy.hintCharge(freeHints, coins, cost)
        when (charge) {
            Economy.HintCharge.FREE -> { freeHints--; save() }
            Economy.HintCharge.PAID -> { coins -= cost; save() }
            Economy.HintCharge.NOT_ENOUGH_COINS -> { /* no deduction */ }
        }
        return charge
    }

    fun addCoins(amount: Int) { if (amount > 0) { coins += amount; save() } }

    /** Game Over (hearts/timer out) resets the winning streak. */
    fun recordLoss() { winStreak = Economy.winStreakAfterLoss(); save() }

    /** Called when an interstitial actually showed: reset cadence. */
    fun markInterstitialShown() {
        winsSinceInterstitial = 0
        lastInterstitialMs = System.currentTimeMillis()
        save()
    }

    fun setSound(v: Boolean) { soundOn = v; save() }
    fun setMusic(v: Boolean) { musicOn = v; save() }
    // Moving a slider above 0 turns its toggle on; 0 mutes. Toggle off
    // still overrides a non-zero slider.
    fun updateMusicVolume(pct: Int) {
        musicVolume = AudioVolume.clampPercent(pct)
        if (musicVolume > 0) musicOn = true
        save()
    }
    fun updateSfxVolume(pct: Int) {
        sfxVolume = AudioVolume.clampPercent(pct)
        if (sfxVolume > 0) soundOn = true
        save()
    }
    fun setVibration(v: Boolean) { vibrationOn = v; save() }
    fun setDark(dark: Boolean) { themeMode = if (dark) 2 else 1; save() }
}

// ---------------------------------------------------------------- audio

private class Audio(context: Context) {
    private val appContext = context.applicationContext
    private val pool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()
    private var clickId = 0
    private var swooshId = 0
    private var daaangId = 0
    private var coinId = 0
    private var winnerId = 0
    private var gameOverId = 0
    private var hintId = 0
    private var pauseResumeId = 0
    private var levelStartId = 0
    private var music: MediaPlayer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    var soundOn = true
    var musicOn = true
    var musicVolume = AudioVolume.DEFAULT_MUSIC_PERCENT
    var sfxVolume = AudioVolume.DEFAULT_SFX_PERCENT
    // SoundPool loads async: a jingle requested before its sample is
    // ready would silently not play. Queue it and fire on load-complete
    // so win/game-over sounds trigger reliably exactly once.
    private val loadedIds = mutableSetOf<Int>()
    private val pendingPlays = mutableMapOf<Int, Pair<Float, Int>>()

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedIds += sampleId
                pendingPlays.remove(sampleId)?.let { (base, prio) -> play(sampleId, base, prio) }
            }
        }
        runCatching {
            appContext.assets.openFd("audio/click.mp3").use { clickId = pool.load(it, 1) }
            appContext.assets.openFd("audio/swipe.mp3").use { swooshId = pool.load(it, 1) }
            appContext.assets.openFd("audio/wrong.mp3").use { daaangId = pool.load(it, 1) }
            appContext.assets.openFd("audio/collectcoin.mp3").use { coinId = pool.load(it, 1) }
            appContext.assets.openFd("audio/winner.mp3").use { winnerId = pool.load(it, 1) }
            appContext.assets.openFd("audio/gameover.mp3").use { gameOverId = pool.load(it, 1) }
            appContext.assets.openFd("audio/hint.mp3").use { hintId = pool.load(it, 1) }
            appContext.assets.openFd("audio/pause_resume.mp3").use { pauseResumeId = pool.load(it, 1) }
            appContext.assets.openFd("audio/level_start.mp3").use { levelStartId = pool.load(it, 1) }
        }
    }

    private fun play(id: Int, base: Float, priority: Int) {
        if (!soundOn || id == 0) return
        if (id !in loadedIds) { pendingPlays[id] = base to priority; return }
        val v = AudioVolume.sfxGain(base, sfxVolume)
        if (v > 0f) pool.play(id, v, v, priority, 0, 1f)
    }
    /** All button clicks (user-supplied Button_Click.mp3). */
    fun click() = play(clickId, 0.7f, 1)
    /** Valid arrow click / slide-out start (user-supplied arrow_clicl.mp3). */
    fun swoosh() = play(swooshId, 0.9f, 1)
    /** Invalid/blocked arrow touch (user-supplied invalid_arrow_touch.mp3). */
    fun daaang() = play(daaangId, 1f, 2)
    /** Coin touch (user-supplied coin_touch_sound.mp3) when a sliding arrow reaches a coin. */
    fun coin() = play(coinId, 1f, 2)
    /** Level-complete celebration (user-supplied game_wiiner.mp3, 3.3s). */
    fun winner() = play(winnerId, 1f, 3)
    /** Game Over (user-supplied gameover.mp3). */
    fun gameOver() = play(gameOverId, 1f, 3)
    /** Hint used (user-supplied hint.mp3). */
    fun hint() = play(hintId, 1f, 2)
    /** Pause AND resume (user-supplied Pause__Resume.mp3). */
    fun pauseResume() = play(pauseResumeId, 0.9f, 2)
    /** Level start (user-supplied level_start.mp3). */
    fun levelStart() = play(levelStartId, 0.9f, 2)

    // ---- BGM engine (v0.3.10: continuous music) ----
    // SFX never pause the music. Winner/game-over jingles only duck
    // the volume, restored by a Handler owned by this Audio object
    // (app-root lifetime), so dismissing a dialog fast / next level /
    // restart can no longer cancel the restore — that cancelled
    // Compose delay was why music sometimes stopped for good.
    // Music pauses only for toggle-off, app background, or an ad.
    private var foreground = true
    private var adShowing = false
    private var ducked = false
    private var released = false
    private val unduck = Runnable {
        ducked = false
        applyMusicVolume()
    }
    // Watchdog: if the player died/stopped unexpectedly (error state,
    // focus loss, OEM quirk) while music should be playing, restart
    // it. Cheap 2s tick, main thread, no-op when already playing.
    private val watchdog = object : Runnable {
        override fun run() {
            if (released) return
            if (MusicPolicy.shouldPlay(musicOn, foreground, adShowing)) {
                val playing = runCatching { music?.isPlaying == true }.getOrDefault(false)
                if (!playing) startMusicInternal()
            }
            mainHandler.postDelayed(this, 2000)
        }
    }

    /** Apply music slider (+ duck state) live to the playing BGM. */
    fun applyMusicVolume() {
        val v = MusicPolicy.gain(musicVolume, ducked)
        runCatching { music?.setVolume(v, v) }
    }

    private fun createMusic(): MediaPlayer? = runCatching {
        val afd = appContext.assets.openFd("audio/bgm_cruising.mp3")
        MediaPlayer().apply {
            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            isLooping = true
            val v = MusicPolicy.gain(musicVolume, ducked)
            setVolume(v, v)
            // Error/completion (looping should prevent completion):
            // drop the broken player; watchdog recreates it.
            setOnErrorListener { mp, _, _ ->
                runCatching { mp.release() }
                if (music === mp) music = null
                true
            }
            setOnCompletionListener { mp ->
                if (MusicPolicy.shouldPlay(musicOn, foreground, adShowing)) {
                    runCatching { mp.seekTo(0); mp.start() }
                }
            }
            prepare()
        }
    }.getOrNull()

    private fun startMusicInternal() {
        if (released) return
        if (music == null) music = createMusic()
        val mp = music ?: return
        val started = runCatching {
            if (!mp.isPlaying) mp.start()
            true
        }.getOrDefault(false)
        if (!started) {
            // Player in a bad state: recreate once, watchdog retries.
            runCatching { mp.release() }
            music = createMusic()
            runCatching { music?.start() }
        }
        applyMusicVolume()
    }

    /** Reconcile actual playback with MusicPolicy. Safe to call often. */
    private var watchdogStarted = false
    fun refreshMusic() {
        if (released) return
        if (!watchdogStarted) {
            watchdogStarted = true
            mainHandler.postDelayed(watchdog, 2000)
        }
        if (MusicPolicy.shouldPlay(musicOn, foreground, adShowing)) {
            startMusicInternal()
        } else {
            runCatching { if (music?.isPlaying == true) music?.pause() }
        }
    }

    fun startMusic() = refreshMusic()

    fun setForeground(value: Boolean) {
        foreground = value
        refreshMusic()
    }

    fun setAdShowing(value: Boolean) {
        adShowing = value
        refreshMusic()
    }

    /**
     * Duck BGM volume under a jingle for [durationMs], then restore.
     * Music keeps playing throughout; restore is Handler-guaranteed
     * even if the dialog is dismissed immediately.
     */
    fun duckMusic(durationMs: Long) {
        ducked = true
        applyMusicVolume()
        mainHandler.removeCallbacks(unduck)
        mainHandler.postDelayed(unduck, durationMs)
    }

    fun release() {
        released = true
        mainHandler.removeCallbacks(unduck)
        mainHandler.removeCallbacks(watchdog)
        runCatching { music?.release() }; music = null
        runCatching { pool.release() }
    }
}

// ---------------------------------------------------------------- activity / app shell

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        InterstitialAds.init(this)
        hideSystemBars()
        setContent { ArrowMangaApp() }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    /**
     * Full-screen immersive: hide status + navigation bars throughout
     * the app. Swipe from an edge temporarily reveals them
     * (BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE), then they auto-hide.
     */
    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

private enum class Screen { SPLASH, MENU, LEVELS, GAME, SETTINGS }

@Composable
private fun ArrowMangaApp() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    val audio = remember { Audio(context) }
    val decoder = remember {
        runCatching {
            LevelDecoder(context.assets.open("levels.bin").use { it.readBytes() })
        }.getOrNull()
    }
    val systemDark = isSystemInDarkTheme()
    val dark = when (store.themeMode) { 1 -> false; 2 -> true; else -> systemDark }
    val p = palette(dark)

    var screen by remember { mutableStateOf(Screen.SPLASH) }
    var gameLevel by remember { mutableIntStateOf(store.currentLevel) }
    var dailyMode by remember { mutableStateOf(false) }
    var settingsReturn by remember { mutableStateOf(Screen.MENU) }

    // In-app update (GitHub flavor only; Update.kt does the work).
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateMsg by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableIntStateOf(-1) }
    var checkingUpdate by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun checkUpdate(manual: Boolean) {
        if (!BuildConfig.ENABLE_UPDATE_CHECK || checkingUpdate) return
        checkingUpdate = true
        scope.launch {
            when (val r = Updater.check()) {
                is Updater.CheckResult.Available -> updateInfo = r.info
                is Updater.CheckResult.UpToDate ->
                    if (manual) updateMsg = "You are on the latest version (${BuildConfig.VERSION_NAME})."
                is Updater.CheckResult.Failed -> if (manual) updateMsg = r.message
            }
            checkingUpdate = false
        }
    }

    LaunchedEffect(Unit) { checkUpdate(manual = false) }

    // Music follows the toggle + app foreground state.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, store.musicOn) {
        audio.musicOn = store.musicOn
        audio.refreshMusic()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> audio.setForeground(true)
                Lifecycle.Event.ON_PAUSE -> audio.setForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    DisposableEffect(Unit) { onDispose { audio.release() } }
    LaunchedEffect(store.soundOn, store.sfxVolume) {
        audio.soundOn = store.soundOn; audio.sfxVolume = store.sfxVolume
    }
    LaunchedEffect(store.musicVolume) {
        audio.musicVolume = store.musicVolume; audio.applyMusicVolume()
    }

    val colors = if (dark) darkColorScheme(
        primary = p.primary, background = p.bg, surface = p.surface,
        onPrimary = Color.White, onBackground = p.text, onSurface = p.text
    ) else lightColorScheme(
        primary = p.primary, background = p.bg, surface = p.surface,
        onPrimary = Color.White, onBackground = p.text, onSurface = p.text
    )
    val baseType = Typography()
    val typography = Typography(
        headlineLarge = baseType.headlineLarge.copy(fontFamily = GameFont, fontWeight = FontWeight.Bold),
        headlineMedium = baseType.headlineMedium.copy(fontFamily = GameFont, fontWeight = FontWeight.Bold),
        titleLarge = baseType.titleLarge.copy(fontFamily = GameFont, fontWeight = FontWeight.Bold, fontSize = 24.sp),
        titleMedium = baseType.titleMedium.copy(fontFamily = GameFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
        bodyLarge = baseType.bodyLarge.copy(fontFamily = GameFont, fontWeight = FontWeight.Medium, fontSize = 17.sp),
        bodyMedium = baseType.bodyMedium.copy(fontFamily = GameFont, fontWeight = FontWeight.Medium, fontSize = 15.sp),
        labelLarge = baseType.labelLarge.copy(fontFamily = GameFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    )

    MaterialTheme(colorScheme = colors, typography = typography) {
        Surface(Modifier.fillMaxSize(), color = p.bg) {
            Box(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                    .background(Brush.verticalGradient(listOf(p.bg, p.bgEnd)))
            ) {
                MangaBackground(p, Modifier.fillMaxSize())
                when (screen) {
                    Screen.SPLASH -> SplashScreen(p) { screen = Screen.MENU }
                    Screen.MENU -> MenuScreen(
                        p, store, audio,
                        dailyArrows = remember(store.dailyEpochDay, decoder) {
                            decoder?.decode(store.dailyLevel)?.arrows?.size ?: 0
                        },
                        onDaily = {
                            store.ensureDaily()
                            gameLevel = store.dailyLevel; dailyMode = true
                            screen = Screen.GAME
                        },
                        onPlay = {
                            gameLevel = store.currentLevel; dailyMode = false
                            screen = Screen.GAME
                        },
                        onLevels = { screen = Screen.LEVELS },
                        onSettings = { settingsReturn = Screen.MENU; screen = Screen.SETTINGS }
                    )
                    Screen.LEVELS -> LevelSelectScreen(
                        p, store, audio,
                        onBack = { screen = Screen.MENU },
                        onPick = { lvl ->
                            store.selectLevel(lvl); gameLevel = lvl
                            dailyMode = false; screen = Screen.GAME
                        }
                    )
                    Screen.GAME -> {
                        val level = remember(gameLevel, decoder) { decoder?.decode(gameLevel) }
                        if (level == null) {
                            Column(
                                Modifier.fillMaxSize().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("Could not load level $gameLevel.", color = p.text)
                                Spacer(Modifier.height(16.dp))
                                Button(onClick = { audio.click(); screen = Screen.MENU }) { Text("Home") }
                            }
                        } else {
                            GameScreen(
                                p, store, audio, level, daily = dailyMode,
                                onHome = { screen = Screen.MENU },
                                onNext = { next ->
                                    if (next <= 500) { gameLevel = next } else screen = Screen.MENU
                                }
                            )
                        }
                    }
                    Screen.SETTINGS -> SettingsScreen(
                        p, store, audio, dark,
                        checkingUpdate = checkingUpdate,
                        onCheckUpdate = { checkUpdate(manual = true) },
                        onBack = { screen = settingsReturn }
                    )
                }

                updateMsg?.let { msg ->
                    AlertDialog(
                        onDismissRequest = { updateMsg = null },
                        title = { Text("Update") },
                        text = { Text(msg) },
                        confirmButton = {
                            TextButton(onClick = { audio.click(); updateMsg = null }) { Text("OK") }
                        }
                    )
                }
                updateInfo?.let { info ->
                    AlertDialog(
                        onDismissRequest = { if (downloading < 0) updateInfo = null },
                        title = { Text("Update available: v${info.versionName}") },
                        text = {
                            Column {
                                if (info.features.isNotEmpty()) {
                                    Text(info.features.take(8).joinToString("\n") { "• $it" })
                                    Spacer(Modifier.height(12.dp))
                                }
                                if (downloading >= 0) {
                                    LinearProgressIndicator(
                                        progress = { downloading / 100f },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text("Downloading… $downloading%")
                                } else {
                                    Text("Installs over the current app — progress is kept.")
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                enabled = downloading < 0,
                                onClick = {
                                    audio.click()
                                    if (!Updater.canInstall(context)) {
                                        Updater.openInstallPermissionSettings(context)
                                        updateMsg =
                                            "Allow installs from ArrowManga, then tap Update again."
                                    } else {
                                        downloading = 0
                                        scope.launch {
                                            val r = Updater.download(context, info) {
                                                downloading = it
                                            }
                                            downloading = -1
                                            updateInfo = null
                                            r.onSuccess { apk ->
                                                updateMsg = Updater.install(context, apk)
                                            }.onFailure { e ->
                                                updateMsg =
                                                    "Download failed: ${e.message ?: "unknown error"}"
                                            }
                                        }
                                    }
                                }
                            ) { Text("Update") }
                        },
                        dismissButton = {
                            TextButton(
                                enabled = downloading < 0,
                                onClick = { audio.click(); updateInfo = null }
                            ) { Text("Later") }
                        }
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- shared UI bits

@Composable
private fun MangaBackground(p: Palette, modifier: Modifier = Modifier) {
    // Halftone dots + speed lines on the white manga page (own artwork).
    Canvas(modifier) {
        val dot = p.primary.copy(alpha = if (p.dark) 0.16f else 0.10f)
        val gap = 26.dp.toPx()
        var row = 0
        var y = gap / 2
        while (y < size.height) {
            var x = gap / 2 + if (row % 2 == 0) 0f else gap / 2
            while (x < size.width) {
                drawCircle(dot, radius = 2.2.dp.toPx(), center = Offset(x, y))
                x += gap
            }
            y += gap; row++
        }
        val line = p.text.copy(alpha = if (p.dark) 0.20f else 0.14f)
        val rng = Random(7)
        repeat(26) {
            val top = rng.nextBoolean()
            val x0 = rng.nextFloat() * size.width
            val len = size.height * (0.10f + rng.nextFloat() * 0.22f)
            val y0 = if (top) 0f else size.height
            val y1 = if (top) len else size.height - len
            drawLine(line, Offset(x0, y0), Offset(x0 + (rng.nextFloat() - 0.5f) * 60f, y1),
                strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun IconChip(p: Palette, glyph: String, onClick: () -> Unit) {
    Box(Modifier.size(HomeChips.HEIGHT_DP.dp)) {
        Box(Modifier.matchParentSize().padding(start = 3.dp, top = 3.dp)
            .background(p.text, RoundedCornerShape(8.dp)))
        Box(
            Modifier.matchParentSize().padding(end = 3.dp, bottom = 3.dp)
                .clip(RoundedCornerShape(8.dp)).background(p.surface)
                .border(2.5.dp, p.text, RoundedCornerShape(8.dp))
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Text(glyph, color = p.text, fontSize = 21.sp, fontWeight = FontWeight.Bold, fontFamily = GameFont)
        }
    }
}

/** Capsule status chip: coin and streak share height/radius/border/shadow. */
@Composable
private fun StatusChip(p: Palette, background: Color, modifier: Modifier = Modifier,
                       content: @Composable () -> Unit) {
    Box(modifier.height(HomeChips.HEIGHT_DP.dp)) {
        Box(Modifier.matchParentSize().offset(x = 0.dp, y = HomeChips.SHADOW_OFFSET_DP.dp)
            .background(p.text, RoundedCornerShape(999.dp)))
        Box(
            Modifier.height(HomeChips.HEIGHT_DP.dp)
                .padding(bottom = HomeChips.SHADOW_OFFSET_DP.dp)
                .clip(RoundedCornerShape(999.dp)).background(background)
                .border(HomeChips.BORDER_DP.dp, p.text, RoundedCornerShape(999.dp))
                .padding(horizontal = HomeChips.HORIZONTAL_PADDING_DP.dp),
            contentAlignment = Alignment.Center
        ) { content() }
    }
}

@Composable
private fun CoinCounter(p: Palette, coins: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(22.dp).clip(CircleShape).background(CoinGold)
                .border(2.dp, Color(0xFFD4AC0D), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("¢", color = Color(0xFF7D6608), fontSize = 12.sp,
                fontWeight = FontWeight.Black, fontFamily = GameFont)
        }
        Spacer(Modifier.width(6.dp))
        Text("$coins", color = p.text, fontSize = 17.sp, maxLines = 1,
            softWrap = false, fontWeight = FontWeight.Black, fontFamily = GameFont)
    }
}

@Composable
private fun CoinChip(p: Palette, coins: Int) {
    StatusChip(p, p.surface) { CoinCounter(p, coins) }
}

@Composable
private fun StreakChip(p: Palette, streak: Int, best: Int, modifier: Modifier = Modifier) {
    val label = HomeChips.streakLabel(streak, best)
    StatusChip(p, BlockedRed, modifier) {
        BoxWithConstraints {
            val sp = HomeChips.fontSpForWidth(label, maxWidth.value)
            Text(label, color = Color.White, fontSize = sp.sp, maxLines = 1,
                softWrap = false, fontWeight = FontWeight.Black, fontFamily = GameFont)
        }
    }
}

@Composable
private fun StarsRow(p: Palette, stars: Int, size: Int = 14) {
    Row {
        repeat(3) { i ->
            Text(
                "★",
                color = if (i < stars) CoinGold else p.heartEmpty,
                fontSize = size.sp, fontFamily = GameFont
            )
        }
    }
}

private fun difficultyLabelFor(level: Int): String = when {
    // v0.4.0 ramp tiers from Level 32 (Hard/Expert/Master/Legend).
    level >= Difficulty.RAMP_START -> Difficulty.tierLabel(level)
    levelTypeFor(level) == LevelType.GOD -> "Super Hard"
    levelTypeFor(level) == LevelType.BOSS -> "Hard"
    levelTypeFor(level) == LevelType.TUTORIAL -> "Tutorial"
    else -> "Easy"
}


// ---------------------------------------------------------------- game UI kit (v0.3.6)

/** Chunky manga button with hard offset shadow, like real casual games. */
@Composable
private fun ChunkyButton(
    p: Palette, label: String, color: Color, modifier: Modifier = Modifier,
    textColor: Color = Color.White, fontSize: Int = 18, heightDp: Int = 58, onClick: () -> Unit
) {
    Box(modifier.height(heightDp.dp)) {
        Box(Modifier.matchParentSize().offset(x = 0.dp, y = 5.dp)
            .background(p.text, RoundedCornerShape(14.dp)))
        Box(
            Modifier.matchParentSize().padding(bottom = 5.dp)
                .clip(RoundedCornerShape(14.dp)).background(color)
                .border(3.dp, p.text, RoundedCornerShape(14.dp))
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Text(label, color = textColor, fontSize = fontSize.sp, maxLines = 1,
                softWrap = false, fontWeight = FontWeight.Black, fontFamily = GameFont)
        }
    }
}

/** Big game-style ON/OFF pill toggle with animated knob. */
@Composable
private fun GameToggle(p: Palette, checked: Boolean, onChange: (Boolean) -> Unit) {
    val knob by animateFloatAsState(if (checked) 1f else 0f, tween(180), label = "knob")
    Box(
        Modifier.size(width = 74.dp, height = 40.dp).clip(RoundedCornerShape(999.dp))
            .background(if (checked) Color(0xFF22C55E) else p.heartEmpty)
            .border(3.dp, p.text, RoundedCornerShape(999.dp))
            .clickable { onChange(!checked) }
    ) {
        Text(
            if (checked) "ON" else "OFF",
            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black,
            fontFamily = GameFont,
            modifier = Modifier.align(if (checked) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 9.dp)
        )
        Box(
            Modifier.align(Alignment.CenterStart)
                .offset(x = (3 + knob * 34).dp)
                .size(30.dp).clip(CircleShape).background(Color.White)
                .border(2.5.dp, p.text, CircleShape)
        )
    }
}

/** One audio row: icon + label + toggle, volume slider under it. */
@Composable
private fun AudioControlRow(
    p: Palette, icon: String, label: String, on: Boolean, percent: Int,
    onToggle: (Boolean) -> Unit, onVolume: (Int) -> Unit, onVolumeFinished: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(p.surfaceLight.copy(alpha = if (p.dark) 0.35f else 0.45f))
            .border(2.5.dp, p.text, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 24.sp)
            Spacer(Modifier.width(10.dp))
            Text(label, color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Black,
                fontFamily = GameFont, modifier = Modifier.weight(1f))
            GameToggle(p, on, onToggle)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🔈", fontSize = 15.sp)
            Slider(
                value = percent.toFloat(),
                onValueChange = { onVolume(it.toInt()) },
                onValueChangeFinished = onVolumeFinished,
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = BlockedRed, activeTrackColor = p.primary,
                    inactiveTrackColor = p.heartEmpty
                ),
                modifier = Modifier.weight(1f)
            )
            Text("🔊", fontSize = 15.sp)
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.clip(RoundedCornerShape(999.dp)).background(p.surface)
                    .border(2.dp, p.text, RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("$percent%", color = p.text, fontSize = 13.sp,
                    fontWeight = FontWeight.Black, fontFamily = GameFont)
            }
        }
    }
}

/**
 * Shared Music + SFX controls (same persisted prefs + live apply in
 * Pause and Settings — changing one place changes both).
 */
@Composable
private fun AudioControls(p: Palette, store: Store, audio: Audio) {
    AudioControlRow(
        p, "🎵", "Music", store.musicOn, store.musicVolume,
        onToggle = { audio.click(); store.setMusic(it) },
        onVolume = { store.updateMusicVolume(it) },
        onVolumeFinished = {}
    )
    Spacer(Modifier.height(10.dp))
    AudioControlRow(
        p, "🔊", "Sound effects", store.soundOn, store.sfxVolume,
        onToggle = { if (!store.soundOn) { store.setSound(true); audio.click() }
                     else { audio.click(); store.setSound(false) } },
        onVolume = { store.updateSfxVolume(it) },
        onVolumeFinished = { audio.coin() } // preview at the new level
    )
}

/** Full-screen dim backdrop + bouncing manga card (real-game overlay). */
@Composable
private fun GameOverlayCard(
    p: Palette, accent: Color, onDismiss: (() -> Unit)?,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val enter = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            enter.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f))
        }
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f))
                .then(if (onDismiss != null) Modifier.clickable { onDismiss() } else Modifier)
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.fillMaxWidth()
                    .graphicsLayer {
                        val s = 0.6f + 0.4f * enter.value
                        scaleX = s; scaleY = s
                        alpha = enter.value.coerceIn(0f, 1f)
                    }
                    .clickable(enabled = false) {}
            ) {
                Box(Modifier.matchParentSize().offset(y = 7.dp)
                    .background(p.text, RoundedCornerShape(24.dp)))
                Column(
                    Modifier.fillMaxWidth().padding(bottom = 7.dp)
                        .clip(RoundedCornerShape(24.dp)).background(p.surface)
                        .border(3.5.dp, p.text, RoundedCornerShape(24.dp))
                ) {
                    Box(Modifier.fillMaxWidth().height(14.dp).background(accent))
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) { content() }
                }
            }
        }
    }
}

/** Animated sad emoji: drooping face, tear drops falling in a loop. */
@Composable
private fun SadEmoji(sizeDp: Int = 110) {
    val inf = rememberInfiniteTransition(label = "sad")
    val tear by inf.animateFloat(0f, 1f,
        infiniteRepeatable(tween(1400), RepeatMode.Restart), label = "tear")
    val droop by inf.animateFloat(0f, 1f,
        infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "droop")
    Canvas(
        Modifier.size(sizeDp.dp).graphicsLayer {
            rotationZ = -3f + droop * 3f
            translationY = droop * 6f
        }
    ) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Color(0xFFFFD93D), r * 0.92f, c)
        drawCircle(Color(0xFF101828), r * 0.92f, c, style = Stroke(r * 0.07f))
        // drooping brows
        val ink = Color(0xFF101828)
        drawLine(ink, Offset(c.x - r * 0.55f, c.y - r * 0.42f),
            Offset(c.x - r * 0.18f, c.y - r * 0.28f), r * 0.09f, StrokeCap.Round)
        drawLine(ink, Offset(c.x + r * 0.55f, c.y - r * 0.42f),
            Offset(c.x + r * 0.18f, c.y - r * 0.28f), r * 0.09f, StrokeCap.Round)
        // squeezed-shut eyes (arcs)
        drawArc(ink, 20f, 140f, false,
            topLeft = Offset(c.x - r * 0.52f, c.y - r * 0.22f),
            size = androidx.compose.ui.geometry.Size(r * 0.36f, r * 0.30f),
            style = Stroke(r * 0.09f, cap = StrokeCap.Round))
        drawArc(ink, 20f, 140f, false,
            topLeft = Offset(c.x + r * 0.16f, c.y - r * 0.22f),
            size = androidx.compose.ui.geometry.Size(r * 0.36f, r * 0.30f),
            style = Stroke(r * 0.09f, cap = StrokeCap.Round))
        // frown
        drawArc(ink, 200f, 140f, false,
            topLeft = Offset(c.x - r * 0.34f, c.y + r * 0.18f),
            size = androidx.compose.ui.geometry.Size(r * 0.68f, r * 0.55f),
            style = Stroke(r * 0.10f, cap = StrokeCap.Round))
        // falling tears, staggered
        for ((side, phase) in listOf(-1f to 0f, 1f to 0.5f)) {
            val t = (tear + phase) % 1f
            val tx = c.x + side * r * 0.36f
            val ty = c.y + r * 0.02f + t * r * 0.85f
            val tr = r * 0.13f * (1f - t * 0.4f)
            drawCircle(Color(0xFF38BDF8).copy(alpha = 1f - t), tr, Offset(tx, ty))
            val tri = Path().apply {
                moveTo(tx, ty - tr * 2.1f)
                lineTo(tx - tr * 0.85f, ty + tr * 0.4f)
                lineTo(tx + tr * 0.85f, ty + tr * 0.4f)
                close()
            }
            drawPath(tri, Color(0xFF38BDF8).copy(alpha = 1f - t))
        }
    }
}

/** Animated happy emoji: bouncing face, open smile, rosy cheeks. */
@Composable
private fun HappyEmoji(sizeDp: Int = 104) {
    val inf = rememberInfiniteTransition(label = "happy")
    val bounce by inf.animateFloat(0f, 1f,
        infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "bounce")
    Canvas(
        Modifier.size(sizeDp.dp).graphicsLayer {
            translationY = -bounce * 14f
            rotationZ = -4f + bounce * 8f
            val s = 1f + bounce * 0.05f; scaleX = s; scaleY = s
        }
    ) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Color(0xFFFFD93D), r * 0.92f, c)
        drawCircle(Color(0xFF101828), r * 0.92f, c, style = Stroke(r * 0.07f))
        val ink = Color(0xFF101828)
        // happy closed eyes (upside arcs)
        drawArc(ink, 180f, 180f, false,
            topLeft = Offset(c.x - r * 0.54f, c.y - r * 0.34f),
            size = androidx.compose.ui.geometry.Size(r * 0.38f, r * 0.34f),
            style = Stroke(r * 0.10f, cap = StrokeCap.Round))
        drawArc(ink, 180f, 180f, false,
            topLeft = Offset(c.x + r * 0.16f, c.y - r * 0.34f),
            size = androidx.compose.ui.geometry.Size(r * 0.38f, r * 0.34f),
            style = Stroke(r * 0.10f, cap = StrokeCap.Round))
        // open smile
        drawArc(ink, 15f, 150f, true,
            topLeft = Offset(c.x - r * 0.42f, c.y - r * 0.05f),
            size = androidx.compose.ui.geometry.Size(r * 0.84f, r * 0.72f))
        drawArc(Color(0xFFFF6B81), 40f, 100f, true,
            topLeft = Offset(c.x - r * 0.26f, c.y + r * 0.16f),
            size = androidx.compose.ui.geometry.Size(r * 0.52f, r * 0.40f))
        // rosy cheeks
        drawCircle(Color(0xFFFF8FA3).copy(alpha = 0.85f), r * 0.17f,
            Offset(c.x - r * 0.60f, c.y + r * 0.18f))
        drawCircle(Color(0xFFFF8FA3).copy(alpha = 0.85f), r * 0.17f,
            Offset(c.x + r * 0.60f, c.y + r * 0.18f))
    }
}

/** Stars popping in one by one. */
@Composable
private fun AnimatedStars(p: Palette, stars: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { i ->
            val pop = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                delay(250L + i * 260L)
                pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f))
            }
            Text(
                "★",
                color = if (i < stars) CoinGold else p.heartEmpty,
                fontSize = 52.sp, fontFamily = GameFont,
                modifier = Modifier.graphicsLayer {
                    scaleX = pop.value; scaleY = pop.value
                    rotationZ = (1f - pop.value) * -40f
                }
            )
        }
    }
}

/**
 * Fireworks + confetti celebration behind the win card. One Animatable
 * drives a single Canvas (~5 bursts x 34 particles + 60 confetti) for
 * ~2.8s — cheap, no per-particle composables.
 */
@Composable
private fun Fireworks(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(2800)) }
    val colors = listOf(
        Color(0xFFE50914), Color(0xFF1E6BFF), Color(0xFFF1C40F),
        Color(0xFF22C55E), Color(0xFFFF6B81), Color(0xFF8E24AA)
    )
    Canvas(modifier) {
        val t = progress.value
        if (t <= 0f || t >= 1f) return@Canvas
        val rng = Random(42)
        // bursts at fixed relative spots, staggered start times
        val bursts = listOf(
            Triple(0.22f, 0.24f, 0.00f), Triple(0.78f, 0.20f, 0.14f),
            Triple(0.50f, 0.14f, 0.28f), Triple(0.14f, 0.52f, 0.42f),
            Triple(0.86f, 0.50f, 0.52f)
        )
        bursts.forEachIndexed { bi, (fx, fy, start) ->
            val bt = ((t - start) / 0.45f).coerceIn(0f, 1f)
            if (bt <= 0f || bt >= 1f) return@forEachIndexed
            val center = Offset(size.width * fx, size.height * fy)
            val maxR = size.minDimension * 0.30f
            repeat(34) { i ->
                val angle = (i / 34f) * 2f * Math.PI.toFloat() +
                    (rng.nextFloat() - 0.5f) * 0.25f
                val speed = 0.55f + rng.nextFloat() * 0.45f
                val dist = maxR * speed * (1f - (1f - bt) * (1f - bt))
                val gravity = bt * bt * size.height * 0.10f
                val pos = Offset(
                    center.x + cos(angle) * dist,
                    center.y + sin(angle) * dist + gravity
                )
                val tail = Offset(
                    center.x + cos(angle) * dist * 0.82f,
                    center.y + sin(angle) * dist * 0.82f + gravity * 0.9f
                )
                drawLine(
                    colors[(bi + i) % colors.size].copy(alpha = 1f - bt),
                    tail, pos, strokeWidth = 5f, cap = StrokeCap.Round
                )
                drawCircle(
                    colors[(bi + i) % colors.size].copy(alpha = 1f - bt),
                    radius = 4.5f, center = pos
                )
            }
        }
        // confetti rain
        repeat(60) { i ->
            val x = rng.nextFloat() * size.width
            val fall = (t * 1.15f + rng.nextFloat() * 0.25f) % 1.2f
            val y = fall * size.height
            val sway = sin((t * 6f + i) ) * 18f
            drawCircle(
                colors[i % colors.size].copy(alpha = (1f - t * 0.7f).coerceIn(0f, 1f)),
                radius = 5f + rng.nextFloat() * 4f,
                center = Offset(x + sway, y)
            )
        }
    }
}

// ---------------------------------------------------------------- rewarded ad

/**
 * Real AdMob rewarded ad (owner's rewarded unit in AdConfig):
 * +100 coins granted ONLY on the reward callback. No-fill/offline/
 * closed-early grants nothing and shows a friendly message.
 */
private fun showRewardedAd(
    context: Context, audio: Audio, store: Store,
    onMessage: (String) -> Unit
) {
    val activity = context as? android.app.Activity
    if (activity == null) { onMessage("Ad unavailable right now."); return }
    RewardedAds.show(
        activity = activity,
        onAdShowing = { audio.setAdShowing(true) },
        onAdClosed = { audio.setAdShowing(false) },
        onReward = {
            store.addCoins(Economy.REWARDED_AD_COINS)
            audio.swoosh()
            onMessage("+${Economy.REWARDED_AD_COINS} coins added!")
        },
        onUnavailable = { msg -> onMessage(msg) }
    )
}

@Composable
private fun WatchAdButton(p: Palette, audio: Audio, store: Store, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var msg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(msg) { if (msg != null) { delay(3500); msg = null } }
    LaunchedEffect(Unit) { RewardedAds.preload(context) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        OutlinedButton(
            onClick = {
                audio.click()
                showRewardedAd(context, audio, store) { msg = it }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(2.5.dp, p.text),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = CoinGold)
        ) {
            Text("📺 Watch Ad  +${Economy.REWARDED_AD_COINS} coins", color = Color(0xFF1A1A1A),
                fontSize = 17.sp, fontWeight = FontWeight.Black, fontFamily = GameFont)
        }
        msg?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, color = p.textSecondary, fontSize = 13.sp,
                fontWeight = FontWeight.Bold, fontFamily = GameFont,
                textAlign = TextAlign.Center)
        }
    }
}

// ---------------------------------------------------------------- splash

@Composable
private fun SplashScreen(p: Palette, onDone: () -> Unit) {
    LaunchedEffect(Unit) { delay(1500); onDone() }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painterResource(R.drawable.logo), contentDescription = "ArrowManga logo",
                modifier = Modifier.size(170.dp).clip(RoundedCornerShape(16.dp)).border(3.dp, p.text, RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(24.dp))
            Text("ArrowManga", color = p.text, fontSize = 46.sp,
                fontWeight = FontWeight.Black, fontFamily = GameFont)
            Spacer(Modifier.height(6.dp))
            Text("Tap the arrows. Clear the board!", color = Color.White,
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = GameFont,
                modifier = Modifier.clip(RoundedCornerShape(999.dp))
                    .background(BlockedRed).border(2.5.dp, p.text, RoundedCornerShape(999.dp))
                    .padding(horizontal = 16.dp, vertical = 7.dp))
            Spacer(Modifier.height(32.dp))
            CircularProgressIndicator(color = p.primary)
        }
    }
}


/**
 * Daily Challenge card filling the home square area (v0.4.1).
 * First-try win = 100 coins, later attempt = 50, once per day.
 */
@Composable
private fun DailyChallengeCard(
    p: Palette, store: Store, audio: Audio, dailyArrows: Int,
    modifier: Modifier = Modifier, onPlay: () -> Unit
) {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) { delay(30_000); tick++; store.ensureDaily() }
    }
    val date = LocalDate.ofEpochDay(store.dailyEpochDay)
    val dateLabel = date.format(
        java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
    val now = java.time.LocalDateTime.now()
    val minsLeft = ((date.plusDays(1).atStartOfDay().toEpochSecond(java.time.ZoneOffset.UTC) -
        now.toEpochSecond(java.time.ZoneOffset.UTC)) / 60).coerceAtLeast(0)
    val countdown = if (minsLeft >= 60) "${minsLeft / 60}h ${minsLeft % 60}m"
        else "${minsLeft}m"
    @Suppress("UNUSED_EXPRESSION") tick // recompose for countdown/date roll
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Compact sizing so every line + PLAY DAILY fits the space the
        // home column actually gives the card (user screenshot v0.4.2:
        // bottom text clipped, button pushed out of the card).
        val compact = maxHeight < 230.dp
        val titleSp = if (compact) 20 else 24
        val dateSp = if (compact) 12 else 14
        val rewardSp = if (compact) 16 else 18
        val noteSp = if (compact) 12 else 13
        val padV = if (compact) 10.dp else 14.dp
        Box(Modifier.matchParentSize().offset(y = 5.dp)
            .background(p.text, RoundedCornerShape(18.dp)))
        Column(
            Modifier.fillMaxSize().padding(bottom = 5.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(
                    listOf(Color(0xFF7C3AED), Color(0xFF4338CA))))
                .border(3.dp, p.text, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = padV),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Drawn date badge with the real day (📅 emoji always
                // renders as July 17, which confused the user).
                Column(
                    Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White)
                        .border(2.dp, p.text, RoundedCornerShape(6.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(date.format(java.time.format.DateTimeFormatter.ofPattern("MMM")),
                        color = Color.White, fontSize = 9.sp, lineHeight = 11.sp,
                        fontWeight = FontWeight.Black, fontFamily = GameFont,
                        modifier = Modifier.background(BlockedRed)
                            .padding(horizontal = 7.dp, vertical = 1.dp))
                    Text("${date.dayOfMonth}", color = Color(0xFF111827),
                        fontSize = 16.sp, lineHeight = 19.sp,
                        fontWeight = FontWeight.Black, fontFamily = GameFont,
                        modifier = Modifier.padding(horizontal = 7.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text("DAILY CHALLENGE", color = Color.White, fontSize = titleSp.sp,
                    maxLines = 1, softWrap = false,
                    fontWeight = FontWeight.Black, fontFamily = GameFont)
            }
            Spacer(Modifier.height(3.dp))
            Text("$dateLabel  •  ${DailyChallenge.bandLabel(store.dailyEpochDay)}" +
                    if (dailyArrows > 0) "  •  $dailyArrows arrows" else "",
                color = Color.White.copy(alpha = 0.9f), fontSize = dateSp.sp,
                maxLines = 1, softWrap = false,
                fontWeight = FontWeight.Bold, fontFamily = GameFont)
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            if (store.dailyCompleted) {
                Text("✅ Completed!", color = Color.White,
                    fontSize = if (compact) 19.sp else 22.sp,
                    fontWeight = FontWeight.Black, fontFamily = GameFont)
                Text("You earned +${store.dailyEarned} 🪙 today" +
                        if (store.dailyReward > 0)
                            " (daily reward ${store.dailyReward})" else "",
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = if (compact) 13.sp else 15.sp,
                    maxLines = 1, softWrap = false,
                    fontWeight = FontWeight.Bold, fontFamily = GameFont)
                Spacer(Modifier.height(6.dp))
                Text("Next challenge tomorrow • in $countdown",
                    color = Color(0xFFFFE082),
                    fontSize = if (compact) 13.sp else 15.sp,
                    maxLines = 1, softWrap = false,
                    fontWeight = FontWeight.Black, fontFamily = GameFont)
            } else {
                Text("First try 100 🪙  ·  Later 50 🪙",
                    color = Color(0xFFFFE082), fontSize = rewardSp.sp,
                    maxLines = 1, softWrap = false,
                    fontWeight = FontWeight.Black, fontFamily = GameFont)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (store.dailyAttempts == 0)
                        "Win attempt 1 = 100 · Restart/quit/game over = 50"
                    else
                        "Attempts: ${store.dailyAttempts} — win now for 50 🪙",
                    color = Color.White.copy(alpha = 0.92f), fontSize = noteSp.sp,
                    maxLines = 2, textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold, fontFamily = GameFont)
                Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
                ChunkyButton(p, "▶  PLAY DAILY", BlockedRed,
                    Modifier.fillMaxWidth(), fontSize = if (compact) 17 else 19,
                    heightDp = if (compact) 48 else 54) {
                    audio.click(); onPlay()
                }
            }
        }
    }
}


// Option B (user pick 2026-12-28): isometric 3D puzzle-board header.
// Board artwork is alpha-cut (no rectangular box), gently bobbing;
// title is layered text = blue extrusion under a chunky top face.
@Composable
private fun HomeHeader3D(p: Palette, compact: Boolean) {
    val inf = rememberInfiniteTransition(label = "header3d")
    val bob by inf.animateFloat(0f, 1f,
        infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "bob")
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painterResource(R.drawable.board3d), contentDescription = null,
            modifier = Modifier.height(if (compact) 100.dp else 134.dp)
                .offset(y = ((bob - 0.5f) * 6f).dp)
        )
        Box(contentAlignment = Alignment.Center) {
            val titleSp = if (compact) 37.sp else 45.sp
            // Blue extrusion layers (deepest first), then top face.
            for (d in 6 downTo 1) {
                Text("ArrowManga",
                    color = if (d > 3) Color(0xFF0B3D99) else Color(0xFF1E6BFF),
                    fontSize = titleSp, lineHeight = titleSp,
                    fontWeight = FontWeight.Black, fontFamily = GameFont,
                    maxLines = 1, softWrap = false,
                    modifier = Modifier.offset(y = d.dp))
            }
            Text("ArrowManga",
                color = if (p.dark) Color.White else Color(0xFF0B1026),
                fontSize = titleSp, lineHeight = titleSp,
                fontWeight = FontWeight.Black, fontFamily = GameFont,
                maxLines = 1, softWrap = false)
        }
        Text("500 levels of arrow escape!", color = p.primary,
            fontSize = if (compact) 15.sp else 17.sp,
            fontWeight = FontWeight.Black, fontFamily = GameFont, maxLines = 1)
    }
}

// ---------------------------------------------------------------- main menu

@Composable
private fun MenuScreen(
    p: Palette, store: Store, audio: Audio, dailyArrows: Int,
    onDaily: () -> Unit,
    onPlay: () -> Unit, onLevels: () -> Unit, onSettings: () -> Unit
) {
    var lockedMsg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(lockedMsg) {
        if (lockedMsg != null) { delay(1800); lockedMsg = null }
    }
    val compactHome = LocalConfiguration.current.screenHeightDp < 780 ||
        LocalDensity.current.fontScale > 1.15f
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp,
            vertical = if (compactHome) 10.dp else 14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoinChip(p, store.coins)
                Spacer(Modifier.width(8.dp))
                StreakChip(p, store.winStreak, store.bestWinStreak, Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                IconChip(p, "▦") { audio.click(); onLevels() }
                Spacer(Modifier.width(8.dp))
                IconChip(p, "⚙") { audio.click(); onSettings() }
            }

            Spacer(Modifier.height(if (compactHome) 6.dp else 10.dp))
            HomeHeader3D(p, compactHome)
            Spacer(Modifier.height(if (compactHome) 10.dp else 16.dp))
            // Level timeline / slider
            val listState = rememberLazyListState(
                initialFirstVisibleItemIndex = (store.currentLevel - 3).coerceAtLeast(0)
            )
            LaunchedEffect(store.currentLevel) {
                listState.animateScrollToItem((store.currentLevel - 3).coerceAtLeast(0))
            }
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items((1..500).toList()) { lvl ->
                    val unlocked = lvl <= store.highestUnlocked
                    val selected = lvl == store.currentLevel
                    val type = levelTypeFor(lvl)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(54.dp)
                    ) {
                        Box(
                            Modifier.size(50.dp).clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        selected -> BlockedRed
                                        type == LevelType.GOD -> Color(0xFF8E24AA).copy(alpha = 0.85f)
                                        type == LevelType.BOSS -> Color(0xFFFF6D00).copy(alpha = 0.85f)
                                        else -> p.surface
                                    }
                                )
                                .border(2.5.dp, p.text, RoundedCornerShape(8.dp))
                                .alpha(if (unlocked) 1f else 0.45f)
                                .clickable {
                                    audio.click()
                                    if (unlocked) store.selectLevel(lvl)
                                    else lockedMsg = "Level $lvl is locked — finish level ${lvl - 1} first."
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (unlocked) "$lvl" else "🔒",
                                color = if (selected || type.isSpecial) Color.White else p.text,
                                fontSize = if (unlocked) 16.sp else 13.sp,
                                fontWeight = FontWeight.Black, fontFamily = GameFont
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        when {
                            type == LevelType.GOD -> Text("GOD", color = Color(0xFF8E24AA),
                                fontSize = 10.sp, fontWeight = FontWeight.Black, fontFamily = GameFont)
                            type == LevelType.BOSS -> Text("BOSS", color = Color(0xFFFF6D00),
                                fontSize = 10.sp, fontWeight = FontWeight.Black, fontFamily = GameFont)
                            (store.stars[lvl] ?: 0) > 0 ->
                                StarsRow(p, store.stars[lvl] ?: 0, size = 10)
                            else -> Text(" ", fontSize = 10.sp)
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(if (compactHome) 18.dp else 24.dp), contentAlignment = Alignment.Center) {
                lockedMsg?.let {
                    Text(it, color = BlockedRed, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, fontFamily = GameFont)
                }
            }

            Spacer(Modifier.height(if (compactHome) 4.dp else 10.dp))
            DailyChallengeCard(p, store, audio, dailyArrows, Modifier.weight(1f)) {
                onDaily()
            }
            Spacer(Modifier.height(if (compactHome) 10.dp else 14.dp))
            // Big Play button
            val type = levelTypeFor(store.currentLevel)
            Box(Modifier.fillMaxWidth().height(if (compactHome) 80.dp else 92.dp)) {
              Box(Modifier.matchParentSize().padding(start = 5.dp, top = 5.dp)
                  .background(p.text, RoundedCornerShape(12.dp)))
              Box(
                Modifier.matchParentSize().padding(end = 5.dp, bottom = 5.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when (type) {
                            LevelType.GOD -> Color(0xFF7C3AED)
                            LevelType.BOSS -> Color(0xFFFF6D00)
                            else -> BlockedRed
                        }
                    )
                    .border(3.dp, p.text, RoundedCornerShape(12.dp))
                    .clickable { audio.click(); onPlay() },
                contentAlignment = Alignment.Center
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("▶  PLAY NOW!", color = Color.White, fontSize = 30.sp,
                        fontWeight = FontWeight.Black, fontFamily = GameFont)
                    Text(
                        "Level ${store.currentLevel}" +
                            (if (type.isSpecial) " • ${type.label}" else "") +
                            " • ${difficultyLabelFor(store.currentLevel)}",
                        color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp,
                        fontWeight = FontWeight.Bold, fontFamily = GameFont
                    )
                }
              }
            }
            Spacer(Modifier.height(if (compactHome) 10.dp else 18.dp))
            Text(
                "Progress: ${store.stars.size}/500 levels cleared" +
                    if (store.streakDays > 1) "  •  ${store.streakDays}-day streak" else "",
                color = p.textSecondary, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, fontFamily = GameFont,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(12.dp))
            WatchAdButton(p, audio, store, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ---------------------------------------------------------------- level select

@Composable
private fun LevelSelectScreen(
    p: Palette, store: Store, audio: Audio,
    onBack: () -> Unit, onPick: (Int) -> Unit
) {
    BackHandler { onBack() }
    var lockedMsg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(lockedMsg) { if (lockedMsg != null) { delay(1800); lockedMsg = null } }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconChip(p, "←") { audio.click(); onBack() }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Select Level", color = p.text, fontSize = 28.sp,
                    fontWeight = FontWeight.Black, fontFamily = GameFont)
                Text("${store.stars.size}/500 cleared • ${store.coins} coins",
                    color = p.textSecondary, fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold, fontFamily = GameFont)
            }
        }
        Box(Modifier.fillMaxWidth().height(26.dp), contentAlignment = Alignment.Center) {
            lockedMsg?.let {
                Text(it, color = BlockedRed, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold, fontFamily = GameFont)
            }
        }
        val gridState = rememberLazyGridState(
            initialFirstVisibleItemIndex = ((store.currentLevel - 1) / 5 * 5 - 10).coerceAtLeast(0)
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            state = gridState,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items((1..500).toList()) { lvl ->
                val unlocked = lvl <= store.highestUnlocked
                val type = levelTypeFor(lvl)
                val stars = store.stars[lvl] ?: 0
                Column(
                    Modifier.aspectRatio(0.82f).clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                lvl == store.currentLevel -> BlockedRed
                                type == LevelType.GOD -> Color(0xFF8E24AA).copy(alpha = 0.85f)
                                type == LevelType.BOSS -> Color(0xFFFF6D00).copy(alpha = 0.85f)
                                else -> p.surface
                            }
                        )
                        .border(2.5.dp, p.text, RoundedCornerShape(8.dp))
                        .alpha(if (unlocked) 1f else 0.45f)
                        .clickable {
                            audio.click()
                            if (unlocked) onPick(lvl)
                            else lockedMsg = "Level $lvl is locked — finish level ${lvl - 1} first."
                        }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        if (unlocked) "$lvl" else "🔒",
                        color = if (lvl == store.currentLevel || type.isSpecial) Color.White else p.text,
                        fontSize = if (unlocked) 18.sp else 15.sp,
                        fontWeight = FontWeight.Black, fontFamily = GameFont
                    )
                    when {
                        type.isSpecial -> Text(
                            type.label.uppercase(), color = Color.White,
                            fontSize = 9.sp, fontWeight = FontWeight.Black, fontFamily = GameFont
                        )
                        stars > 0 -> StarsRow(p, stars, size = 11)
                        else -> Text(" ", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- settings

@Composable
private fun SettingsSection(p: Palette, title: String, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.matchParentSize().offset(y = 5.dp)
            .background(p.text, RoundedCornerShape(18.dp)))
        Column(
            Modifier.fillMaxWidth().padding(bottom = 5.dp)
                .clip(RoundedCornerShape(18.dp)).background(p.surface)
                .border(3.dp, p.text, RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Text(title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Black,
                fontFamily = GameFont)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
    Spacer(Modifier.height(18.dp))
}

@Composable
private fun SettingsToggleRow(
    p: Palette, icon: String, label: String, sub: String,
    value: Boolean, onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(p.surfaceLight.copy(alpha = if (p.dark) 0.35f else 0.45f))
            .border(2.5.dp, p.text, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, fontSize = 24.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = p.text, fontSize = 18.sp,
                fontWeight = FontWeight.Black, fontFamily = GameFont)
            Text(sub, color = p.textSecondary, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, fontFamily = GameFont)
        }
        GameToggle(p, value, onChange)
    }
}

@Composable
private fun SettingsScreen(
    p: Palette, store: Store, audio: Audio, dark: Boolean,
    checkingUpdate: Boolean, onCheckUpdate: () -> Unit, onBack: () -> Unit
) {
    BackHandler { onBack() }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconChip(p, "←") { audio.click(); onBack() }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("⚙ SETTINGS", color = p.text, fontSize = 30.sp,
                    fontWeight = FontWeight.Black, fontFamily = GameFont)
                Text("Make the game yours", color = p.textSecondary, fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold, fontFamily = GameFont)
            }
        }
        Spacer(Modifier.height(22.dp))

        SettingsSection(p, "🎧  AUDIO") {
            AudioControls(p, store, audio)
            Spacer(Modifier.height(10.dp))
            SettingsToggleRow(p, "📳", "Vibration", "Buzz on a blocked move",
                store.vibrationOn) { audio.click(); store.setVibration(it) }
        }

        SettingsSection(p, "🎨  DISPLAY") {
            SettingsToggleRow(p, "🌙", "Dark mode", "Ink navy manga theme",
                dark) { audio.click(); store.setDark(it) }
        }

        SettingsSection(p, "🔄  UPDATES") {
            if (BuildConfig.ENABLE_UPDATE_CHECK) {
                ChunkyButton(
                    p, if (checkingUpdate) "Checking…" else "Check for updates",
                    BlockedRed, Modifier.fillMaxWidth()
                ) { if (!checkingUpdate) { audio.click(); onCheckUpdate() } }
            } else {
                Text("Updates are delivered through the Play Store.",
                    color = p.textSecondary, fontFamily = GameFont,
                    fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            Text("ArrowManga v${BuildConfig.VERSION_NAME}", color = p.textSecondary,
                fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = GameFont,
                modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        Spacer(Modifier.height(12.dp))
    }
}

// ---------------------------------------------------------------- game screen

private enum class GameStatus { PLAYING, WON, GAME_OVER, DEADLOCKED }

private class GameSession(val level: Level) {
    var remaining by mutableStateOf(level.arrows.indices.toSet())
    // v0.4.0 ramp: extra blue deflectors + locked arrows (32+).
    var dots by mutableStateOf(Difficulty.dotsFor(level))
    val locks: Map<Int, Cell> = Difficulty.locksFor(level.number)
    val maxLives: Int = Difficulty.heartsFor(level.number)
    var lives by mutableIntStateOf(maxLives)
    var livesLost by mutableIntStateOf(0)
    var moves by mutableIntStateOf(0)
    var sliding by mutableStateOf<Map<Int, ExitInfo>>(emptyMap())
    val slideProgress = mutableStateMapOf<Int, Float>()
    /** Precomputed snake track per sliding arrow (v0.3.7). */
    val slideTracks = mutableMapOf<Int, SnakeTrack>()
    var blocked by mutableStateOf<Set<Int>>(emptySet())
    var hintIndex by mutableStateOf<Int?>(null)
    var status by mutableStateOf(GameStatus.PLAYING)
    var gameOverReason by mutableStateOf("")
    var paused by mutableStateOf(false)
    var timeLeft by mutableIntStateOf(Difficulty.timerSecondsFor(level.number, level.arrows.size))
    val totalTime: Int = timeLeft
    var winStars by mutableIntStateOf(0)
    var winScore by mutableIntStateOf(0)
    var winReward by mutableStateOf<Economy.WinReward?>(null)
    // Board coins collected this attempt (+1 each, once per coin).
    // Pending until the level is completed; restart/lose/quit loses
    // them (new session / never banked).
    var collectedCoinCells by mutableStateOf<Set<Cell>>(emptySet())
    // v0.4.2 arrow coins: gold badge ON selected arrows; collects
    // when that arrow exits. Every arrow exits to win, so zero
    // coins can remain at level end in any valid order.
    val coinArrows: Set<Int> = Difficulty.coinArrowsFor(level)
    var collectedCoinArrows by mutableStateOf<Set<Int>>(emptySet())
    val pendingCoins: Int
        get() = (collectedCoinCells.size + collectedCoinArrows.size) *
            Economy.BOARD_COIN_VALUE
    /** Floating "+1" progress per coin cell, 0..1. */
    val coinFloat = mutableStateMapOf<Cell, Float>()
    var recorded = false
    /** Winning streak as it was before Game Over reset it (for card). */
    var streakLost by mutableIntStateOf(0)
    /** Daily Challenge reward banked on win (100/50/0). */
    var dailyReward by mutableIntStateOf(0)
    // Coin-dot collect FX: consumed deflector coins stay visible while
    // the arrow slides to them, pulse/sparkle on contact, then fade.
    // Logic (session.dots) is consumed immediately as before, so
    // deflection/solver behavior is unchanged.
    var coinFx by mutableStateOf<Map<Cell, OrphanDot>>(emptyMap())
    val coinPulse = mutableStateMapOf<Cell, Float>()
}

/** Content-bounding-box view framing the board (shared by Board + slide). */
private fun boardViewFor(level: Level): ZoomMath.View {
    val cells = level.mask + level.arrows.flatMap { it.path } +
        level.orphanDots.map { it.cell }
    return if (cells.isEmpty() || level.mask.isEmpty()) {
        ZoomMath.viewFor(0, level.gridSize - 1, 0, level.gridSize - 1, level.gridSize)
    } else {
        ZoomMath.viewFor(
            cells.minOf { it.col }, cells.maxOf { it.col },
            cells.minOf { it.row }, cells.maxOf { it.row },
            level.gridSize
        )
    }
}

@Composable
private fun GameScreen(
    p: Palette, store: Store, audio: Audio, level: Level,
    daily: Boolean = false,
    onHome: () -> Unit, onNext: (Int) -> Unit
) {
    val context = LocalContext.current
    // Keep screen awake during gameplay.
    DisposableEffect(Unit) {
        val window = (context as? android.app.Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    var restartKey by remember(level.number) { mutableIntStateOf(0) }
    val session = remember(level.number, restartKey) { GameSession(level) }
    // Level-start SFX: once per level entry — first open, restart,
    // replay, try-again and next level all change one of these keys;
    // plain recomposition does not retrigger it.
    LaunchedEffect(level.number, restartKey) {
        // Daily: every fresh board start (enter/restart/try-again)
        // is one attempt; first-try win pays 100, later 50.
        if (daily) store.startDailyAttempt()
        audio.levelStart()
    }
    val scope = rememberCoroutineScope()
    val shake = remember(level.number, restartKey) { Animatable(1f) }

    BackHandler {
        if (session.status == GameStatus.PLAYING && !session.paused) {
            audio.pauseResume(); session.paused = true
        } else onHome()
    }

    fun vibrate() {
        if (!store.vibrationOn) return
        runCatching {
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            v?.vibrate(VibrationEffect.createOneShot(90, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    fun finishExit(index: Int) {
        session.remaining = session.remaining - index
        session.sliding = session.sliding - index
        session.slideProgress.remove(index)
        session.slideTracks.remove(index)
        when {
            session.remaining.isEmpty() -> {
                if (!session.recorded) {
                    session.recorded = true
                    if (daily) {
                        val reward = store.recordDailyWin(session.pendingCoins)
                        session.dailyReward = reward
                        session.winStars = starsFor(session.livesLost)
                        session.winScore = 0
                        session.winReward = Economy.WinReward(
                            session.pendingCoins,
                            session.pendingCoins + reward, true)
                    } else {
                        val (stars, score, reward) = store.recordComplete(
                            level.number, session.livesLost, session.lives,
                            session.pendingCoins
                        )
                        session.winStars = stars
                        session.winScore = score
                        session.winReward = reward
                    }
                }
                session.status = GameStatus.WON
            }
            session.sliding.isEmpty() &&
                GameLogic.isDeadlocked(level, session.remaining, session.dots, locks = session.locks) -> {
                session.status = GameStatus.DEADLOCKED
                vibrate()
            }
        }
    }

    fun onTapArrow(index: Int) {
        if (session.status != GameStatus.PLAYING || session.paused) return
        if (index !in session.remaining || index in session.sliding) return
        session.hintIndex = null
        session.moves++
        val outcome = GameLogic.tapOutcome(
            level, session.remaining, session.dots, index,
            sliding = session.sliding.keys, locks = session.locks
        )
        if (outcome == null) {
            // Blocked: shake red, lose one life. Only the tapped arrow.
            session.blocked = setOf(index)
            session.lives--
            session.livesLost++
            audio.daaang()
            vibrate()
            scope.launch {
                shake.snapTo(0f)
                shake.animateTo(1f, tween(420))
                session.blocked = emptySet()
            }
            if (session.lives <= 0) {
                session.gameOverReason = "Out of lives!"
                scope.launch {
                    delay(480)
                    if (session.status == GameStatus.PLAYING) {
                        session.status = GameStatus.GAME_OVER
                    }
                }
            }
            return
        }
        // Clear: consume deflector coin-dots and slide out (one arrow).
        // Logic consumes immediately (unchanged mechanics); visuals keep
        // the coin until the arrow head reaches it, then collect FX.
        audio.swoosh()
        // Arrow coin badge: this arrow is exiting, so its coin is
        // collected (sound + floating +1 at the badge) — guaranteed,
        // whatever order the player chose.
        if (index in session.coinArrows && index !in session.collectedCoinArrows) {
            session.collectedCoinArrows = session.collectedCoinArrows + index
            val badgeCell = level.arrows[index].path[
                level.arrows[index].path.size / 2]
            scope.launch {
                delay(160)
                audio.coin()
                val pulseAnim = Animatable(0f)
                pulseAnim.animateTo(1f, tween(750)) {
                    session.coinFloat[badgeCell] = value
                }
                session.coinFloat.remove(badgeCell)
            }
        }
        val consumed = outcome.flatMap { it.second.consumed }.toSet()
        if (consumed.isNotEmpty()) {
            session.coinFx = session.coinFx +
                consumed.mapNotNull { c ->
                    session.dots[c]?.takeIf { it.collectible }?.let { c to it }
                }
            session.dots = session.dots - consumed
        }
        session.sliding = session.sliding + outcome.toMap()
        for ((idx, info) in outcome) {
            session.slideProgress[idx] = 0f
            // True snake slide (v0.3.7): precompute the filleted,
            // arc-length-parameterised track ONCE; the body is a
            // fixed-length ribbon flowing along it (tail follows the
            // head's exact path through bends) until the tail clears
            // the frame; only then is it removed (finishExit).
            // Locked 2026-12-20: tap must visibly slide out, never
            // disappear instantly. User 2026-12-22: must flow
            // "salalala sarp jastae" — constant flow speed after a
            // gentle 15% ease-in, no whip acceleration.
            // Cap travel at the visible frame edge: route runs to the
            // grid edge, frame clips at the content view — uncapped,
            // the arrow vanished then slid invisibly ~0.5s (Level 22
            // video 2026-12-25), delaying count/win.
            val track = SnakeTrack.forExit(
                level.arrows[idx], info.route, boardViewFor(level)
            )
            session.slideTracks[idx] = track
            val duration = SnakeTiming.durationMs(track.totalTravel)
            // Coin collect: when the head reaches each consumed coin
            // cell on its route, play collect sound + pulse once.
            for (cell in info.consumed) {
                val routeIdx = info.route.indexOf(cell)
                if (routeIdx < 0) continue
                // Spine vertex of this route cell: body vertices
                // 0..pathSize-1, then route cells follow.
                val contactTravel = track.travelToVertex(
                    level.arrows[idx].path.size + routeIdx
                )
                val targetProgress =
                    (contactTravel / track.totalTravel).coerceIn(0f, 1f)
                val contactMs = (duration *
                    SnakeTiming.timeFractionForProgress(targetProgress)).toLong()
                scope.launch {
                    delay(contactMs)
                    if (cell !in session.coinFx) return@launch
                    audio.coin()
                    // +1 coin, once per coin per attempt.
                    if (cell !in session.collectedCoinCells) {
                        session.collectedCoinCells =
                            session.collectedCoinCells + cell
                    }
                    val pulseAnim = Animatable(0f)
                    pulseAnim.animateTo(1f, tween(750)) {
                        session.coinPulse[cell] = (value / 0.6f).coerceAtMost(1f)
                        session.coinFloat[cell] = value
                    }
                    session.coinFx = session.coinFx - cell
                    session.coinPulse.remove(cell)
                    session.coinFloat.remove(cell)
                }
            }
            scope.launch {
                // Frame-synced driver: progress is a pure function of
                // elapsed frame time, so motion is continuous at
                // 60/120Hz with no discrete steps or easing jerk.
                val startNanos = withFrameNanos { it }
                while (true) {
                    val frameNanos = withFrameNanos { it }
                    val elapsedMs = (frameNanos - startNanos) / 1_000_000f
                    val t = (elapsedMs / duration).coerceIn(0f, 1f)
                    session.slideProgress[idx] = SnakeTiming.progress(t)
                    if (t >= 1f) break
                }
                finishExit(idx)
            }
        }
    }

    var showNotEnoughCoins by remember(level.number, restartKey) { mutableStateOf(false) }
    var showRewardAd by remember(level.number, restartKey) { mutableStateOf(false) }

    fun useHint() {
        if (session.status != GameStatus.PLAYING || session.paused) return
        val hintCost = Difficulty.hintCostFor(level.number)
        if (hintCost < 0) { audio.daaang(); return } // God: no hint
        // Re-tap while a hint is already highlighted: no double charge.
        if (session.hintIndex != null) return
        val target = GameLogic.hint(
            level, session.remaining, session.dots,
            sliding = session.sliding.keys, locks = session.locks
        ) ?: return // no movable arrow: never charge
        when (store.chargeHint(hintCost)) {
            Economy.HintCharge.NOT_ENOUGH_COINS -> {
                audio.daaang()
                showNotEnoughCoins = true
            }
            else -> {
                audio.hint()
                session.hintIndex = target
            }
        }
    }
    LaunchedEffect(session.hintIndex) {
        if (session.hintIndex != null) { delay(2600); session.hintIndex = null }
    }

    // Countdown for timed Boss/God levels.
    LaunchedEffect(session, session.status, session.paused) {
        while (session.status == GameStatus.PLAYING && !session.paused &&
            session.totalTime > 0 && session.timeLeft > 0
        ) {
            delay(1000)
            if (session.status != GameStatus.PLAYING || session.paused) break
            session.timeLeft--
            if (session.timeLeft <= 0 &&
                !(session.sliding.isNotEmpty() &&
                    session.remaining.all { it in session.sliding })
            ) {
                session.gameOverReason = "Time's up!"
                session.status = GameStatus.GAME_OVER
                vibrate()
            }
        }
    }

    // Win / game-over jingles overlay the BGM: music keeps playing,
    // volume ducks briefly and is restored by Audio's own Handler
    // (v0.3.10 — the old pause + delay-resume here was cancelled by
    // leaving the dialog fast, stopping music for good).
    LaunchedEffect(session.status) {
        when (session.status) {
            GameStatus.WON -> {
                audio.duckMusic(3400); audio.winner()
            }
            GameStatus.GAME_OVER -> {
                if (!daily) {
                    session.streakLost = store.winStreak
                    store.recordLoss()
                }
                audio.duckMusic(1300); audio.gameOver()
            }
            else -> {}
        }
    }

    val type = level.type
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        // HUD
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconChip(p, "←") { audio.click(); onHome() }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (daily) "📅 Daily Challenge"
                    else "Level ${level.number}" + if (type.isSpecial) "  •  ${type.label}" else "",
                    color = p.text, fontSize = 19.sp, maxLines = 1, softWrap = false,
                    fontWeight = FontWeight.Black, fontFamily = GameFont
                )
                // v0.3.4: level name duplicated the title ("Level 17 • God"
                // + "God 17 • Legend • 67 arrows left") and ran under the
                // coin pill, truncating. Short subtitle always fits.
                Text(
                    if (daily)
                        "${DailyChallenge.bandLabel(store.dailyEpochDay)} • attempt ${store.dailyAttempts} • " +
                            if (store.dailyAttempts <= 1) "win = 100 🪙" else "win = 50 🪙"
                    else
                        "${difficultyLabelFor(level.number)} • ${session.remaining.size - session.sliding.size} arrows left",
                    color = p.textSecondary, fontSize = 12.sp, maxLines = 1, softWrap = false,
                    fontWeight = FontWeight.SemiBold, fontFamily = GameFont
                )
            }
            CoinChip(p, store.coins + if (session.recorded) 0 else session.pendingCoins)
            Spacer(Modifier.width(10.dp))
            IconChip(p, "❚❚") {
                if (session.status == GameStatus.PLAYING) {
                    audio.pauseResume(); session.paused = true
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                repeat(session.maxLives) { i ->
                    Text(
                        if (i < session.lives) "♥" else "♡",
                        color = if (i < session.lives) BlockedRed else p.heartEmpty,
                        fontSize = 24.sp, fontFamily = GameFont
                    )
                }
            }
            if (session.totalTime > 0) {
                val t = session.timeLeft.coerceAtLeast(0)
                Text(
                    "⏱ %d:%02d".format(t / 60, t % 60),
                    color = if (t <= 10) BlockedRed else p.text,
                    fontSize = 18.sp, fontWeight = FontWeight.Black, fontFamily = GameFont
                )
            } else if (type.isSpecial) {
                Text(
                    type.label.uppercase(),
                    color = if (type == LevelType.GOD) Color(0xFF8E24AA) else Color(0xFFFF6D00),
                    fontSize = 15.sp, fontWeight = FontWeight.Black, fontFamily = GameFont
                )
            }
            Text(
                "Moves ${session.moves}", color = p.textSecondary, fontSize = 13.sp,
                fontWeight = FontWeight.Bold, fontFamily = GameFont
            )
        }
        if (level.number <= 3) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Tap an arrow whose path to the edge is clear. Blocked taps cost a life!",
                color = p.textSecondary, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, fontFamily = GameFont,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
        }
        if (session.status == GameStatus.DEADLOCKED) {
            Spacer(Modifier.height(6.dp))
            Text(
                "No moves left — every arrow is blocked. Restart to try again.",
                color = BlockedRed, fontSize = 13.sp,
                fontWeight = FontWeight.Bold, fontFamily = GameFont,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
        }

        // Board
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Board(
                p = p, level = level, session = session, audio = audio,
                shakePhase = shake.value,
                restartKey = restartKey,
                onTapArrow = ::onTapArrow
            )
        }
        // Legend (v0.4.2): coins ride on arrows and collect when
        // the arrow exits; blue discs only turn arrows. Shown on
        // every level so the badge is never a mystery.
        Row(
            Modifier.align(Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            LegendCoin(deflector = false)
            Text(
                " on arrow = +${Economy.BOARD_COIN_VALUE} on exit   ",
                color = p.textSecondary, fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold, fontFamily = GameFont,
                maxLines = 1, softWrap = false
            )
            if (session.dots.values.any { it.deflectTo != null }) {
                LegendCoin(deflector = true)
                Text(
                    if (session.locks.isNotEmpty())
                        " turns arrow  •  🔒 unlock with 🔑"
                    else " turns arrow",
                    color = p.textSecondary, fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold, fontFamily = GameFont,
                    maxLines = 1, softWrap = false
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = ::useHint, modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(2.5.dp, p.text),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = p.surface)
            ) {
                Text(
                    when {
                        Difficulty.hintCostFor(level.number) < 0 -> "🚫 NO HINT — GOD"
                        store.freeHints > 0 -> "💡 HINT x${store.freeHints} FREE"
                        else -> "💡 HINT ${Difficulty.hintCostFor(level.number)} coin"
                    },
                    color = p.text, fontSize = 15.sp, maxLines = 1, softWrap = false,
                    fontWeight = FontWeight.Bold, fontFamily = GameFont)
            }
            OutlinedButton(
                onClick = { audio.click(); restartKey++ },
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(2.5.dp, p.text),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = p.surface)
            ) {
                Text("↻ Restart", color = p.text, fontSize = 16.sp, maxLines = 1, softWrap = false,
                    fontWeight = FontWeight.Bold, fontFamily = GameFont)
            }
        }
        Spacer(Modifier.height(6.dp))
    }

    // Dialogs
    if (showNotEnoughCoins) {
        AlertDialog(
            containerColor = p.surface, shape = RoundedCornerShape(12.dp),
            onDismissRequest = { showNotEnoughCoins = false },
            title = { Text("🪙 Not enough coins", fontFamily = GameFont, fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "A hint costs ${Difficulty.hintCostFor(level.number)} coins. You have ${store.coins} coins.\n" +
                        "Coins ride on arrows — exit a coin arrow to collect (+${Economy.BOARD_COIN_VALUE} each), " +
                        "or watch an ad for +${Economy.REWARDED_AD_COINS} coins.\n" +
                        "Blue arrow discs turn a sliding arrow in the disc's direction.",
                    fontFamily = GameFont
                )
            },
            confirmButton = {
                Button(
                    onClick = { audio.click(); showNotEnoughCoins = false; showRewardAd = true },
                    colors = ButtonDefaults.buttonColors(containerColor = BlockedRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("📺 Watch Ad +${Economy.REWARDED_AD_COINS}", fontFamily = GameFont, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { audio.click(); showNotEnoughCoins = false }) {
                    Text("Close", fontFamily = GameFont)
                }
            }
        )
    }
    var rewardAdMsg by remember(level.number, restartKey) { mutableStateOf<String?>(null) }
    LaunchedEffect(showRewardAd) {
        if (showRewardAd) {
            showRewardAd = false
            showRewardedAd(context, audio, store) { rewardAdMsg = it }
        }
    }
    rewardAdMsg?.let { msg ->
        AlertDialog(
            containerColor = p.surface, shape = RoundedCornerShape(12.dp),
            onDismissRequest = { rewardAdMsg = null },
            title = { Text("📺 Watch Ad", fontFamily = GameFont, fontWeight = FontWeight.Black) },
            text = { Text(msg, fontFamily = GameFont) },
            confirmButton = {
                Button(onClick = { audio.click(); rewardAdMsg = null },
                    colors = ButtonDefaults.buttonColors(containerColor = BlockedRed),
                    shape = RoundedCornerShape(10.dp)) {
                    Text("OK", fontFamily = GameFont, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
    if (session.paused && session.status == GameStatus.PLAYING) {
        GameOverlayCard(p, p.primary,
            onDismiss = { audio.pauseResume(); session.paused = false }) {
            Text("⏸ PAUSED", color = p.text, fontSize = 34.sp,
                fontWeight = FontWeight.Black, fontFamily = GameFont)
            Text("Level ${level.number} • ${session.remaining.size - session.sliding.size} arrows left • Moves ${session.moves}",
                color = p.textSecondary, fontSize = 14.sp,
                fontWeight = FontWeight.Bold, fontFamily = GameFont)
            Spacer(Modifier.height(16.dp))
            AudioControls(p, store, audio)
            Spacer(Modifier.height(16.dp))
            ChunkyButton(p, "▶  RESUME", Color(0xFF22C55E), Modifier.fillMaxWidth()) {
                audio.pauseResume(); session.paused = false
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChunkyButton(p, "↻ Restart", p.primary, Modifier.weight(1f), fontSize = 16) {
                    audio.click(); session.paused = false; restartKey++
                }
                ChunkyButton(p, "⌂ Home", BlockedRed, Modifier.weight(1f), fontSize = 16) {
                    audio.click(); onHome()
                }
            }
        }
    }
    if (session.status == GameStatus.WON) {
        // Natural break: interstitial at most every 4 wins (policy-safe),
        // shown when leaving the win dialog; navigation proceeds after.
        fun leaveWin(action: () -> Unit) {
            val activity = context as? android.app.Activity
            if (activity == null) { action(); return }
            val shown = InterstitialAds.maybeShow(
                activity = activity,
                winsSinceLastAd = store.winsSinceInterstitial,
                lastShownMs = store.lastInterstitialMs,
                onAdShowing = { audio.setAdShowing(true) },
                onAdClosed = { audio.setAdShowing(false) },
                proceed = action
            )
            if (shown) store.markInterstitialShown()
        }
        Box(Modifier.fillMaxSize()) {
            Fireworks(Modifier.fillMaxSize())
            GameOverlayCard(p, Color(0xFF22C55E), onDismiss = null) {
                HappyEmoji()
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        daily -> "📅 DAILY COMPLETE!"
                        level.number >= 500 -> "🏆 ALL 500 LEVELS!"
                        else -> "LEVEL COMPLETE!"
                    },
                    color = p.text, fontSize = 32.sp, textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Black, fontFamily = GameFont
                )
                AnimatedStars(p, session.winStars)
                Spacer(Modifier.height(8.dp))
                if (daily) {
                    Text(
                        if (session.dailyReward >= DailyChallenge.FIRST_TRY_REWARD)
                            "🎉 First try! Daily reward +${session.dailyReward} 🪙"
                        else "Daily reward +${session.dailyReward} 🪙",
                        color = p.text, fontFamily = GameFont,
                        fontWeight = FontWeight.Black, fontSize = 18.sp)
                } else Text("Score +${session.winScore}", color = p.text,
                    fontFamily = GameFont, fontWeight = FontWeight.Black, fontSize = 18.sp)
                session.winReward?.let { r ->
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(CoinGold.copy(alpha = 0.22f))
                            .border(2.5.dp, p.text, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (r.firstCompletion) {
                            Text("🪙 Coins collected  +${r.collectedCoins}",
                                color = p.text, fontFamily = GameFont,
                                fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("TOTAL  +${r.bankedCoins} coins",
                                color = p.text, fontFamily = GameFont,
                                fontWeight = FontWeight.Black, fontSize = 19.sp)
                        } else {
                            Text("🪙 Coins collected ${r.collectedCoins}",
                                color = p.text, fontFamily = GameFont,
                                fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Replay — coins already earned",
                                color = p.textSecondary, fontFamily = GameFont,
                                fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
                if (store.winStreak > 0) {
                    Spacer(Modifier.height(10.dp))
                    StatusChip(p, BlockedRed) {
                        Text("🔥 Winning streak x${store.winStreak}", color = Color.White,
                            maxLines = 1, softWrap = false,
                            fontFamily = GameFont, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Moves ${session.moves} • Lives left ${session.lives}",
                    fontFamily = GameFont, color = p.textSecondary,
                    fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                if (daily) {
                    ChunkyButton(p, "⌂  HOME", Color(0xFF22C55E),
                        Modifier.fillMaxWidth(), fontSize = 20) {
                        audio.click(); leaveWin { onHome() }
                    }
                } else if (level.number < 500) {
                    ChunkyButton(p, "NEXT LEVEL  ▶", Color(0xFF22C55E),
                        Modifier.fillMaxWidth(), fontSize = 20) {
                        audio.click(); leaveWin { onNext(level.number + 1) }
                    }
                } else {
                    ChunkyButton(p, "⌂  HOME", Color(0xFF22C55E),
                        Modifier.fillMaxWidth(), fontSize = 20) {
                        audio.click(); leaveWin { onHome() }
                    }
                }
                if (!daily) {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChunkyButton(p, "↻ Replay", p.primary, Modifier.weight(1f), fontSize = 16) {
                        audio.click(); leaveWin { restartKey++ }
                    }
                    if (level.number < 500) {
                        ChunkyButton(p, "⌂ Home", BlockedRed, Modifier.weight(1f), fontSize = 16) {
                            audio.click(); leaveWin { onHome() }
                        }
                    }
                }
                }
            }
        }
    }
    if (session.status == GameStatus.GAME_OVER) {
        GameOverlayCard(p, BlockedRed, onDismiss = null) {
            SadEmoji()
            Spacer(Modifier.height(2.dp))
            Text("GAME OVER", color = BlockedRed, fontSize = 40.sp,
                fontWeight = FontWeight.Black, fontFamily = GameFont)
            Text(session.gameOverReason, color = p.text, fontSize = 18.sp,
                fontWeight = FontWeight.Black, fontFamily = GameFont)
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(p.surfaceLight.copy(alpha = if (p.dark) 0.35f else 0.45f))
                    .border(2.5.dp, p.text, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(if (daily) "📅 Daily attempt ${store.dailyAttempts} — win next try for 50 🪙"
                        else "Level ${level.number} reached", color = p.text,
                    fontFamily = GameFont, fontWeight = FontWeight.Black, fontSize = 17.sp)
                Text("${session.remaining.size - session.sliding.size} arrows were left • Moves ${session.moves}",
                    color = p.textSecondary, fontFamily = GameFont,
                    fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (session.streakLost > 0) {
                    Text("💔 Winning streak x${session.streakLost} lost",
                        color = BlockedRed, fontFamily = GameFont,
                        fontWeight = FontWeight.Black, fontSize = 15.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Don't give up — you can do it! 💪", color = p.textSecondary,
                fontFamily = GameFont, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(16.dp))
            ChunkyButton(p, "↻  TRY AGAIN", BlockedRed,
                Modifier.fillMaxWidth(), fontSize = 20) {
                audio.click(); restartKey++
            }
            Spacer(Modifier.height(12.dp))
            ChunkyButton(p, "⌂  HOME", p.primary, Modifier.fillMaxWidth(), fontSize = 17) {
                audio.click(); onHome()
            }
        }
    }
    var deadlockDismissed by remember(level.number, restartKey) { mutableStateOf(false) }
    if (session.status == GameStatus.DEADLOCKED && !deadlockDismissed) {
        AlertDialog(
            containerColor = p.surface, shape = RoundedCornerShape(12.dp),
            onDismissRequest = { deadlockDismissed = true },
            title = { Text("🧩 Deadlock!", fontFamily = GameFont, fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "Every remaining arrow is blocked. Restart the level and " +
                        "try a different order.",
                    fontFamily = GameFont
                )
            },
            confirmButton = {
                Button(onClick = { audio.click(); restartKey++ }) {
                    Text("↻ Restart", fontFamily = GameFont, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { audio.click(); deadlockDismissed = true }) {
                        Text("Look at board", fontFamily = GameFont)
                    }
                    TextButton(onClick = { audio.click(); onHome() }) {
                        Text("Home", fontFamily = GameFont)
                    }
                }
            }
        )
    }
}

// ---------------------------------------------------------------- board canvas

/** Legend icons matching the board coins exactly (v0.3.9). */
@Composable
private fun LegendCoin(deflector: Boolean) {
    Canvas(Modifier.size(18.dp)) {
        val c = center
        val r = size.minDimension / 2f
        if (deflector) {
            // v0.4.2: blue disc only — not a coin, no gold ring.
            drawCircle(DeflectorBlue, r, c)
            drawCircle(DeflectorBlueDark, r, c, style = Stroke(width = r * 0.10f))
            // Thick white up-arrow, same proportions as the board.
            drawLine(
                Color.White, c + Offset(0f, r * 0.42f), c + Offset(0f, -r * 0.18f),
                strokeWidth = r * 0.34f, cap = StrokeCap.Round
            )
            drawPath(
                Path().apply {
                    moveTo(c.x, c.y - r * 0.62f)
                    lineTo(c.x + r * 0.40f, c.y - r * 0.10f)
                    lineTo(c.x - r * 0.40f, c.y - r * 0.10f)
                    close()
                },
                Color.White
            )
        } else {
            drawCircle(Color(0xFFF6C90E), r, c)
            drawCircle(Color(0xFFB8860B), r, c, style = Stroke(width = r * 0.16f))
            drawCircle(
                Color(0xFFFFE082), r * 0.68f, c,
                style = Stroke(width = r * 0.14f)
            )
            drawCircle(Color(0xFFB8860B), r * 0.22f, c)
        }
    }
}

@Composable
private fun Board(
    p: Palette, level: Level, session: GameSession, audio: Audio,
    shakePhase: Float, restartKey: Int,
    onTapArrow: (Int) -> Unit
) {
    var scale by remember(level.number, restartKey) { mutableFloatStateOf(1f) }
    var offset by remember(level.number, restartKey) { mutableStateOf(Offset.Zero) }
    var boardW by remember(level.number, restartKey) { mutableFloatStateOf(0f) }
    var boardH by remember(level.number, restartKey) { mutableFloatStateOf(0f) }
    val boardScope = rememberCoroutineScope()
    var snapJob by remember(level.number, restartKey) {
        mutableStateOf<kotlinx.coroutines.Job?>(null)
    }
    // Animated snap back to exactly 1x / zero offset (v0.3.4: pinch-out
    // used to stop at e.g. 1.03x, leaving the board slightly zoomed and
    // the Reset zoom button stuck on screen).
    fun snapToNormal() {
        if (snapJob?.isActive == true) return
        val fromScale = scale
        val fromOffset = offset
        snapJob = boardScope.launch {
            val anim = Animatable(0f)
            anim.animateTo(1f, tween(180)) {
                scale = fromScale + (1f - fromScale) * value
                offset = fromOffset * (1f - value)
            }
            scale = 1f
            offset = Offset.Zero
        }
    }
    // Focal-point pinch, pan clamped to board edges, offset forced to
    // zero at 1x so taps/drags can never shift the board.
    fun applyGesture(centroid: Offset, pan: Offset, zoom: Float) {
        if (boardW <= 0f || boardH <= 0f) return
        if (zoom > 1f) snapJob?.cancel() // pinching back in wins
        if (snapJob?.isActive == true) return // snap animation owns scale
        // At 1x, a one-finger drag must not pan (it ate arrow taps and
        // shifted the board in the user video); only pinch zoom starts.
        val effectivePan = if (scale > 1.001f || zoom != 1f) pan else Offset.Zero
        val (newScale, newOffset) = ZoomMath.applyTransform(
            scale, ZoomMath.Vec(offset.x, offset.y), boardW, boardH,
            ZoomMath.Vec(centroid.x, centroid.y),
            ZoomMath.Vec(effectivePan.x, effectivePan.y), zoom
        )
        scale = newScale
        offset = Offset(newOffset.x, newOffset.y)
        // Pinching out near 1x: settle exactly at 1x.
        if (zoom < 1f && ZoomMath.settledScale(newScale) == 1f && newScale > 1f) {
            snapToNormal()
        }
    }
    // v0.3.4 board sizing: frame the level's content bounding box
    // (mask + arrows + coin dots) instead of the whole grid, so
    // God/Boss silhouettes fill the frame width with no empty bands.
    val view = remember(level.number) { boardViewFor(level) }
    // Static arrow ribbons precomputed once per level from the same
    // snake track used for sliding, so the first slide frame matches
    // the resting shape exactly and the per-frame draw does no path
    // rebuilding on dense boards (v0.3.7).
    val staticBodies = remember(level.number) {
        level.arrows.associate { arrow ->
            val track = SnakeTrack.forStatic(arrow)
            arrow.index to (track.bodyPoints(0f) to track.headTangent(0f))
        }
    }
    val maskCells = remember(level.number) {
        if (level.mask.isEmpty()) {
            (0 until level.gridSize).flatMap { r ->
                (0 until level.gridSize).map { c -> Cell(r, c) }
            }
        } else level.mask.toList()
    }
    val pulse = rememberInfiniteTransition(label = "hint")
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.25f, targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
        label = "hintAlpha"
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Frame sized to the content view aspect, filling the available
        // width (or height when that binds) — no tall empty bands, and
        // strictly clipped so zoomed arrows/coins never spill over
        // HUD or buttons.
        val frame = ZoomMath.frameSize(maxWidth.value, maxHeight.value, view)
        val frameW = frame.x.dp
        val frameH = frame.y.dp
        Box(
            Modifier.size(frameW, frameH).align(Alignment.Center)
                .clip(RoundedCornerShape(12.dp))
                .background(p.surface, RoundedCornerShape(12.dp))
                .clipToBounds()
                .onSizeChanged {
                    boardW = it.width.toFloat()
                    boardH = it.height.toFloat()
                }
                .pointerInput(level.number, restartKey) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        applyGesture(centroid, pan, zoom)
                    }
                }
                .pointerInput(level.number, restartKey) {
                    detectTapGestures { tap ->
                        val point = ZoomMath.screenToBoard(
                            ZoomMath.Vec(tap.x, tap.y), scale,
                            ZoomMath.Vec(offset.x, offset.y),
                            size.width.toFloat(), size.height.toFloat()
                        )
                        val frac = ZoomMath.boardToCell(
                            point, size.width.toFloat(), size.height.toFloat(), view
                        )
                        // v0.3.4 hit-test: distance to the arrow's drawn
                        // polyline (segments between cell centers), so
                        // the arrow actually touched is selected even
                        // on dense God boards. Sliding arrows count for
                        // picking: tapping one being exited must not
                        // select (and penalize) a neighbor behind it.
                        var best: Int? = null
                        var bestDist = ZoomMath.HIT_RADIUS_CELLS
                        for (idx in session.remaining) {
                            val path = level.arrows[idx].path
                            for (i in path.indices) {
                                val a = ZoomMath.Vec(
                                    path[i].col + 0.5f, path[i].row + 0.5f
                                )
                                val b = if (i + 1 < path.size) ZoomMath.Vec(
                                    path[i + 1].col + 0.5f, path[i + 1].row + 0.5f
                                ) else a
                                val d = ZoomMath.distanceToSegment(frac, a, b)
                                if (d < bestDist) { bestDist = d; best = idx }
                            }
                        }
                        val picked = best
                        if (picked != null && picked !in session.sliding) {
                            onTapArrow(picked)
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                // v0.3.5: zoom/pan applied INSIDE the canvas with the
                // clip rect set in frame coordinates FIRST, so board
                // content can never draw outside the frame border at
                // any zoom (the old graphicsLayer transform could
                // spill past the parent clip). Sliding arrows clip
                // at the frame edge.
                withTransform({
                    clipRect(0f, 0f, size.width, size.height)
                    translate(offset.x, offset.y)
                    scale(scale, scale, Offset(size.width / 2f, size.height / 2f))
                }) {
                // Content view + inset so edge coins/arrows fit fully
                // inside the frame.
                val cellPx = ZoomMath.cellPx(size.width, size.height, view)
                val originX = ZoomMath.originXPx(size.width, size.height, view)
                val originY = ZoomMath.originYPx(size.width, size.height, view)
                fun centerOf(cell: Cell) = Offset(
                    originX + (cell.col + 0.5f) * cellPx,
                    originY + (cell.row + 0.5f) * cellPx
                )

                // Mask silhouette dots (precomputed per level).
                for (cell in maskCells) {
                    drawCircle(
                        p.primary.copy(alpha = if (p.dark) 0.30f else 0.18f),
                        radius = cellPx * 0.075f, center = centerOf(cell)
                    )
                }

                // Board dots (v0.4.2): scattered plain coins are
                // GONE (user: coins were left on the board at level
                // end). Only blue deflector discs (thick WHITE
                // direction arrow, pulsing glow, NOT coins) and key
                // coins remain; collectible coins ride on arrows
                // (badge drawn with the arrow below).
                for ((cell, dot) in session.dots + session.coinFx) {
                    val c = centerOf(cell)
                    val dir = dot.deflectTo
                    val collectPulse = session.coinPulse[cell] ?: 0f
                    val scaleFx = 1f + collectPulse * 0.55f
                    val alphaFx = 1f - collectPulse * 0.85f
                    if (dir != null) {
                        val r = cellPx * (if (dot.collectible) 0.37f else 0.30f) * scaleFx
                        if (collectPulse == 0f) {
                            // Pulsing glow ring (reuses the hint pulse).
                            drawCircle(
                                DeflectorBlue.copy(
                                    alpha = 0.18f + pulseAlpha * 0.30f
                                ),
                                r * (1.06f + pulseAlpha * 0.10f), c,
                                style = Stroke(width = cellPx * 0.055f)
                            )
                        }
                        // Gold outer ring only on a key coin that
                        // sits on a deflector cell (collectible);
                        // plain deflectors have no ring, not coins.
                        if (dot.collectible) {
                            drawCircle(Color(0xFFF6C90E).copy(alpha = alphaFx), r, c)
                            drawCircle(
                                Color(0xFFB8860B).copy(alpha = alphaFx), r, c,
                                style = Stroke(width = cellPx * 0.06f)
                            )
                        }
                        // Blue disc.
                        val discR = if (dot.collectible) r * 0.78f else r
                        drawCircle(
                            DeflectorBlue.copy(alpha = alphaFx), discR, c
                        )
                        drawCircle(
                            DeflectorBlueDark.copy(alpha = alphaFx), discR, c,
                            style = Stroke(width = cellPx * 0.04f)
                        )
                        // Thick white direction arrow, readable at
                        // Level-22 cell size (~17px cells on phone).
                        val v = Offset(dir.dc.toFloat(), dir.dr.toFloat())
                        val perp = Offset(-v.y, v.x)
                        drawLine(
                            Color.White.copy(alpha = alphaFx),
                            c - v * r * 0.42f, c + v * r * 0.18f,
                            strokeWidth = r * 0.34f, cap = StrokeCap.Round
                        )
                        val tip = c + v * r * 0.62f
                        val base = c + v * r * 0.10f
                        drawPath(
                            Path().apply {
                                moveTo(tip.x, tip.y)
                                lineTo(
                                    base.x + perp.x * r * 0.40f,
                                    base.y + perp.y * r * 0.40f
                                )
                                lineTo(
                                    base.x - perp.x * r * 0.40f,
                                    base.y - perp.y * r * 0.40f
                                )
                                close()
                            },
                            Color.White.copy(alpha = alphaFx)
                        )
                    } else {
                        val r = cellPx * 0.32f * scaleFx
                        // coin body + rim + inner ring + shine
                        drawCircle(Color(0xFFF6C90E).copy(alpha = alphaFx), r, c)
                        drawCircle(
                            Color(0xFFB8860B).copy(alpha = alphaFx), r, c,
                            style = Stroke(width = cellPx * 0.07f)
                        )
                        drawCircle(
                            Color(0xFFFFE082).copy(alpha = alphaFx), r * 0.68f, c,
                            style = Stroke(width = cellPx * 0.05f)
                        )
                        drawCircle(
                            Color.White.copy(alpha = 0.75f * alphaFx),
                            r * 0.20f, c + Offset(-r * 0.35f, -r * 0.35f)
                        )
                        drawCircle(
                            Color(0xFFB8860B).copy(alpha = alphaFx),
                            cellPx * 0.09f, c
                        )
                    }
                    // v0.4.0 key coin: collecting it unlocks padlocked arrows.
                    if (collectPulse == 0f && cell in session.locks.values) {
                        val kr = cellPx * 0.30f
                        drawCircle(Color(0xFF8E24AA), kr, c,
                            style = Stroke(width = cellPx * 0.07f))
                        drawContext.canvas.nativeCanvas.drawText(
                            "🔑", c.x, c.y + cellPx * 0.22f,
                            android.graphics.Paint().apply {
                                textSize = cellPx * 0.58f
                                textAlign = android.graphics.Paint.Align.CENTER
                            }
                        )
                    }
                    if (collectPulse > 0f) {
                        // sparkle burst
                        val r = cellPx * 0.34f * scaleFx
                        repeat(6) { i ->
                            val ang = i * Math.PI.toFloat() / 3f + collectPulse * 1.2f
                            val v = Offset(kotlin.math.cos(ang), kotlin.math.sin(ang))
                            drawLine(
                                CoinGold.copy(alpha = alphaFx),
                                c + v * r * 1.05f,
                                c + v * r * (1.35f + collectPulse * 0.5f),
                                strokeWidth = cellPx * 0.06f, cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // Floating "+1" over freshly collected coins.
                for ((cell, progress) in session.coinFloat) {
                    val c = centerOf(cell)
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.rgb(184, 134, 11)
                        textSize = cellPx * 0.62f
                        isFakeBoldText = true
                        textAlign = android.graphics.Paint.Align.CENTER
                        alpha = ((1f - progress) * 255).toInt().coerceIn(0, 255)
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        "+${Economy.BOARD_COIN_VALUE}",
                        c.x, c.y - cellPx * (0.45f + progress * 0.9f), paint
                    )
                }

                // Arrows (sliding ones last, on top). Bodies are
                // fixed-arc-length ribbons on precomputed snake
                // tracks (v0.3.7): static ribbons are cached per
                // level, sliding ribbons sample their track — no
                // per-frame spine rebuilding.
                fun toPx(v: ZoomMath.Vec) = Offset(
                    originX + v.x * cellPx, originY + v.y * cellPx
                )
                val ordered = session.remaining.sortedBy { if (it in session.sliding) 1 else 0 }
                for (idx in ordered) {
                    val arrow = level.arrows[idx]
                    val track = session.slideTracks[idx]
                    val positions: List<Offset>
                    val headVec: Offset
                    if (track == null) {
                        val (body, tangent) = staticBodies.getValue(idx)
                        positions = body.map { toPx(it) }
                        headVec = Offset(tangent.x, tangent.y)
                    } else {
                        val progress = session.slideProgress[idx] ?: 0f
                        val travel = progress * track.totalTravel
                        positions = track.bodyPoints(travel).map { toPx(it) }
                        val tangent = track.headTangent(travel)
                        headVec = Offset(tangent.x, tangent.y)
                    }

                    val isBlocked = idx in session.blocked
                    val isLocked = session.locks[idx]?.let { it in session.dots } == true
                    val baseColor = when {
                        isBlocked -> BlockedRed
                        isLocked -> Color(0xFF8E24AA)
                        else -> p.arrow
                    }
                    val shakeOffset = if (isBlocked) {
                        val v = Offset(arrow.dir.dc.toFloat(), arrow.dir.dr.toFloat())
                        v * (sin(shakePhase * Math.PI.toFloat() * 5f) *
                            (1f - shakePhase) * cellPx * 0.16f)
                    } else Offset.Zero
                    val pts = positions.map { it + shakeOffset }
                    val isHint = idx == session.hintIndex

                    if (isHint) {
                        drawArrowShape(
                            pts, headVec, cellPx,
                            CoinGold.copy(alpha = pulseAlpha), widthScale = 2.1f
                        )
                    }
                    drawArrowShape(pts, headVec, cellPx, baseColor, widthScale = 1f)
                    // v0.4.2 coin badge ON the arrow (mid-body): gold
                    // coin that travels with the arrow and collects
                    // as it exits — zero coins left at level end.
                    if (idx in session.coinArrows &&
                        idx !in session.collectedCoinArrows && pts.isNotEmpty()
                    ) {
                        val bc = pts[pts.size / 2]
                        val br = cellPx * 0.30f
                        drawCircle(Color(0xFFF6C90E), br, bc)
                        drawCircle(
                            Color(0xFFB8860B), br, bc,
                            style = Stroke(width = cellPx * 0.06f)
                        )
                        drawCircle(
                            Color(0xFFFFE082), br * 0.68f, bc,
                            style = Stroke(width = cellPx * 0.045f)
                        )
                        drawCircle(
                            Color.White.copy(alpha = 0.75f),
                            br * 0.20f, bc + Offset(-br * 0.35f, -br * 0.35f)
                        )
                        drawCircle(Color(0xFFB8860B), cellPx * 0.08f, bc)
                    }
                    if (isLocked && pts.isNotEmpty()) {
                        drawContext.canvas.nativeCanvas.drawText(
                            "🔒", pts.first().x, pts.first().y + cellPx * 0.24f,
                            android.graphics.Paint().apply {
                                textSize = cellPx * 0.66f
                                textAlign = android.graphics.Paint.Align.CENTER
                            }
                        )
                    }
                }
                } // withTransform (frame clip + zoom/pan)
            }
            // Frame border always on top of clipped board content.
            Box(
                Modifier.fillMaxSize()
                    .border(3.dp, p.text, RoundedCornerShape(12.dp))
            )
            if (ZoomMath.isZoomed(scale)) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(10.dp)
                        .background(p.surface, RoundedCornerShape(50))
                        .border(2.dp, p.text, RoundedCornerShape(50))
                        .clickable { audio.click(); snapToNormal() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        "⤢ Reset zoom", color = p.text, fontSize = 13.sp,
                        maxLines = 1, softWrap = false,
                        fontWeight = FontWeight.Bold, fontFamily = GameFont
                    )
                }
            }
        }
    }
}

/**
 * Thin clean line body (tail to head) plus a small triangular arrowhead.
 * Locked 2026-12-20 from user reference: stroke ~0.20 x cell (was 0.34,
 * "dherai moto"), small head, rounded joins/caps, generous space between
 * parallel lines. Tap hit area is separate (full cell) and unchanged.
 * [pts] is head-first.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArrowShape(
    pts: List<Offset>, headVec: Offset, cellPx: Float, color: Color, widthScale: Float
) {
    if (pts.isEmpty()) return
    // [pts] is already a densely sampled, corner-filleted ribbon
    // from SnakeTrack (v0.3.7) — draw it as-is. Re-filleting sampled
    // points here (the old code) double-smoothed bends into a wobble.
    val body = Path().apply {
        moveTo(pts.last().x, pts.last().y)
        for (i in pts.size - 2 downTo 0) lineTo(pts[i].x, pts[i].y)
    }
    drawPath(
        body, color,
        style = Stroke(
            width = cellPx * 0.20f * widthScale,
            cap = StrokeCap.Round, join = StrokeJoin.Round
        )
    )
    val head = pts.first()
    val perp = Offset(-headVec.y, headVec.x)
    val tip = head + headVec * cellPx * 0.34f * widthScale.coerceAtMost(1.30f)
    val base = head - headVec * cellPx * 0.04f
    val half = cellPx * 0.21f * widthScale.coerceAtMost(1.30f)
    drawPath(
        Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(base.x + perp.x * half, base.y + perp.y * half)
            lineTo(base.x - perp.x * half, base.y - perp.y * half)
            close()
        },
        color
    )
}
