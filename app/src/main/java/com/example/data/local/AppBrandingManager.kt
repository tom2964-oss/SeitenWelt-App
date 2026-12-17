package com.example.data.local

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

enum class LauncherIconVariant(
    val id: String,
    val label: String,
    val subtitle: String,
    val componentClassName: String,
    val accentColor: Color,
    @param:DrawableRes val previewDrawableRes: Int
) {
    DEFAULT(
        id = "default",
        label = "Klassik Blau",
        subtitle = "Original-Logo",
        componentClassName = "com.example.MainActivityDefault",
        accentColor = Color(0xFF1D4ED8),
        previewDrawableRes = R.drawable.app_icon_art
    ),
    EMERALD(
        id = "emerald",
        label = "Smaragd-Glück",
        subtitle = "Kleeblatt-Icon",
        componentClassName = "com.example.MainActivityEmerald",
        accentColor = Color(0xFF059669),
        previewDrawableRes = R.drawable.ic_launcher_variant_emerald
    ),
    GOLD(
        id = "gold",
        label = "Gold-Amber",
        subtitle = "Stern-Emblem",
        componentClassName = "com.example.MainActivityGold",
        accentColor = Color(0xFFD97706),
        previewDrawableRes = R.drawable.ic_launcher_variant_gold
    ),
    CRIMSON(
        id = "crimson",
        label = "Rubin-Nacht",
        subtitle = "Globus-Icon",
        componentClassName = "com.example.MainActivityCrimson",
        accentColor = Color(0xFFBE123C),
        previewDrawableRes = R.drawable.ic_launcher_variant_crimson
    );

    companion object {
        fun fromId(id: String?): LauncherIconVariant =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

object AppBrandingManager {
    private const val PREFS_NAME = "seitenwelt_logo_prefs"
    private const val KEY_LOGO_PATH = "custom_logo_path"
    private const val KEY_ICON_VARIANT = "launcher_icon_variant"
    private const val LOGO_FILE_NAME = "custom_app_logo.jpg"
    private const val LOGO_MAX_DIM_PX = 512

    private val _logoVersion = MutableStateFlow(0)
    val logoVersion: StateFlow<Int> = _logoVersion.asStateFlow()

    private val _activeVariant = MutableStateFlow(LauncherIconVariant.DEFAULT)
    val activeVariant: StateFlow<LauncherIconVariant> = _activeVariant.asStateFlow()

    fun getSelectedVariant(context: Context): LauncherIconVariant {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedId = prefs.getString(KEY_ICON_VARIANT, null)
        val variant = if (savedId != null) {
            LauncherIconVariant.fromId(savedId)
        } else {
            detectEnabledVariant(context)
        }
        _activeVariant.value = variant
        return variant
    }

    private fun detectEnabledVariant(context: Context): LauncherIconVariant {
        val pm = context.packageManager
        for (variant in LauncherIconVariant.entries) {
            try {
                val component = ComponentName(context.packageName, variant.componentClassName)
                val state = pm.getComponentEnabledSetting(component)
                if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                    return variant
                }
            } catch (_: Throwable) {
                // Ignorieren (z. B. in Unit-Tests)
            }
        }
        return LauncherIconVariant.DEFAULT
    }

    fun setLauncherIconVariant(context: Context, variant: LauncherIconVariant) {
        val pm = context.packageManager
        for (entry in LauncherIconVariant.entries) {
            try {
                val component = ComponentName(context.packageName, entry.componentClassName)
                val desiredState = if (entry == variant) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                pm.setComponentEnabledSetting(
                    component,
                    desiredState,
                    PackageManager.DONT_KILL_APP
                )
            } catch (_: Throwable) {
                // Ignorieren, falls Komponente in Testumgebung nicht registriert ist
            }
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ICON_VARIANT, variant.id)
            .apply()

        _activeVariant.value = variant
        _logoVersion.value += 1
    }

    suspend fun loadCustomLogoBitmap(context: Context): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedPath = prefs.getString(KEY_LOGO_PATH, null)?.takeIf { it.isNotBlank() }
                ?: return@withContext null
            val file = File(savedPath)
            if (!file.exists()) return@withContext null
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun saveCustomLogoFromUri(context: Context, uri: Uri): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val decoded: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val width = info.size.width
                    val height = info.size.height
                    val maxSide = maxOf(width, height)
                    if (maxSide > LOGO_MAX_DIM_PX && maxSide > 0) {
                        val scale = LOGO_MAX_DIM_PX.toFloat() / maxSide.toFloat()
                        decoder.setTargetSize(
                            (width * scale).toInt().coerceAtLeast(1),
                            (height * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                var inSampleSize = 1
                val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                while (maxSide / inSampleSize > LOGO_MAX_DIM_PX) {
                    inSampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null
            }

            val destFile = File(context.filesDir, LOGO_FILE_NAME)
            FileOutputStream(destFile).use { out ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 92, out)
                out.flush()
            }

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LOGO_PATH, destFile.absolutePath)
                .apply()

            _logoVersion.value += 1
            decoded.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun clearCustomLogo(context: Context) = withContext(Dispatchers.IO) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LOGO_PATH)
                .apply()
            val file = File(context.filesDir, LOGO_FILE_NAME)
            if (file.exists()) {
                file.delete()
            }
            _logoVersion.value += 1
        } catch (_: Throwable) {
            // Ignorieren
        }
    }
}
