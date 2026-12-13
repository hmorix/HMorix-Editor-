package com.hmorix.editor.core.data

import android.content.Context
import com.hmorix.editor.core.model.NewsBrandingConfig
import com.hmorix.editor.core.model.NewsBrandingPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import java.util.UUID

/** Repository for reusable News Branding Presets (Background + Header + Footer + Looping Sound). */
class BrandingPresetRepository(context: Context) {

    private val store = AtomicJsonStore(
        context = context.applicationContext,
        fileName = "hmorix_branding_presets.json",
        serializer = ListSerializer(NewsBrandingPreset.serializer()),
        defaultValue = { emptyList() },
    )

    private val _presets = MutableStateFlow(BuiltInStudioCatalog.builtInPresets)
    val presets: Flow<List<NewsBrandingPreset>> = _presets.asStateFlow()

    suspend fun loadAll(): List<NewsBrandingPreset> {
        val custom = store.read()
        val combined = BuiltInStudioCatalog.builtInPresets + custom
        _presets.value = combined
        return combined
    }

    suspend fun saveCustomPreset(
        name: String,
        description: String,
        config: NewsBrandingConfig,
    ): NewsBrandingPreset {
        val id = UUID.randomUUID().toString()
        val preset = NewsBrandingPreset(
            id = id,
            name = name.trim().ifEmpty { "Custom News Preset" },
            description = description.trim(),
            isBuiltIn = false,
            createdAtEpochMs = System.currentTimeMillis(),
            config = config.copy(
                activePresetId = id,
                activePresetName = name.trim().ifEmpty { "Custom News Preset" },
            ),
        )
        val updatedCustom = listOf(preset) + store.read()
        store.write(updatedCustom)
        _presets.value = BuiltInStudioCatalog.builtInPresets + updatedCustom
        return preset
    }

    suspend fun deleteCustomPreset(presetId: String) {
        val updatedCustom = store.read().filterNot { it.id == presetId }
        store.write(updatedCustom)
        _presets.value = BuiltInStudioCatalog.builtInPresets + updatedCustom
    }
}
