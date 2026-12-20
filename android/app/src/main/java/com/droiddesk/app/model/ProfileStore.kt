package com.droiddesk.app.model

import android.content.Context
import org.json.JSONArray
import java.util.UUID

/** 使用 SharedPreferences 持久化电脑列表和全局设置。 */
object ProfileStore {
    private const val PREFS = "droiddesk_rdp_prefs"
    private const val KEY_PCS = "pcs"
    private const val KEY_DEFAULT_QUALITY = "default_quality"
    private const val KEY_SHOW_STATS = "show_stats"
    private const val KEY_KEEP_AWAKE = "keep_awake"
    private const val KEY_CLIPBOARD = "clipboard"
    private const val KEY_INVERT_SCROLL = "invert_scroll"
    private const val KEY_PHYSICAL_DEVICE_LAYOUT = "physical_device_layout"

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadProfiles(ctx: Context): MutableList<PcProfile> {
        val out = mutableListOf<PcProfile>()
        val raw = prefs(ctx).getString(KEY_PCS, null) ?: return out
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val p = PcProfile.fromJson(o)
                if (p.host.isNotBlank() && p.id.isNotBlank()) out.add(p)
            }
        } catch (_: Exception) {
            // 数据损坏时忽略，避免启动闪退
        }
        return out
    }

    fun saveProfiles(ctx: Context, list: List<PcProfile>) {
        val arr = JSONArray()
        for (p in list) arr.put(p.toJson())
        prefs(ctx).edit().putString(KEY_PCS, arr.toString()).apply()
    }

    fun addOrUpdate(ctx: Context, profile: PcProfile) {
        val list = loadProfiles(ctx)
        val idx = list.indexOfFirst { it.id == profile.id }
        if (idx >= 0) list[idx] = profile else list.add(profile)
        saveProfiles(ctx, list)
    }

    fun delete(ctx: Context, id: String) {
        val list = loadProfiles(ctx)
        list.removeAll { it.id == id }
        saveProfiles(ctx, list)
    }

    fun getById(ctx: Context, id: String): PcProfile? = loadProfiles(ctx).firstOrNull { it.id == id }

    fun newId(): String = UUID.randomUUID().toString()

    // ---- 全局设置 ----
    fun defaultQuality(ctx: Context): String {
        val v = prefs(ctx).getString(KEY_DEFAULT_QUALITY, "balanced") ?: "balanced"
        return if (v in PcProfile.QUALITIES) v else "balanced"
    }

    fun setDefaultQuality(ctx: Context, v: String) {
        prefs(ctx).edit().putString(KEY_DEFAULT_QUALITY, if (v in PcProfile.QUALITIES) v else "balanced").apply()
    }

    fun showStats(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_SHOW_STATS, false)

    fun setShowStats(ctx: Context, v: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_SHOW_STATS, v).apply()
    }

    fun keepAwake(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_KEEP_AWAKE, true)

    fun setKeepAwake(ctx: Context, v: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_KEEP_AWAKE, v).apply()
    }

    fun clipboardEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_CLIPBOARD, true)

    fun setClipboardEnabled(ctx: Context, v: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_CLIPBOARD, v).apply()
    }

    fun invertScroll(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_INVERT_SCROLL, false)

    fun setInvertScroll(ctx: Context, v: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_INVERT_SCROLL, v).apply()
    }

    fun physicalDeviceLayout(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_PHYSICAL_DEVICE_LAYOUT, false)

    fun setPhysicalDeviceLayout(ctx: Context, v: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_PHYSICAL_DEVICE_LAYOUT, v).apply()
    }
}