package com.hayalos.launcher

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Random

// ───────────────────────── 2048 ─────────────────────────
/** Tek satırı sola kaydırıp aynı sayıları birleştirir; (yeni satır, kazanılan puan). */
internal fun slideRow(r: IntArray): Pair<IntArray, Int> {
    val v = r.filter { it != 0 }; val out = ArrayList<Int>(); var gain = 0; var i = 0
    while (i < v.size) {
        if (i + 1 < v.size && v[i] == v[i + 1]) { val m = v[i] * 2; out.add(m); gain += m; i += 2 } else { out.add(v[i]); i++ }
    }
    while (out.size < r.size) out.add(0)
    return out.toIntArray() to gain
}

/** 4×4 tahtayı (16 hücre, satır sıralı) kaydırır. dir: 0 sol, 1 yukarı, 2 sağ, 3 aşağı. */
internal fun slide2048(b: IntArray, dir: Int): Pair<IntArray, Int> {
    val out = b.copyOf(); var gain = 0
    for (k in 0..3) {
        val idx = IntArray(4) { j -> when (dir) { 0 -> k * 4 + j; 2 -> k * 4 + (3 - j); 1 -> j * 4 + k; else -> (3 - j) * 4 + k } }
        val (nr, g) = slideRow(IntArray(4) { b[idx[it]] }); gain += g
        for (j in 0..3) out[idx[j]] = nr[j]
    }
    return out to gain
}

internal fun canMove2048(b: IntArray): Boolean = (0..3).any { d -> !slide2048(b, d).first.contentEquals(b) }

/** Boş bir hücreye 2 (%90) ya da 4 (%10) koyar; boş hücre yoksa tahta aynı döner. */
internal fun spawn2048(b: IntArray, rnd: Random): IntArray {
    val e = b.indices.filter { b[it] == 0 }
    if (e.isEmpty()) return b
    val o = b.copyOf(); o[e[rnd.nextInt(e.size)]] = if (rnd.nextInt(10) == 0) 4 else 2; return o
}

// ───────────────────────── Yılan ─────────────────────────
/** Yılan oyunu durumu. Hücre indeksi = y*w + x; body[0] baştır. dir: 0 sol, 1 yukarı, 2 sağ, 3 aşağı. */
data class SnakeState(val w: Int, val h: Int, val body: List<Int>, val dir: Int, val food: Int, val score: Int, val alive: Boolean)

internal fun snakeFood(n: Int, body: List<Int>, rnd: Random): Int {
    val taken = body.toSet(); val free = (0 until n).filter { it !in taken }
    return if (free.isEmpty()) -1 else free[rnd.nextInt(free.size)]
}

internal fun snakeNew(w: Int, h: Int, rnd: Random): SnakeState {
    val c = (h / 2) * w + w / 2
    val body = listOf(c, c - 1, c - 2)
    return SnakeState(w, h, body, 2, snakeFood(w * h, body, rnd), 0, true)
}

/** Ters yöne dönülmez. */
internal fun snakeTurn(cur: Int, want: Int): Int = if ((cur + 2) % 4 == want) cur else want

internal fun snakeStep(s: SnakeState, want: Int, rnd: Random): SnakeState {
    if (!s.alive) return s
    val d = snakeTurn(s.dir, want)
    val hx = s.body[0] % s.w; val hy = s.body[0] / s.w
    val nx = hx + (if (d == 0) -1 else if (d == 2) 1 else 0)
    val ny = hy + (if (d == 1) -1 else if (d == 3) 1 else 0)
    if (nx < 0 || ny < 0 || nx >= s.w || ny >= s.h) return s.copy(alive = false, dir = d)
    val ni = ny * s.w + nx
    val eat = ni == s.food
    val rest = if (eat) s.body else s.body.dropLast(1)   // kuyruk ilerleyince o hücre boşalır
    if (ni in rest) return s.copy(alive = false, dir = d)
    val nb = listOf(ni) + rest
    val food = if (eat) snakeFood(s.w * s.h, nb, rnd) else s.food
    return s.copy(body = nb, dir = d, food = food, score = s.score + (if (eat) 10 else 0), alive = !(eat && food == -1))
}

/** Puan arttıkça hızlanır (ms). */
internal fun snakeDelay(score: Int): Int = (170 - (score / 50) * 10).coerceAtLeast(70)

// ───────────────────────── Blok Düşür ─────────────────────────
internal const val BW = 10
internal const val BH = 20

/** 7 parça (I, O, T, S, Z, J, L), 0° konumundaki hücreler (x, y). */
internal val BLOCK_SHAPES: List<List<Pair<Int, Int>>> = listOf(
    listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0),
    listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1),
    listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1),
    listOf(1 to 0, 2 to 0, 0 to 1, 1 to 1),
    listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1),
    listOf(0 to 0, 0 to 1, 1 to 1, 2 to 1),
    listOf(2 to 0, 0 to 1, 1 to 1, 2 to 1)
)

internal fun rotateCells(c: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
    val r = c.map { (x, y) -> -y to x }
    val mx = r.minOf { it.first }; val my = r.minOf { it.second }
    return r.map { (x, y) -> x - mx to y - my }
}

internal fun pieceCells(shape: Int, rot: Int): List<Pair<Int, Int>> {
    var c = BLOCK_SHAPES[shape]; repeat(((rot % 4) + 4) % 4) { c = rotateCells(c) }; return c
}

/** board: BW*BH hücre, 0 boş, aksi halde parça numarası+1. (px, py) parçanın sol-üst köşesi. */
class BlockState(val board: IntArray, val shape: Int, val rot: Int, val px: Int, val py: Int, val next: Int, val score: Int, val lines: Int, val over: Boolean) {
    fun copy(board: IntArray = this.board, shape: Int = this.shape, rot: Int = this.rot, px: Int = this.px, py: Int = this.py, next: Int = this.next, score: Int = this.score, lines: Int = this.lines, over: Boolean = this.over) =
        BlockState(board, shape, rot, px, py, next, score, lines, over)
}

internal fun blockFits(board: IntArray, shape: Int, rot: Int, px: Int, py: Int): Boolean = pieceCells(shape, rot).all { (x, y) ->
    val gx = px + x; val gy = py + y
    gx in 0 until BW && gy < BH && (gy < 0 || board[gy * BW + gx] == 0)
}

internal fun blockNew(rnd: Random): BlockState = BlockState(IntArray(BW * BH), rnd.nextInt(7), 0, 3, 0, rnd.nextInt(7), 0, 0, false)

internal fun blockMove(s: BlockState, dx: Int): BlockState = if (s.over || !blockFits(s.board, s.shape, s.rot, s.px + dx, s.py)) s else s.copy(px = s.px + dx)

/** Döndürürken duvara çarparsa yanlara kaydırmayı dener. */
internal fun blockRotate(s: BlockState): BlockState {
    if (s.over) return s
    val r = (s.rot + 1) % 4
    for (k in intArrayOf(0, -1, 1, -2, 2)) if (blockFits(s.board, s.shape, r, s.px + k, s.py)) return s.copy(rot = r, px = s.px + k)
    return s
}

/** Parçayı yerleştirir, dolu satırları siler, puanı ve sıradaki parçayı günceller. */
internal fun blockLock(s: BlockState, rnd: Random): BlockState {
    val b = s.board.copyOf()
    pieceCells(s.shape, s.rot).forEach { (x, y) -> val gx = s.px + x; val gy = s.py + y; if (gy in 0 until BH) b[gy * BW + gx] = s.shape + 1 }
    var cleared = 0; val keep = ArrayList<IntArray>()
    for (y in 0 until BH) { val row = IntArray(BW) { b[y * BW + it] }; if (row.all { it != 0 }) cleared++ else keep.add(row) }
    val nb = IntArray(BW * BH)
    keep.forEachIndexed { i, row -> for (x in 0 until BW) nb[(i + cleared) * BW + x] = row[x] }
    val level = s.lines / 10
    val score = s.score + intArrayOf(0, 100, 300, 500, 800)[cleared] * (level + 1)
    val shape = s.next; val next = rnd.nextInt(7)
    return BlockState(nb, shape, 0, 3, 0, next, score, s.lines + cleared, !blockFits(nb, shape, 0, 3, 0))
}

/** Bir satır aşağı; yer yoksa yerleştirir. */
internal fun blockDrop(s: BlockState, rnd: Random): BlockState {
    if (s.over) return s
    return if (blockFits(s.board, s.shape, s.rot, s.px, s.py + 1)) s.copy(py = s.py + 1) else blockLock(s, rnd)
}

/** Parçayı en alta bırakıp yerleştirir; düşen her satır için 2 puan. */
internal fun blockHardDrop(s: BlockState, rnd: Random): BlockState {
    if (s.over) return s
    var t = s; var n = 0
    while (blockFits(t.board, t.shape, t.rot, t.px, t.py + 1)) { t = t.copy(py = t.py + 1); n++ }
    val l = blockLock(t, rnd)
    return l.copy(score = l.score + 2 * n)
}

/** Her 10 satırda bir hızlanır (ms). */
internal fun blockDelay(lines: Int): Int = (700 - (lines / 10) * 60).coerceAtLeast(100)

// ───────────────────────── En yüksek puan ─────────────────────────
object GameBest {
    private fun p(ctx: Context) = ctx.getSharedPreferences("hayalos_global", Context.MODE_PRIVATE)
    fun get(ctx: Context, key: String): Int = p(ctx).getInt("best_$key", 0)
    /** Yeni skor eskisinden yüksekse kaydeder; en yüksek değeri döndürür. */
    fun put(ctx: Context, key: String, score: Int): Int { val b = get(ctx, key); return if (score > b) { p(ctx).edit().putInt("best_$key", score).apply(); score } else b }
}

// ───────────────────────── Ortak oyun iskeleti ─────────────────────────
private const val READY = 0
private const val PLAYING = 1
private const val PAUSED = 2
private const val OVER = 3

/** Ok tuşu: 0 sol, 1 yukarı, 2 sağ, 3 aşağı; OK/Enter: 4; diğerleri (Geri dahil) -1: bunlar yakalanmaz. */
private fun gameKey(e: KeyEvent): Int {
    return when (e.key) {
        Key.DirectionLeft -> 0; Key.DirectionUp -> 1; Key.DirectionRight -> 2; Key.DirectionDown -> 3
        Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.ButtonA, Key.Spacebar -> 4
        else -> -1
    }
}

/**
 * Oyun alanı: oynarken ok tuşlarını yakalar (odak sayfanın dışına kaçmaz), Geri tuşu duraklatır.
 * Hazır / duraklatıldı / bitti durumlarında alanın üstünde odaklanabilir düğmeler görünür.
 */
@Composable
private fun GameFrame(phase: Int, onPhase: (Int) -> Unit, onRestart: () -> Unit, message: String, board: Modifier, onKey: (Int) -> Unit, content: @Composable () -> Unit) {
    val boardFocus = remember { FocusRequester() }
    val btnFocus = remember { FocusRequester() }
    BackHandler(enabled = phase == PLAYING) { onPhase(PAUSED) }
    LaunchedEffect(phase) { delay(60); try { if (phase == PLAYING) boardFocus.requestFocus() else btnFocus.requestFocus() } catch (_: Exception) {} }
    Box(board.focusRequester(boardFocus).focusable().onPreviewKeyEvent { e ->
        val k = gameKey(e)
        if (phase == PLAYING && k >= 0) { if (e.type == KeyEventType.KeyDown) onKey(k); true } else false
    }, contentAlignment = Alignment.Center) {
        content()
        if (phase != PLAYING) Column(Modifier.matchParentSize().background(Color(0xCC05070D)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(message, color = Ink.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            when (phase) {
                READY -> GlassButton("Başla", Icons.Rounded.PlayArrow, Modifier.focusRequester(btnFocus)) { onPhase(PLAYING) }
                PAUSED -> {
                    GlassButton("Devam", Icons.Rounded.PlayArrow, Modifier.focusRequester(btnFocus)) { onPhase(PLAYING) }
                    Spacer(Modifier.height(6.dp)); GlassButton("Yeniden başla", Icons.Rounded.Refresh) { onRestart() }
                }
                else -> GlassButton("Tekrar oyna", Icons.Rounded.Refresh, Modifier.focusRequester(btnFocus)) { onRestart() }
            }
        }
    }
}

private val PieceColors = listOf(Color(0xFF29C5F6), Color(0xFFF7D308), Color(0xFFAF298A), Color(0xFF57B847), Color(0xFFE53935), Color(0xFF3F6BE0), Color(0xFFF39C12))

private fun tileColor(v: Int): Color = when (v) {
    0 -> Color(0x22FFFFFF); 2 -> Color(0xFF3B5B8C); 4 -> Color(0xFF3F7BA6); 8 -> Color(0xFF2E9C8F); 16 -> Color(0xFF4CAF50); 32 -> Color(0xFF9CB83A)
    64 -> Color(0xFFE0A526); 128 -> Color(0xFFE5772B); 256 -> Color(0xFFE0522B); 512 -> Color(0xFFD1333A); 1024 -> Color(0xFFB02FB0); else -> Color(0xFFFFC21A)
}

@Composable
fun Game2048() {
    val ctx = LocalContext.current
    val rnd = remember { Random() }
    var board by remember { mutableStateOf(spawn2048(spawn2048(IntArray(16), rnd), rnd)) }
    var score by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(GameBest.get(ctx, "2048")) }
    var phase by remember { mutableIntStateOf(READY) }
    var won by remember { mutableStateOf(false) }
    fun restart() { board = spawn2048(spawn2048(IntArray(16), rnd), rnd); score = 0; won = false; phase = PLAYING }
    fun move(d: Int) {
        val (nb, g) = slide2048(board, d)
        if (nb.contentEquals(board)) return
        board = spawn2048(nb, rnd); score += g
        if (board.any { it >= 2048 }) won = true
        best = GameBest.put(ctx, "2048", score)
        if (!canMove2048(board)) phase = OVER
    }
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        GameFrame(phase, { phase = it }, { restart() }, if (phase == READY) "2048" else if (phase == PAUSED) "Duraklatıldı" else "Oyun bitti • $score puan",
            Modifier.size(300.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x33FFFFFF)), { k -> if (k in 0..3) move(k) }) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0..3) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..3) {
                        val v = board[r * 4 + c]
                        Box(Modifier.size(67.dp).clip(RoundedCornerShape(10.dp)).background(tileColor(v)), Alignment.Center) {
                            if (v != 0) Text(v.toString(), color = Color.White, fontSize = if (v >= 1024) 18.sp else if (v >= 128) 22.sp else 26.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Puan: $score", color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("En yüksek: $best", color = Ink.muted, fontSize = 12.sp)
            Text("Ok tuşlarıyla kaydır; aynı sayılar birleşir.", color = Ink.muted, fontSize = 11.sp)
            Text("Geri: duraklat", color = Ink.muted, fontSize = 11.sp)
            if (won) Text("2048'e ulaştın! Devam edebilirsin.", color = Color(0xFFFFC21A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SnakeGame() {
    val ctx = LocalContext.current
    val rnd = remember { Random() }
    val w = 20; val h = 12; val cell = 22.dp
    var st by remember { mutableStateOf(snakeNew(w, h, rnd)) }
    var want by remember { mutableIntStateOf(2) }
    var phase by remember { mutableIntStateOf(READY) }
    var best by remember { mutableIntStateOf(GameBest.get(ctx, "snake")) }
    var run by remember { mutableIntStateOf(0) }
    fun restart() { st = snakeNew(w, h, rnd); want = 2; run++; phase = PLAYING }
    LaunchedEffect(phase, run) {
        while (phase == PLAYING) {
            delay(snakeDelay(st.score).toLong())
            if (phase != PLAYING) break
            st = snakeStep(st, want, rnd)
            best = GameBest.put(ctx, "snake", st.score)
            if (!st.alive) phase = OVER
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        GameFrame(phase, { phase = it }, { restart() }, if (phase == READY) "Yılan" else if (phase == PAUSED) "Duraklatıldı" else "Oyun bitti • ${st.score} puan",
            Modifier.size(cell * w, cell * h).clip(RoundedCornerShape(12.dp)).background(Color(0x33000000)), { k -> if (k in 0..3) want = k }) {
            Canvas(Modifier.fillMaxSize()) {
                val cs = size.width / w
                st.food.takeIf { it >= 0 }?.let { f -> drawRoundRect(Color(0xFFE53935), Offset((f % w) * cs + cs * 0.15f, (f / w) * cs + cs * 0.15f), Size(cs * 0.7f, cs * 0.7f), CornerRadius(cs * 0.35f)) }
                st.body.forEachIndexed { i, c ->
                    drawRoundRect(if (i == 0) Color(0xFFB6F25A) else Color(0xFF57B847), Offset((c % w) * cs + cs * 0.06f, (c / w) * cs + cs * 0.06f), Size(cs * 0.88f, cs * 0.88f), CornerRadius(cs * 0.25f))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Puan: ${st.score}", color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("En yüksek: $best", color = Ink.muted, fontSize = 12.sp)
            Text("Ok tuşlarıyla yönlendir; elmayı ye, duvara ve kendine çarpma.", color = Ink.muted, fontSize = 11.sp)
            Text("Geri: duraklat", color = Ink.muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun BlocksGame() {
    val ctx = LocalContext.current
    val rnd = remember { Random() }
    val cell = 17.dp
    var st by remember { mutableStateOf(blockNew(rnd)) }
    var phase by remember { mutableIntStateOf(READY) }
    var best by remember { mutableIntStateOf(GameBest.get(ctx, "blocks")) }
    var run by remember { mutableIntStateOf(0) }
    fun upd(n: BlockState) { st = n; best = GameBest.put(ctx, "blocks", n.score); if (n.over) phase = OVER }
    fun restart() { st = blockNew(rnd); run++; phase = PLAYING }
    LaunchedEffect(phase, run) {
        while (phase == PLAYING) {
            delay(blockDelay(st.lines).toLong())
            if (phase != PLAYING) break
            upd(blockDrop(st, rnd))
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        GameFrame(phase, { phase = it }, { restart() }, if (phase == READY) "Blok Düşür" else if (phase == PAUSED) "Duraklatıldı" else "Oyun bitti • ${st.score} puan",
            Modifier.size(cell * BW, cell * BH).clip(RoundedCornerShape(8.dp)).background(Color(0x33000000)),
            { k -> when (k) { 0 -> upd(blockMove(st, -1)); 2 -> upd(blockMove(st, 1)); 1 -> upd(blockRotate(st)); 3 -> upd(blockDrop(st, rnd)); 4 -> upd(blockHardDrop(st, rnd)); else -> {} } }) {
            Canvas(Modifier.fillMaxSize()) {
                val cs = size.width / BW
                for (i in 0 until BW * BH) {
                    val v = st.board[i]
                    if (v != 0) drawRoundRect(PieceColors[v - 1], Offset((i % BW) * cs + 1f, (i / BW) * cs + 1f), Size(cs - 2f, cs - 2f), CornerRadius(cs * 0.2f))
                }
                if (!st.over) pieceCells(st.shape, st.rot).forEach { (x, y) ->
                    drawRoundRect(PieceColors[st.shape], Offset((st.px + x) * cs + 1f, (st.py + y) * cs + 1f), Size(cs - 2f, cs - 2f), CornerRadius(cs * 0.2f))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Puan: ${st.score}", color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Satır: ${st.lines} • Seviye: ${st.lines / 10 + 1}", color = Ink.muted, fontSize = 12.sp)
            Text("En yüksek: $best", color = Ink.muted, fontSize = 12.sp)
            Text("Sıradaki", color = Ink.muted, fontSize = 11.sp)
            Canvas(Modifier.size(cell * 4, cell * 2).clip(RoundedCornerShape(6.dp)).background(Color(0x33000000))) {
                val cs = size.width / 4
                pieceCells(st.next, 0).forEach { (x, y) -> drawRoundRect(PieceColors[st.next], Offset(x * cs + 1f, y * cs + 1f), Size(cs - 2f, cs - 2f), CornerRadius(cs * 0.2f)) }
            }
            Text("← → hareket • ↑ döndür • ↓ hızlandır", color = Ink.muted, fontSize = 11.sp)
            Text("OK: en alta bırak • Geri: duraklat", color = Ink.muted, fontSize = 11.sp)
        }
    }
}
