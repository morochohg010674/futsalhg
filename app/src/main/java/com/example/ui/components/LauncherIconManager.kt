package com.example.ui.components

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.annotation.DrawableRes
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.R
import kotlin.math.min

enum class LauncherIconPreset(
    val id: String,
    val label: String,
    val aliasClassName: String,
    @DrawableRes val previewRes: Int
) {
    DEFAULT(
        id = "default",
        label = "Esmeralda",
        aliasClassName = "com.example.LauncherDefault",
        previewRes = R.drawable.app_icon_futsal
    ),
    BLUE(
        id = "blue",
        label = "Azul",
        aliasClassName = "com.example.LauncherBlue",
        previewRes = R.drawable.app_icon_futsal_blue
    ),
    CRIMSON(
        id = "crimson",
        label = "Rojo",
        aliasClassName = "com.example.LauncherCrimson",
        previewRes = R.drawable.app_icon_futsal_crimson
    ),
    GOLD(
        id = "gold",
        label = "Negro Oro",
        aliasClassName = "com.example.LauncherGold",
        previewRes = R.drawable.app_icon_futsal_gold
    );

    companion object {
        fun fromId(id: String?): LauncherIconPreset =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

object LauncherIconManager {

    const val CUSTOM_SHORTCUT_ID = "futsalhg_sub9_custom_home_icon"
    private const val ADAPTIVE_ICON_PX = 216
    private const val ADAPTIVE_SAFE_INSET_PX = 34f

    fun getCurrentPreset(context: Context): LauncherIconPreset {
        return try {
            val pm = context.packageManager
            val pkg = context.packageName
            for (preset in LauncherIconPreset.entries) {
                val state = pm.getComponentEnabledSetting(ComponentName(pkg, preset.aliasClassName))
                if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                    return preset
                }
            }
            LauncherIconPreset.fromId(AppLogoCache.loadIconPreset(context))
        } catch (_: Exception) {
            LauncherIconPreset.fromId(AppLogoCache.loadIconPreset(context))
        }
    }

    fun applyPreset(context: Context, target: LauncherIconPreset): Boolean {
        AppLogoCache.saveIconPreset(context, target.id)
        return try {
            val pm = context.packageManager
            val pkg = context.packageName

            // Enable target alias first so there is always an active LAUNCHER component
            pm.setComponentEnabledSetting(
                ComponentName(pkg, target.aliasClassName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            for (preset in LauncherIconPreset.entries) {
                if (preset != target) {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, preset.aliasClassName),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    internal fun calculateAdaptiveSafeRect(sourceWidth: Int, sourceHeight: Int): RectF {
        val maxArea = ADAPTIVE_ICON_PX - ADAPTIVE_SAFE_INSET_PX * 2f
        val safeW = sourceWidth.coerceAtLeast(1)
        val safeH = sourceHeight.coerceAtLeast(1)
        val scale = min(maxArea / safeW, maxArea / safeH)
        val drawW = safeW * scale
        val drawH = safeH * scale
        val left = (ADAPTIVE_ICON_PX - drawW) / 2f
        val top = (ADAPTIVE_ICON_PX - drawH) / 2f
        return RectF(left, top, left + drawW, top + drawH)
    }

    fun createAdaptiveShortcutBitmap(
        source: Bitmap,
        backgroundColor: Int = Color.WHITE
    ): Bitmap {
        val output = Bitmap.createBitmap(ADAPTIVE_ICON_PX, ADAPTIVE_ICON_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(backgroundColor)

        val dest = calculateAdaptiveSafeRect(source.width, source.height)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, null, dest, paint)
        return output
    }

    fun buildCustomLauncherShortcut(
        context: Context,
        logoBase64: String,
        preset: LauncherIconPreset,
        appName: String = DEFAULT_APP_DISPLAY_NAME
    ): ShortcutInfoCompat? {
        val customBmp = TeamCrestImageHelper.decodeCrestBitmap(logoBase64)
        val rawBmp = customBmp
            ?: BitmapFactory.decodeResource(context.resources, preset.previewRes)
            ?: return null
        val iconBitmap = if (customBmp != null) {
            createAdaptiveShortcutBitmap(rawBmp, Color.WHITE)
        } else {
            createAdaptiveShortcutBitmap(rawBmp, Color.parseColor("#09331F"))
        }
        val cleanLabel = appName.trim().take(30).ifBlank { DEFAULT_APP_DISPLAY_NAME }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(context.packageName)
            }
        return ShortcutInfoCompat.Builder(context, CUSTOM_SHORTCUT_ID)
            .setShortLabel(cleanLabel)
            .setLongLabel(cleanLabel)
            .setIcon(IconCompat.createWithAdaptiveBitmap(iconBitmap))
            .setIntent(launchIntent)
            .build()
    }

    fun isCustomShortcutPinned(context: Context): Boolean {
        return try {
            ShortcutManagerCompat.getShortcuts(context, ShortcutManagerCompat.FLAG_MATCH_PINNED)
                .any { it.id == CUSTOM_SHORTCUT_ID }
        } catch (_: Exception) {
            false
        }
    }

    fun updatePinnedCustomShortcutIfPresent(
        context: Context,
        logoBase64: String,
        preset: LauncherIconPreset,
        appName: String = DEFAULT_APP_DISPLAY_NAME
    ): Boolean {
        return try {
            if (!isCustomShortcutPinned(context)) return false
            val shortcut = buildCustomLauncherShortcut(context, logoBase64, preset, appName) ?: return false
            ShortcutManagerCompat.updateShortcuts(context, listOf(shortcut))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun requestPinCustomShortcut(
        context: Context,
        logoBase64: String,
        preset: LauncherIconPreset,
        appName: String = DEFAULT_APP_DISPLAY_NAME
    ): Boolean {
        return try {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
            val shortcut = buildCustomLauncherShortcut(context, logoBase64, preset, appName) ?: return false
            if (isCustomShortcutPinned(context)) {
                ShortcutManagerCompat.updateShortcuts(context, listOf(shortcut))
                true
            } else {
                ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            }
        } catch (_: Exception) {
            false
        }
    }
}
