package com.arybishal.arrowmanga

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

val Navy = Color(0xFF111111) // manga ink
val Bg = Color(0xFFFFFFFF)
val HeartRed = Color(0xFFFF3B5C)
val Teal = Color(0xFF0E7C6B)
val Muted = Color(0xFF5B6B8C)

class Progress(context: Context) {
    private val prefs = context.getSharedPreferences("arrowmanga", Context.MODE_PRIVATE)
    var unlocked: Int
        get() = prefs.getInt("unlocked", 1)
        set(v) = prefs.edit().putInt("unlocked", v).apply()
    fun stars(level: Int): Int = prefs.getInt("stars_$level", 0)
    fun setStars(level: Int, s: Int) {
        if (s > stars(level)) prefs.edit().putInt("stars_$level", s).apply()
    }
    var sound: Boolean
        get() = prefs.getBoolean("sound", true)
        set(v) = prefs.edit().putBoolean("sound", v).apply()
    var vibration: Boolean
        get() = prefs.getBoolean("vibration", true)
        set(v) = prefs.edit().putBoolean("vibration", v).apply()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val levels = try {
            LevelParser.parse(assets.open("levels.json").bufferedReader().use { it.readText() })
        } catch (_: Exception) { emptyList() }
        setContent { App(levels) }
    }
}

sealed interface Screen {
    data object Home : Screen
    data object Levels : Screen
    data object Settings : Screen
    data class Game(val levelIndex: Int) : Screen
}

@Composable
fun App(levels: List<Level>) {
    val context = LocalContext.current
    val progress = remember { Progress(context) }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateMsg by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf(-1) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (!BuildConfig.ENABLE_UPDATE_CHECK) return@LaunchedEffect
        when (val r = Updater.check()) {
            is Updater.CheckResult.Available -> updateInfo = r.info
            else -> Unit
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Navy, background = Bg, surface = Color.White)) {
        Surface(Modifier.fillMaxSize(), color = Bg) {
            when (val s = screen) {
                Screen.Home -> HomeScreen(levels, progress,
                    onPlay = {
                        val idx = (progress.unlocked - 1).coerceIn(0, maxOf(0, levels.size - 1))
                        if (levels.isNotEmpty()) screen = Screen.Game(idx)
                    },
                    onLevels = { screen = Screen.Levels },
                    onSettings = { screen = Screen.Settings })
                Screen.Levels -> LevelSelect(levels, progress,
                    onBack = { screen = Screen.Home },
                    onPick = { screen = Screen.Game(it) })
                Screen.Settings -> SettingsScreen(progress,
                    onBack = { screen = Screen.Home },
                    onCheckUpdate = {
                        scope.launch {
                            updateMsg = "Checking…"
                            updateMsg = when (val r = Updater.check()) {
                                is Updater.CheckResult.Available -> { updateInfo = r.info; null }
                                is Updater.CheckResult.UpToDate -> "You are on the latest version (${BuildConfig.VERSION_NAME})."
                                is Updater.CheckResult.Failed -> r.message
                            }
                        }
                    },
                    updateMsg = updateMsg)
                is Screen.Game -> {
                    val level = levels.getOrNull(s.levelIndex)
                    if (level == null) screen = Screen.Home
                    else GameScreen(level, progress,
                        hasNext = s.levelIndex + 1 < levels.size,
                        onBack = { screen = Screen.Levels },
                        onNext = { screen = Screen.Game(s.levelIndex + 1) },
                        onHome = { screen = Screen.Home })
                }
            }

            updateInfo?.let { info ->
                AlertDialog(
                    onDismissRequest = { if (downloading < 0) updateInfo = null },
                    title = { Text("Update available: v${info.versionName}") },
                    text = {
                        Column {
                            info.features.take(10).forEachIndexed { i, f -> Text("${i + 1}. $f") }
                            if (downloading >= 0) {
                                Spacer(Modifier.height(12.dp))
                                LinearProgressIndicator(progress = { downloading / 100f })
                                Text("Downloading… $downloading%")
                            }
                            updateMsg?.let { Spacer(Modifier.height(8.dp)); Text(it, color = HeartRed) }
                        }
                    },
                    confirmButton = {
                        Button(enabled = downloading < 0, onClick = {
                            if (!Updater.canInstall(context)) {
                                Updater.openInstallPermissionSettings(context)
                                updateMsg = "Allow installs from ArrowManga, then tap Update again."
                            } else scope.launch {
                                downloading = 0
                                val r = Updater.download(context, info) { downloading = it }
                                downloading = -1
                                r.onSuccess { apk -> updateMsg = Updater.install(context, apk) }
                                    .onFailure { updateMsg = it.message }
                            }
                        }) { Text("Update") }
                    },
                    dismissButton = {
                        TextButton(enabled = downloading < 0, onClick = { updateInfo = null }) { Text("Later") }
                    }
                )
            }
        }
    }
}

@Composable
fun HomeScreen(levels: List<Level>, progress: Progress, onPlay: () -> Unit, onLevels: () -> Unit, onSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("➶", fontSize = 72.sp, color = Navy)
        Text("ArrowManga", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Navy)
        Text("Clear the board, panel by panel.", color = Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text("♥ ♥ ♥", color = HeartRed, fontSize = 22.sp)
        Spacer(Modifier.height(28.dp))
        Button(onClick = onPlay, modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(16.dp)) {
            Text(if (progress.unlocked > 1) "Continue — Level ${min(progress.unlocked, maxOf(1, levels.size))}" else "Play", fontSize = 19.sp)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onLevels, modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp)) { Text("Levels (${levels.size})", fontSize = 17.sp) }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp)) { Text("Settings", fontSize = 17.sp) }
        Spacer(Modifier.height(22.dp))
        Text("Tap an arrow whose path to the edge is clear.\nBlocked tap costs 1 heart.",
            color = Muted, textAlign = TextAlign.Center, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Text("v${BuildConfig.VERSION_NAME}", color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun LevelSelect(levels: List<Level>, progress: Progress, onBack: () -> Unit, onPick: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back", fontSize = 18.sp) }
            Text("Levels", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Navy)
        }
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(5),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(levels.indices.toList()) { i ->
                val level = levels[i]
                val locked = level.level > progress.unlocked
                val stars = progress.stars(level.level)
                Card(
                    modifier = Modifier.aspectRatio(0.82f)
                        .clickable(enabled = !locked) { onPick(i) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (locked) Color(0xFFE3E9F4) else Color.White)
                ) {
                    Column(Modifier.fillMaxSize().padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        Text(if (locked) "🔒" else "${level.level}",
                            fontSize = 19.sp, fontWeight = FontWeight.Bold,
                            color = if (locked) Muted else Navy)
                        Text(level.name, fontSize = 9.sp, color = Muted, maxLines = 1)
                        Text("★".repeat(stars) + "☆".repeat(3 - stars),
                            fontSize = 10.sp, color = Color(0xFFF5A623))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(progress: Progress, onBack: () -> Unit, onCheckUpdate: () -> Unit, updateMsg: String?) {
    var sound by remember { mutableStateOf(progress.sound) }
    var vibration by remember { mutableStateOf(progress.vibration) }
    Column(Modifier.fillMaxSize().padding(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back", fontSize = 18.sp) }
            Text("Settings", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Navy)
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Sound", Modifier.weight(1f), fontSize = 18.sp)
            Switch(sound, { sound = it; progress.sound = it })
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Vibration", Modifier.weight(1f), fontSize = 18.sp)
            Switch(vibration, { vibration = it; progress.vibration = it })
        }
        Spacer(Modifier.height(24.dp))
        if (BuildConfig.ENABLE_UPDATE_CHECK) {
            Button(onClick = onCheckUpdate, Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)) { Text("Check for updates") }
        }
        updateMsg?.let { Spacer(Modifier.height(10.dp)); Text(it, color = Muted) }
        Spacer(Modifier.height(16.dp))
        Text("ArrowManga v${BuildConfig.VERSION_NAME}\nProgress is saved on this device. Works offline.",
            color = Muted, fontSize = 14.sp)
    }
}

@Composable
fun GameScreen(level: Level, progress: Progress, hasNext: Boolean,
               onBack: () -> Unit, onNext: () -> Unit, onHome: () -> Unit) {
    val context = LocalContext.current
    var remaining by remember(level.level) { mutableStateOf(level.arrows.indices.toSet()) }
    var hearts by remember(level.level) { mutableStateOf(3) }
    var hint by remember(level.level) { mutableStateOf<Int?>(null) }
    var paused by remember(level.level) { mutableStateOf(false) }
    var sliding by remember(level.level) { mutableStateOf<Int?>(null) }
    var blocked by remember(level.level) { mutableStateOf<Int?>(null) }
    var scale by remember(level.level) { mutableStateOf(1f) }
    var pan by remember(level.level) { mutableStateOf(Offset.Zero) }
    val slideAnim = remember(level.level) { Animatable(0f) }
    val shakeAnim = remember(level.level) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val won = remaining.isEmpty()
    val lost = hearts <= 0 && !won

    fun beep(ok: Boolean) {
        if (progress.sound) try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 60)
                .startTone(if (ok) ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_PROP_NACK, 120)
        } catch (_: Exception) {}
        if (progress.vibration) try {
            @Suppress("DEPRECATION")
            (context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
                .vibrate(VibrationEffect.createOneShot(if (ok) 25 else 90, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {}
    }

    fun restart() {
        remaining = level.arrows.indices.toSet(); hearts = 3; hint = null
        sliding = null; blocked = null; paused = false; scale = 1f; pan = Offset.Zero
    }

    fun tapArrow(idx: Int) {
        if (paused || won || lost || sliding != null) return
        hint = null
        if (Solver.canExit(level, remaining, idx)) {
            sliding = idx; beep(true)
            scope.launch {
                slideAnim.snapTo(0f)
                slideAnim.animateTo(1f, tween(380))
                remaining = remaining - idx
                sliding = null
                if (remaining.isEmpty()) {
                    progress.setStars(level.level, max(1, hearts))
                    if (level.level >= progress.unlocked) progress.unlocked = level.level + 1
                }
            }
        } else {
            blocked = idx; hearts -= 1; beep(false)
            scope.launch {
                shakeAnim.snapTo(0f)
                shakeAnim.animateTo(1f, tween(320))
                blocked = null
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹", fontSize = 28.sp, color = Navy) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Level ${level.level}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Navy)
                Text(level.name, fontSize = 13.sp, color = Muted)
            }
            TextButton(onClick = { paused = true }) { Text("❚❚", fontSize = 18.sp, color = Navy) }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Card(shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF0FA))) {
                Text("➶ ${remaining.size}", Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    fontWeight = FontWeight.Bold, color = Navy)
            }
            Spacer(Modifier.weight(1f))
            Text("♥".repeat(max(0, hearts)) + "♡".repeat(3 - max(0, hearts)),
                color = HeartRed, fontSize = 26.sp)
            Spacer(Modifier.weight(1f))
            Card(shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF0FA))) {
                Text(level.difficulty, Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    fontWeight = FontWeight.Bold, color = Navy)
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth().border(3.dp, Navy, RoundedCornerShape(6.dp)).background(Color.White, RoundedCornerShape(6.dp)).padding(6.dp)) {
            Canvas(Modifier.fillMaxSize()
                .pointerInput(level.level) {
                    detectTransformGestures { _, panChange, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 4f)
                        pan = if (scale <= 1.01f) Offset.Zero else pan + panChange
                    }
                }
                .pointerInput(level.level, remaining, scale, pan) {
                    detectTapGestures { tap ->
                        val cell = min(size.width / level.cols.toFloat(),
                                       size.height / level.rows.toFloat()) * scale
                        val originX = (size.width - cell * level.cols) / 2f + pan.x
                        val originY = (size.height - cell * level.rows) / 2f + pan.y
                        var best: Int? = null; var bestDist = Float.MAX_VALUE
                        for (idx in remaining) for (c in level.arrows[idx].cells) {
                            val cx = originX + (c.x + 0.5f) * cell
                            val cy = originY + (c.y + 0.5f) * cell
                            val d = hypot(tap.x - cx, tap.y - cy)
                            if (d < bestDist) { bestDist = d; best = idx }
                        }
                        if (best != null && bestDist < cell * 0.85f) tapArrow(best)
                    }
                }
            ) {
                val cell = min(size.width / level.cols, size.height / level.rows) * scale
                val originX = (size.width - cell * level.cols) / 2f + pan.x
                val originY = (size.height - cell * level.rows) / 2f + pan.y
                // faint dots
                for (x in 0 until level.cols) for (y in 0 until level.rows) {
                    drawCircle(Color(0xFFD8E1F0), radius = cell * 0.045f,
                        center = Offset(originX + (x + 0.5f) * cell, originY + (y + 0.5f) * cell))
                }
                fun center(c: Cell, shift: Offset) =
                    Offset(originX + (c.x + 0.5f) * cell + shift.x,
                           originY + (c.y + 0.5f) * cell + shift.y)
                for (idx in remaining) {
                    val arrow = level.arrows[idx]
                    var shift = Offset.Zero
                    if (idx == sliding) {
                        val dist = slideAnim.value * (max(level.cols, level.rows) + 2) * cell
                        shift = Offset(arrow.dir.dx * dist, arrow.dir.dy * dist)
                    } else if (idx == blocked) {
                        val s = sin(shakeAnim.value * PI.toFloat() * 6f) * cell * 0.14f *
                            (1f - shakeAnim.value)
                        shift = Offset(if (arrow.dir.dx != 0) s else 0f,
                                       if (arrow.dir.dy != 0) s else 0f)
                    }
                    val color = when {
                        idx == blocked -> HeartRed
                        idx == hint -> Teal
                        else -> Navy
                    }
                    val pts = arrow.cells.map { center(it, shift) }
                    if (pts.size > 1) {
                        val path = Path().apply {
                            moveTo(pts[0].x, pts[0].y)
                            for (p in pts.drop(1)) lineTo(p.x, p.y)
                        }
                        drawPath(path, color, style = Stroke(
                            width = max(2.2f, cell * 0.13f),
                            cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    // arrow head at head cell, pointing dir
                    val h = pts.last()
                    val d = Offset(arrow.dir.dx.toFloat(), arrow.dir.dy.toFloat())
                    val perp = Offset(-d.y, d.x)
                    val tip = h + d * cell * 0.42f
                    val base = h - d * cell * 0.08f
                    val headPath = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(base.x + perp.x * cell * 0.30f, base.y + perp.y * cell * 0.30f)
                        lineTo(base.x - perp.x * cell * 0.30f, base.y - perp.y * cell * 0.30f)
                        close()
                    }
                    drawPath(headPath, color)
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically) {
            CircleBtn("💡") {
                hint = Solver.movable(level, remaining).firstOrNull()
                if (hint == null && remaining.isNotEmpty()) beep(false)
            }
            CircleBtn("⟲") { restart() }
            CircleBtn(if (scale > 1.01f) "⛶" else "⊞") {
                if (scale > 1.01f) { scale = 1f; pan = Offset.Zero } else scale = 1.8f
            }
        }
        Text("💬 Pinch to zoom • drag to pan • tap a clear arrow!",
            color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth())
    }

    if (paused && !won && !lost) {
        AlertDialog(onDismissRequest = { paused = false },
            title = { Text("Paused") },
            text = { Text("Level ${level.level} — ${level.name}\n${remaining.size} arrows left, $hearts hearts.") },
            confirmButton = { Button(onClick = { paused = false }) { Text("Resume") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { restart() }) { Text("Restart") }
                    TextButton(onClick = onHome) { Text("Home") }
                }
            })
    }
    if (won) {
        AlertDialog(onDismissRequest = {},
            title = { Text("Level Complete! 🎉") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()) {
                    Text("★".repeat(max(1, hearts)) + "☆".repeat(3 - max(1, hearts)),
                        fontSize = 40.sp, color = Color(0xFFF5A623))
                    Text("${level.name} cleared with $hearts hearts left.")
                }
            },
            confirmButton = {
                if (hasNext) Button(onClick = onNext) { Text("Next Level ›") }
                else Button(onClick = onHome) { Text("Home") }
            },
            dismissButton = { TextButton(onClick = { restart() }) { Text("Replay") } })
    }
    if (lost) {
        AlertDialog(onDismissRequest = {},
            title = { Text("Out of hearts 💔") },
            text = { Text("Blocked arrows cost a heart. Use the hint to find a clear arrow.") },
            confirmButton = { Button(onClick = { restart() }) { Text("Retry") } },
            dismissButton = { TextButton(onClick = onBack) { Text("Levels") } })
    }
}

@Composable
fun CircleBtn(label: String, onClick: () -> Unit) {
    Surface(shape = CircleShape, color = Color.White, shadowElevation = 4.dp,
        modifier = Modifier.size(62.dp).clickable { onClick() }) {
        Box(contentAlignment = Alignment.Center) { Text(label, fontSize = 26.sp, color = Navy) }
    }
}
