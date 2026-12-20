package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ControlLayoutConfig
import com.example.data.model.EmulatorSettings
import com.example.data.model.GraphicsBackend
import com.example.data.model.PostShader
import com.example.data.model.PspModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ppssppDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ppsspp_settings"
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val GRID_VIEW = booleanPreferencesKey("grid_view")
        val BACKEND = stringPreferencesKey("backend")
        val RESOLUTION = intPreferencesKey("resolution")
        val FRAME_SKIP = intPreferencesKey("frame_skip")
        val AUTO_FRAME_SKIP = booleanPreferencesKey("auto_frame_skip")
        val POST_SHADER = stringPreferencesKey("post_shader")
        val SHOW_FPS = booleanPreferencesKey("show_fps")
        val FAST_MEMORY = booleanPreferencesKey("fast_memory")
        val PSP_MODEL = stringPreferencesKey("psp_model")
        val CPU_CLOCK = intPreferencesKey("cpu_clock")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val AUDIO_LATENCY = intPreferencesKey("audio_latency")
        val SHOW_TOUCH = booleanPreferencesKey("show_touch")
        val TOUCH_OPACITY = floatPreferencesKey("touch_opacity")
        val TOUCH_SCALE = floatPreferencesKey("touch_scale")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SHOW_ANALOG = booleanPreferencesKey("show_analog")
        val ANIMATE_BG = booleanPreferencesKey("animate_bg")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")

        // Touch layout offsets
        val DPAD_X = floatPreferencesKey("layout_dpad_x")
        val DPAD_Y = floatPreferencesKey("layout_dpad_y")
        val ANALOG_X = floatPreferencesKey("layout_analog_x")
        val ANALOG_Y = floatPreferencesKey("layout_analog_y")
        val BTNS_X = floatPreferencesKey("layout_btns_x")
        val BTNS_Y = floatPreferencesKey("layout_btns_y")
        val SHOULDERS_Y = floatPreferencesKey("layout_shoulders_y")
        val CENTER_Y = floatPreferencesKey("layout_center_y")
    }

    val settingsFlow: Flow<EmulatorSettings> = context.ppssppDataStore.data.map { prefs ->
        EmulatorSettings(
            themeId = prefs[Keys.THEME_ID] ?: "classic_blue",
            isGridView = prefs[Keys.GRID_VIEW] ?: true,
            backend = GraphicsBackend.fromId(prefs[Keys.BACKEND] ?: "vulkan"),
            renderingResolution = (prefs[Keys.RESOLUTION] ?: 2).coerceIn(1, 5),
            frameSkipping = (prefs[Keys.FRAME_SKIP] ?: 0).coerceIn(0, 4),
            autoFrameSkip = prefs[Keys.AUTO_FRAME_SKIP] ?: true,
            postShader = PostShader.fromId(prefs[Keys.POST_SHADER] ?: "off"),
            showFpsCounter = prefs[Keys.SHOW_FPS] ?: true,
            fastMemory = prefs[Keys.FAST_MEMORY] ?: true,
            pspModel = PspModel.fromId(prefs[Keys.PSP_MODEL] ?: "psp_2000"),
            cpuClockMhz = prefs[Keys.CPU_CLOCK] ?: 333,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            masterVolume = (prefs[Keys.MASTER_VOLUME] ?: 0.75f).coerceIn(0f, 1f),
            audioLatencyMs = prefs[Keys.AUDIO_LATENCY] ?: 24,
            showTouchControls = prefs[Keys.SHOW_TOUCH] ?: true,
            touchOpacity = (prefs[Keys.TOUCH_OPACITY] ?: 0.68f).coerceIn(0.2f, 1f),
            touchScale = (prefs[Keys.TOUCH_SCALE] ?: 1.0f).coerceIn(0.75f, 1.35f),
            hapticFeedback = prefs[Keys.HAPTICS] ?: true,
            showAnalogStick = prefs[Keys.SHOW_ANALOG] ?: true,
            animateBackground = prefs[Keys.ANIMATE_BG] ?: true,
            autoSaveOnExit = prefs[Keys.AUTO_SAVE] ?: false
        )
    }

    val layoutFlow: Flow<ControlLayoutConfig> = context.ppssppDataStore.data.map { prefs ->
        ControlLayoutConfig(
            dpadOffsetX = prefs[Keys.DPAD_X] ?: 0f,
            dpadOffsetY = prefs[Keys.DPAD_Y] ?: 0f,
            analogOffsetX = prefs[Keys.ANALOG_X] ?: 0f,
            analogOffsetY = prefs[Keys.ANALOG_Y] ?: 0f,
            buttonsOffsetX = prefs[Keys.BTNS_X] ?: 0f,
            buttonsOffsetY = prefs[Keys.BTNS_Y] ?: 0f,
            shouldersOffsetY = prefs[Keys.SHOULDERS_Y] ?: 0f,
            centerBarOffsetY = prefs[Keys.CENTER_Y] ?: 0f
        )
    }

    suspend fun updateSettings(transform: (EmulatorSettings) -> EmulatorSettings) {
        context.ppssppDataStore.edit { prefs ->
            val current = EmulatorSettings(
                themeId = prefs[Keys.THEME_ID] ?: "classic_blue",
                isGridView = prefs[Keys.GRID_VIEW] ?: true,
                backend = GraphicsBackend.fromId(prefs[Keys.BACKEND] ?: "vulkan"),
                renderingResolution = prefs[Keys.RESOLUTION] ?: 2,
                frameSkipping = prefs[Keys.FRAME_SKIP] ?: 0,
                autoFrameSkip = prefs[Keys.AUTO_FRAME_SKIP] ?: true,
                postShader = PostShader.fromId(prefs[Keys.POST_SHADER] ?: "off"),
                showFpsCounter = prefs[Keys.SHOW_FPS] ?: true,
                fastMemory = prefs[Keys.FAST_MEMORY] ?: true,
                pspModel = PspModel.fromId(prefs[Keys.PSP_MODEL] ?: "psp_2000"),
                cpuClockMhz = prefs[Keys.CPU_CLOCK] ?: 333,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.75f,
                audioLatencyMs = prefs[Keys.AUDIO_LATENCY] ?: 24,
                showTouchControls = prefs[Keys.SHOW_TOUCH] ?: true,
                touchOpacity = prefs[Keys.TOUCH_OPACITY] ?: 0.68f,
                touchScale = prefs[Keys.TOUCH_SCALE] ?: 1.0f,
                hapticFeedback = prefs[Keys.HAPTICS] ?: true,
                showAnalogStick = prefs[Keys.SHOW_ANALOG] ?: true,
                animateBackground = prefs[Keys.ANIMATE_BG] ?: true,
                autoSaveOnExit = prefs[Keys.AUTO_SAVE] ?: false
            )
            val next = transform(current)
            prefs[Keys.THEME_ID] = next.themeId
            prefs[Keys.GRID_VIEW] = next.isGridView
            prefs[Keys.BACKEND] = next.backend.id
            prefs[Keys.RESOLUTION] = next.renderingResolution
            prefs[Keys.FRAME_SKIP] = next.frameSkipping
            prefs[Keys.AUTO_FRAME_SKIP] = next.autoFrameSkip
            prefs[Keys.POST_SHADER] = next.postShader.id
            prefs[Keys.SHOW_FPS] = next.showFpsCounter
            prefs[Keys.FAST_MEMORY] = next.fastMemory
            prefs[Keys.PSP_MODEL] = next.pspModel.id
            prefs[Keys.CPU_CLOCK] = next.cpuClockMhz
            prefs[Keys.SOUND_ENABLED] = next.soundEnabled
            prefs[Keys.MASTER_VOLUME] = next.masterVolume
            prefs[Keys.AUDIO_LATENCY] = next.audioLatencyMs
            prefs[Keys.SHOW_TOUCH] = next.showTouchControls
            prefs[Keys.TOUCH_OPACITY] = next.touchOpacity
            prefs[Keys.TOUCH_SCALE] = next.touchScale
            prefs[Keys.HAPTICS] = next.hapticFeedback
            prefs[Keys.SHOW_ANALOG] = next.showAnalogStick
            prefs[Keys.ANIMATE_BG] = next.animateBackground
            prefs[Keys.AUTO_SAVE] = next.autoSaveOnExit
        }
    }

    suspend fun saveLayout(layout: ControlLayoutConfig) {
        context.ppssppDataStore.edit { prefs ->
            prefs[Keys.DPAD_X] = layout.dpadOffsetX
            prefs[Keys.DPAD_Y] = layout.dpadOffsetY
            prefs[Keys.ANALOG_X] = layout.analogOffsetX
            prefs[Keys.ANALOG_Y] = layout.analogOffsetY
            prefs[Keys.BTNS_X] = layout.buttonsOffsetX
            prefs[Keys.BTNS_Y] = layout.buttonsOffsetY
            prefs[Keys.SHOULDERS_Y] = layout.shouldersOffsetY
            prefs[Keys.CENTER_Y] = layout.centerBarOffsetY
        }
    }

    suspend fun resetDefaults() {
        context.ppssppDataStore.edit { it.clear() }
    }
}
