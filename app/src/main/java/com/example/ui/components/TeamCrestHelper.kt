package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import com.example.data.model.AppThemeConfig
import com.example.data.model.AppThemeMode
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object TeamCrestImageHelper {
    private const val MAX_CREST_DIMENSION_PX = 160
    private const val MAX_BASE64_CHARS = 75_000

    private val bitmapCache = object : LruCache<String, Bitmap>(64) {}

    fun encodeCrestUriToBase64(context: Context, uri: Uri): String? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (
                bounds.outWidth / sampleSize > MAX_CREST_DIMENSION_PX * 2 ||
                bounds.outHeight / sampleSize > MAX_CREST_DIMENSION_PX * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scaled = scaleDownToFit(decoded, MAX_CREST_DIMENSION_PX)
            if (scaled !== decoded) {
                decoded.recycle()
            }

            // Try PNG first to preserve transparent backgrounds; fall back to JPEG if too large
            val pngBytes = ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
            val pngBase64 = Base64.encodeToString(pngBytes, Base64.NO_WRAP)
            if (pngBase64.length <= MAX_BASE64_CHARS) {
                scaled.recycle()
                return pngBase64
            }

            var quality = 85
            while (quality >= 40) {
                val jpgBytes = ByteArrayOutputStream().use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    out.toByteArray()
                }
                val jpgBase64 = Base64.encodeToString(jpgBytes, Base64.NO_WRAP)
                if (jpgBase64.length <= MAX_BASE64_CHARS) {
                    scaled.recycle()
                    return jpgBase64
                }
                quality -= 15
            }

            scaled.recycle()
            null
        } catch (_: Exception) {
            null
        }
    }

    fun decodeCrestBitmap(crestBase64: String): Bitmap? {
        if (crestBase64.isBlank()) return null
        val cacheKey = "${crestBase64.length}_${crestBase64.hashCode()}"
        bitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        return try {
            val bytes = Base64.decode(crestBase64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            bitmapCache.put(cacheKey, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun decodeCrestImageBitmap(crestBase64: String): ImageBitmap? {
        return decodeCrestBitmap(crestBase64)?.asImageBitmap()
    }

    fun decodeAppLogoOrDefault(context: Context, logoBase64: String): Bitmap? {
        decodeCrestBitmap(logoBase64)?.let { return it }
        val preset = LauncherIconManager.getCurrentPreset(context)
        val defaultKey = "default_app_logo_${preset.id}"
        bitmapCache.get(defaultKey)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        return try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            val bmp = BitmapFactory.decodeResource(context.resources, preset.previewRes, opts)
                ?: return null
            val scaled = scaleDownToFit(bmp, 192)
            if (scaled !== bmp) bmp.recycle()
            bitmapCache.put(defaultKey, scaled)
            scaled
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownToFit(source: Bitmap, maxDim: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxDim && h <= maxDim) return source
        val ratio = maxDim.toFloat() / max(w, h).toFloat()
        val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}

const val DEFAULT_APP_DISPLAY_NAME = "FUTSALHG"

object AppLogoCache {
    private const val PREFS_NAME = "futsalhg_branding"
    private const val KEY_APP_LOGO = "app_logo_base64"
    private const val KEY_APP_NAME = "app_display_name"
    private const val KEY_ICON_PRESET = "app_icon_preset"
    private const val KEY_THEME_MODE = "app_theme_mode"
    private const val KEY_PRIMARY_HEX = "app_theme_primary_hex"
    private const val KEY_SECONDARY_HEX = "app_theme_secondary_hex"
    private const val KEY_BACKGROUND_HEX = "app_theme_background_hex"

    fun load(context: Context): String {
        return try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_APP_LOGO, "")
                .orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    fun save(context: Context, logoBase64: String) {
        try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_APP_LOGO, logoBase64)
                .apply()
        } catch (_: Exception) {
            // Ignore preference write failure
        }
    }

    fun loadAppName(context: Context): String {
        return try {
            val saved = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_APP_NAME, DEFAULT_APP_DISPLAY_NAME)
                .orEmpty()
                .trim()
            if (saved.isBlank() || saved.equals("futsalhg sub 9", ignoreCase = true)) {
                DEFAULT_APP_DISPLAY_NAME
            } else {
                saved
            }
        } catch (_: Exception) {
            DEFAULT_APP_DISPLAY_NAME
        }
    }

    fun saveAppName(context: Context, appName: String) {
        val clean = appName.trim().take(30).ifBlank { DEFAULT_APP_DISPLAY_NAME }
        try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_APP_NAME, clean)
                .apply()
        } catch (_: Exception) {
            // Ignore preference write failure
        }
    }

    fun loadIconPreset(context: Context): String {
        return try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_ICON_PRESET, LauncherIconPreset.DEFAULT.id)
                .orEmpty()
                .ifBlank { LauncherIconPreset.DEFAULT.id }
        } catch (_: Exception) {
            LauncherIconPreset.DEFAULT.id
        }
    }

    fun saveIconPreset(context: Context, presetId: String) {
        try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ICON_PRESET, presetId)
                .apply()
        } catch (_: Exception) {
            // Ignore preference write failure
        }
    }

    fun loadThemeConfig(context: Context): AppThemeConfig {
        return try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            AppThemeConfig(
                themeMode = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name).orEmpty(),
                primaryColorHex = prefs.getString(KEY_PRIMARY_HEX, AppThemeConfig.DEFAULT_PRIMARY_HEX).orEmpty(),
                secondaryColorHex = prefs.getString(KEY_SECONDARY_HEX, AppThemeConfig.DEFAULT_SECONDARY_HEX).orEmpty(),
                backgroundColorHex = prefs.getString(KEY_BACKGROUND_HEX, "").orEmpty()
            ).sanitized()
        } catch (_: Exception) {
            AppThemeConfig()
        }
    }

    fun saveThemeConfig(context: Context, config: AppThemeConfig) {
        val clean = config.sanitized()
        try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME_MODE, clean.themeMode)
                .putString(KEY_PRIMARY_HEX, clean.primaryColorHex)
                .putString(KEY_SECONDARY_HEX, clean.secondaryColorHex)
                .putString(KEY_BACKGROUND_HEX, clean.backgroundColorHex)
                .apply()
        } catch (_: Exception) {
            // Ignore preference write failure
        }
    }
}
