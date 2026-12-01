package com.hayalos.launcher

import android.content.Context
import android.os.Process
import android.os.SystemClock

/** Açılış süresi ölçümü ve açılış animasyonunu atlama. */
object Perf {
    var firstFrameMs = 0L
    var appsMs = 0L
    var skipBoot: (() -> Unit)? = null
    private var recorded = false

    /** İşlem başladığından ilk ekran karesine kadar geçen süre. */
    fun recordFirstFrame(ctx: Context) {
        if (recorded) return
        recorded = true
        firstFrameMs = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
        val g = ctx.getSharedPreferences("hayalos_global", Context.MODE_PRIVATE)
        g.edit().putLong("perf.last", firstFrameMs).putLong("perf.sum", g.getLong("perf.sum", 0L) + firstFrameMs)
            .putInt("perf.n", g.getInt("perf.n", 0) + 1).putLong("perf.best", minOf(g.getLong("perf.best", Long.MAX_VALUE), firstFrameMs)).apply()
    }

    fun stats(ctx: Context): Triple<Long, Long, Int> {
        val g = ctx.getSharedPreferences("hayalos_global", Context.MODE_PRIVATE)
        val n = g.getInt("perf.n", 0)
        return Triple(g.getLong("perf.last", 0L), if (n > 0) g.getLong("perf.sum", 0L) / n else 0L, n)
    }
}
