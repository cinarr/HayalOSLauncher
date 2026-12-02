package com.hayalos.launcher

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Çocuk süre sınırı. Bugünkü toplam uygulama süresi Android'in kullanım istatistiklerinden okunur (kullanıcı "Kullanım erişimi"ni vermelidir).
 * Süre dolunca HayalOS çocuk profilinde yeni uygulama açmayı engeller; zaten açık olan uygulamayı durdurmaz.
 */
object Kids {
    val limits = listOf(0, 15, 30, 60, 90, 120)
    var limit by mutableIntStateOf(0)
    var extra by mutableIntStateOf(0)
    var used by mutableIntStateOf(0)

    private fun g(ctx: Context) = ctx.getSharedPreferences("hayalos_global", Context.MODE_PRIVATE)
    private fun day() = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    fun load(ctx: Context) { limit = g(ctx).getInt("kids_limit", 0); extra = g(ctx).getInt("kids_extra_" + day(), 0) }
    fun setLimit(ctx: Context, v: Int) { limit = v; g(ctx).edit().putInt("kids_limit", v).apply() }
    fun addExtra(ctx: Context, m: Int) { extra += m; g(ctx).edit().putInt("kids_extra_" + day(), extra).apply() }

    fun hasAccess(ctx: Context): Boolean = try {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_ALLOWED
    } catch (_: Exception) { false }

    /** Bugün (gece yarısından beri) HayalOS dışındaki uygulamaların ön planda kaldığı dakika. */
    fun usedMinutes(ctx: Context): Int = try {
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val start = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val m = usm.queryAndAggregateUsageStats(start, System.currentTimeMillis())
        (m.filterKeys { it != ctx.packageName }.values.sumOf { it.totalTimeInForeground } / 60_000L).toInt()
    } catch (_: Exception) { 0 }

    fun exceeded(ctx: Context): Boolean = limit > 0 && hasAccess(ctx) && used >= limit + extra
}
