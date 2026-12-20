package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class GameFormat(val badge: String) {
    ISO("ISO"),
    CSO("CSO"),
    PBP("PBP"),
    ELF("ELF"),
    CHD("CHD"),
    HOMEBREW("HBR");

    companion object {
        fun fromExtension(ext: String): GameFormat = when (ext.lowercase()) {
            "iso" -> ISO
            "cso" -> CSO
            "pbp" -> PBP
            "elf" -> ELF
            "chd" -> CHD
            else -> ISO
        }
    }
}

enum class HomebrewType(val id: String, val subtitle: String, val genre: String) {
    VECTOR_BREAKOUT("vector_breakout", "High-speed plasma brick breaker", "Arcade • 60 FPS"),
    STARFIELD_DRIFT("starfield_drift", "Delta fighter gate runner", "Action • 60 FPS"),
    VOXEL_CUBE("voxel_cube", "3D wireframe & shading stress test", "Demo • GPU Bench"),
    RETRO_SNAKE("retro_snake", "Cyber grid circuit serpent", "Classic • 60 FPS");

    companion object {
        fun fromId(id: String?): HomebrewType? = entries.firstOrNull { it.id == id }
    }
}

@Entity(tableName = "games")
data class GameEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val discId: String,
    val format: String,
    val uriString: String,
    val fileSizeBytes: Long,
    val isHomebrew: Boolean = false,
    val homebrewId: String? = null,
    val region: String = "WORLD",
    val category: String = "UG",
    val genre: String = "PSP Disc Image",
    val isFavorite: Boolean = false,
    val lastPlayedMs: Long = 0L,
    val totalPlaySeconds: Long = 0L,
    val highScore: Int = 0,
    val headerVerified: Boolean = false,
    val addedAtMs: Long = System.currentTimeMillis(),
    // Per-game override flags
    val customBackend: String? = null,
    val customResolution: Int? = null,
    val customFrameSkip: Int? = null,
    val customShader: String? = null
)

@Entity(tableName = "save_states")
data class SaveStateSlot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameId: Long,
    val slotNumber: Int, // 1..5
    val stateJson: String,
    val score: Int,
    val level: Int,
    val label: String,
    val savedAtMs: Long = System.currentTimeMillis()
)

enum class LibraryTab(val label: String) {
    RECENT("Recent"),
    GAMES("Games"),
    HOMEBREW("Homebrew")
}

enum class GraphicsBackend(val id: String, val label: String) {
    VULKAN("vulkan", "Vulkan"),
    OPENGL("opengl", "OpenGL ES 3.2");

    companion object {
        fun fromId(id: String): GraphicsBackend = entries.firstOrNull { it.id == id } ?: VULKAN
    }
}

enum class PspModel(val id: String, val label: String) {
    PSP_1000("psp_1000", "PSP-1000 (32 MB RAM)"),
    PSP_2000_3000("psp_2000", "PSP-2000/3000 (64 MB RAM)");

    companion object {
        fun fromId(id: String): PspModel = entries.firstOrNull { it.id == id } ?: PSP_2000_3000
    }
}

enum class PostShader(val id: String, val label: String) {
    OFF("off", "Off (Native)"),
    FXAA("fxaa", "FXAA Antialiasing"),
    CRT_SCANLINE("crt", "CRT Scanlines"),
    SHARPEN("sharpen", "Natural Sharpen"),
    VIGNETTE("vignette", "LCD3x Matrix");

    companion object {
        fun fromId(id: String): PostShader = entries.firstOrNull { it.id == id } ?: OFF
    }
}

data class EmulatorSettings(
    val themeId: String = "classic_blue",
    val isGridView: Boolean = true,
    val backend: GraphicsBackend = GraphicsBackend.VULKAN,
    val renderingResolution: Int = 2, // 1x..5x PSP
    val frameSkipping: Int = 0, // 0..4
    val autoFrameSkip: Boolean = true,
    val postShader: PostShader = PostShader.OFF,
    val showFpsCounter: Boolean = true,
    val fastMemory: Boolean = true,
    val pspModel: PspModel = PspModel.PSP_2000_3000,
    val cpuClockMhz: Int = 333, // 222, 333, 444, 600
    val soundEnabled: Boolean = true,
    val masterVolume: Float = 0.75f,
    val audioLatencyMs: Int = 24,
    val showTouchControls: Boolean = true,
    val touchOpacity: Float = 0.68f,
    val touchScale: Float = 1.0f,
    val hapticFeedback: Boolean = true,
    val showAnalogStick: Boolean = true,
    val animateBackground: Boolean = true,
    val autoSaveOnExit: Boolean = false
)

data class ControlLayoutConfig(
    val dpadOffsetX: Float = 0f,
    val dpadOffsetY: Float = 0f,
    val analogOffsetX: Float = 0f,
    val analogOffsetY: Float = 0f,
    val buttonsOffsetX: Float = 0f,
    val buttonsOffsetY: Float = 0f,
    val shouldersOffsetY: Float = 0f,
    val centerBarOffsetY: Float = 0f
)

data class ParsedRomInfo(
    val title: String,
    val discId: String,
    val format: GameFormat,
    val fileSizeBytes: Long,
    val region: String,
    val category: String,
    val headerVerified: Boolean
)
