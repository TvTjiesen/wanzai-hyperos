package com.muyao.wanzaihyperos.ui.home

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import com.muyao.wanzaihyperos.data.AppearanceSettings

data class HomePreviewSnapshotKey(
    val appearance: AppearanceSettings,
    val wallpaperRevision: Int = 0,
)

object HomePreviewSnapshotStore {
    private val _bitmap = mutableStateOf<ImageBitmap?>(null)
    private val _key = mutableStateOf<HomePreviewSnapshotKey?>(null)

    val bitmap: State<ImageBitmap?> get() = _bitmap
    val key: State<HomePreviewSnapshotKey?> get() = _key

    fun update(bitmap: ImageBitmap, key: HomePreviewSnapshotKey) {
        _bitmap.value = bitmap
        _key.value = key
    }

    fun clear() {
        _bitmap.value = null
        _key.value = null
    }
}
