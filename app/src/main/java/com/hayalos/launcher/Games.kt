package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LINES = listOf(
    intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
    intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
    intArrayOf(0, 4, 8), intArrayOf(2, 4, 6)
)

internal fun xoxWinner(b: List<Int>): Int {
    for (l in LINES) if (b[l[0]] != 0 && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) return b[l[0]]
    return if (b.all { it != 0 }) 3 else 0   // 3 = berabere
}

/** Tam minimax: bilgisayar (2) hiç kaybetmez. */
internal fun xoxBest(b: IntArray): Int {
    fun score(bd: IntArray, turn: Int): Int {
        val w = xoxWinner(bd.toList())
        if (w == 2) return 1; if (w == 1) return -1; if (w == 3) return 0
        var best = if (turn == 2) -2 else 2
        for (i in 0..8) if (bd[i] == 0) {
            bd[i] = turn
            val s = score(bd, 3 - turn)
            bd[i] = 0
            best = if (turn == 2) maxOf(best, s) else minOf(best, s)
        }
        return best
    }
    var bi = -1; var bs = -2
    for (i in 0..8) if (b[i] == 0) { b[i] = 2; val s = score(b, 1); b[i] = 0; if (s > bs) { bs = s; bi = i } }
    return bi
}

@Composable
private fun Xox() {
    val h = LocalTheme.current.hues
    val b = remember { mutableStateListOf(0, 0, 0, 0, 0, 0, 0, 0, 0) }
    var wins by remember { mutableIntStateOf(0) }; var losses by remember { mutableIntStateOf(0) }; var draws by remember { mutableIntStateOf(0) }
    fun reset() { for (i in 0..8) b[i] = 0 }
    val res = xoxWinner(b)
    fun play(i: Int) {
        if (b[i] != 0 || xoxWinner(b) != 0) return
        b[i] = 1
        if (xoxWinner(b) == 0) { val m = xoxBest(b.toIntArray()); if (m >= 0) b[m] = 2 }
        when (xoxWinner(b)) { 1 -> wins++; 2 -> losses++; 3 -> draws++ }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(when (res) { 1 -> "Kazandın!"; 2 -> "Bilgisayar kazandı"; 3 -> "Berabere"; else -> "Sıra sende (X)" }, color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        for (r in 0..2) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (c in 0..2) {
                val i = r * 3 + c
                FocusBox(Modifier.size(72.dp), RoundedCornerShape(14.dp), onClick = { play(i) }) { _ ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(when (b[i]) { 1 -> "X"; 2 -> "O"; else -> "" }, color = if (b[i] == 1) h.a else h.c, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Text("Kazandın $wins • Kaybettin $losses • Berabere $draws", color = Ink.muted, fontSize = 10.sp)
        GlassButton("Yeni oyun", Icons.Rounded.Refresh) { reset() }
    }
}

// ───────────── Dört Taş ─────────────
private const val COLS = 7
private const val ROWS = 6

internal fun c4Drop(b: IntArray, col: Int, who: Int): Int {
    for (r in ROWS - 1 downTo 0) if (b[r * COLS + col] == 0) { b[r * COLS + col] = who; return r }
    return -1
}

internal fun c4Win(b: IntArray, who: Int): Boolean {
    val d = listOf(intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(1, -1))
    for (r in 0 until ROWS) for (c in 0 until COLS) for (v in d) {
        var k = 0
        while (k < 4) {
            val rr = r + v[0] * k; val cc = c + v[1] * k
            if (rr !in 0 until ROWS || cc !in 0 until COLS || b[rr * COLS + cc] != who) break
            k++
        }
        if (k == 4) return true
    }
    return false
}

/** Bilgisayar hamlesi: kazanan hamle, rakibi engelle, aksi halde ortaya yakın sütun. */
internal fun c4Ai(b: IntArray): Int {
    val open = (0 until COLS).filter { b[it] == 0 }
    if (open.isEmpty()) return -1
    for (who in intArrayOf(2, 1)) for (c in open) {
        val t = b.copyOf(); c4Drop(t, c, who); if (c4Win(t, who)) return c
    }
    // rakibe kazandıran kareyi altına açan hamleden kaçın
    val safe = open.filter { c -> val t = b.copyOf(); c4Drop(t, c, 2); val c2 = (0 until COLS).filter { t[it] == 0 }; c2.none { x -> val u = t.copyOf(); c4Drop(u, x, 1); c4Win(u, 1) } }
    return (if (safe.isNotEmpty()) safe else open).minByOrNull { Math.abs(it - 3) }!!
}

@Composable
private fun ConnectFour() {
    val h = LocalTheme.current.hues
    val b = remember { mutableStateListOf<Int>().apply { repeat(COLS * ROWS) { add(0) } } }
    var res by remember { mutableIntStateOf(0) }   // 1 sen, 2 bilgisayar, 3 berabere
    fun reset() { for (i in b.indices) b[i] = 0; res = 0 }
    fun play(col: Int) {
        if (res != 0) return
        val t = b.toIntArray()
        if (c4Drop(t, col, 1) < 0) return
        if (c4Win(t, 1)) res = 1
        else {
            val ai = c4Ai(t)
            if (ai < 0) res = 3 else { c4Drop(t, ai, 2); if (c4Win(t, 2)) res = 2 else if ((0 until COLS).all { t[it] != 0 }) res = 3 }
        }
        for (i in t.indices) b[i] = t[i]
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(when (res) { 1 -> "Kazandın!"; 2 -> "Bilgisayar kazandı"; 3 -> "Berabere"; else -> "Sütun seç (sen kırmızısın)" }, color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (c in 0 until COLS) {
                FocusBox(Modifier.width(44.dp), RoundedCornerShape(12.dp), onClick = { play(c) }) { _ ->
                    Column(Modifier.padding(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (r in 0 until ROWS) {
                            val v = b[r * COLS + c]
                            Box(Modifier.size(34.dp).clip(CircleShape).background(when (v) { 1 -> Color(0xFFFF4D5E); 2 -> Color(0xFFFFD23F); else -> Color(0x22FFFFFF) }))
                        }
                    }
                }
            }
        }
        GlassButton("Yeni oyun", Icons.Rounded.Refresh) { reset() }
    }
}

// ───────────── Hafıza ─────────────
private val MEM_SYMS = listOf("★", "●", "▲", "■", "◆", "♥", "♣", "☀")

/** 8 çiftlik 16 kartlık deste; her sembol tam iki kez geçer. */
internal fun memDeck(rnd: java.util.Random = java.util.Random()): List<Int> =
    (0 until 8).flatMap { listOf(it, it) }.shuffled(rnd)

@Composable
private fun Memory() {
    val h = LocalTheme.current.hues
    var deck by remember { mutableStateOf(memDeck()) }
    val open = remember { mutableStateListOf<Int>() }
    val done = remember { mutableStateListOf<Int>() }
    var moves by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(open.size) {
        if (open.size == 2) {
            kotlinx.coroutines.delay(700)
            if (deck[open[0]] == deck[open[1]]) { done.add(open[0]); done.add(open[1]) }
            open.clear()
        }
    }
    fun reset() { deck = memDeck(); open.clear(); done.clear(); moves = 0 }
    fun pick(i: Int) {
        if (open.size >= 2 || i in open || i in done) return
        open.add(i); if (open.size == 2) moves++
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (done.size == 16) "Bitti! " + moves + " hamlede tamamladın" else "Hamle: " + moves + " • Eşleşen: " + done.size / 2 + "/8", color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        for (r in 0 until 4) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in 0 until 4) {
                    val i = r * 4 + c
                    val shown = i in open || i in done
                    FocusBox(Modifier.size(width = 70.dp, height = 56.dp), RoundedCornerShape(12.dp), selected = i in done, onClick = { pick(i) }) { _ ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(if (shown) MEM_SYMS[deck[i]] else "?", color = if (shown) h.a else Ink.muted, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        GlassButton("Yeni oyun", Icons.Rounded.Refresh) { reset() }
    }
}

@Composable
fun GamesPage(ui: UiCtx, onBack: () -> Unit) {
    var g by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Oyun odası", "Bilgisayara karşı • kumandayla oyna", onBack)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("XOX", Icons.Rounded.Apps, selected = g == 0) { g = 0 }
            GlassButton("Dört Taş", Icons.Rounded.Apps, selected = g == 1) { g = 1 }
            GlassButton("Hafıza", Icons.Rounded.Apps, selected = g == 2) { g = 2 }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { when (g) { 0 -> Xox(); 1 -> ConnectFour(); else -> Memory() } }
    }
}
