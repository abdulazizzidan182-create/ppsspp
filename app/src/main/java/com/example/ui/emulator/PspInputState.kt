package com.example.ui.emulator

data class PspInputState(
    val up: Boolean = false,
    val down: Boolean = false,
    val left: Boolean = false,
    val right: Boolean = false,
    val cross: Boolean = false,
    val circle: Boolean = false,
    val square: Boolean = false,
    val triangle: Boolean = false,
    val lTrigger: Boolean = false,
    val rTrigger: Boolean = false,
    val start: Boolean = false,
    val select: Boolean = false,
    val analogX: Float = 0f, // -1f..1f
    val analogY: Float = 0f  // -1f..1f
) {
    val moveX: Float
        get() = when {
            left && !right -> -1f
            right && !left -> 1f
            else -> analogX
        }

    val moveY: Float
        get() = when {
            up && !down -> -1f
            down && !up -> 1f
            else -> analogY
        }
}
