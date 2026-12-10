package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.core.AvatarImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object DrawableBitmapCache {
    private val cache = LruCache<String, ImageBitmap>(32)

    fun get(key: String): ImageBitmap? = synchronized(cache) {
        cache.get(key)
    }

    fun put(key: String, bitmap: ImageBitmap) {
        synchronized(cache) {
            cache.put(key, bitmap)
        }
    }
}

suspend fun preloadDrawableBitmap(
    context: android.content.Context,
    @DrawableRes resId: Int,
    customPhotoKey: String? = null,
) = withContext(Dispatchers.IO) {
    val hasCustom = !customPhotoKey.isNullOrBlank() && AvatarImageStore.hasPhoto(context, customPhotoKey)
    val cacheKey = if (hasCustom && customPhotoKey != null) {
        val version = AvatarImageStore.versions.value[customPhotoKey] ?: 0L
        "slot:$customPhotoKey:$version"
    } else {
        "res:$resId"
    }
    if (DrawableBitmapCache.get(cacheKey) != null) return@withContext
    val decoded = runCatching {
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        if (hasCustom && customPhotoKey != null) {
            val file = AvatarImageStore.peekPhotoFile(context, customPhotoKey)
            if (file.exists() && file.length() > 0L) {
                BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
            } else {
                BitmapFactory.decodeResource(context.resources, resId, options)?.asImageBitmap()
            }
        } else {
            BitmapFactory.decodeResource(context.resources, resId, options)?.asImageBitmap()
        }
    }.getOrNull()
    if (decoded != null) {
        DrawableBitmapCache.put(cacheKey, decoded)
    }
}

@Composable
fun AsyncDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    AsyncAvatarImage(
        customPhotoKey = null,
        fallbackResId = resId,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        classicIntenseVignette = false,
    )
}

@Composable
fun AsyncAvatarImage(
    customPhotoKey: String?,
    @DrawableRes fallbackResId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    classicIntenseVignette: Boolean = false,
) {
    val vignetteModifier = if (classicIntenseVignette) {
        modifier.drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0x5522050B),
                        Color(0xAA07080F),
                    ),
                )
            )
        }
    } else {
        modifier
    }

    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(id = fallbackResId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = vignetteModifier,
        )
        return
    }

    val context = LocalContext.current
    val versions by AvatarImageStore.versions.collectAsState()
    val hasCustomPhoto = AvatarImageStore.rememberHasPhoto(customPhotoKey)
    val photoVersion = if (customPhotoKey != null) versions[customPhotoKey] ?: 0L else 0L

    val cacheKey = if (hasCustomPhoto && customPhotoKey != null) {
        "slot:$customPhotoKey:$photoVersion"
    } else {
        "res:$fallbackResId"
    }

    var imageBitmap by remember(cacheKey) { mutableStateOf(DrawableBitmapCache.get(cacheKey)) }

    LaunchedEffect(cacheKey) {
        if (imageBitmap == null) {
            val decoded = withContext(Dispatchers.IO) {
                DrawableBitmapCache.get(cacheKey) ?: runCatching {
                    val options = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    if (hasCustomPhoto && customPhotoKey != null) {
                        val customFile = AvatarImageStore.peekPhotoFile(context, customPhotoKey)
                        if (customFile.exists() && customFile.length() > 0L) {
                            BitmapFactory.decodeFile(customFile.absolutePath, options)?.asImageBitmap()
                        } else {
                            BitmapFactory.decodeResource(context.resources, fallbackResId, options)?.asImageBitmap()
                        }
                    } else {
                        BitmapFactory.decodeResource(context.resources, fallbackResId, options)?.asImageBitmap()
                    }
                }.getOrNull()?.also { bmp ->
                    DrawableBitmapCache.put(cacheKey, bmp)
                }
            }
            if (decoded != null) {
                imageBitmap = decoded
            }
        }
    }

    val activeBitmap = imageBitmap
    if (activeBitmap != null) {
        Image(
            bitmap = activeBitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = vignetteModifier,
        )
    } else {
        Box(
            modifier = vignetteModifier
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .then(
                    if (contentDescription != null) {
                        Modifier.semantics { this.contentDescription = contentDescription }
                    } else {
                        Modifier
                    }
                ),
        )
    }
}
