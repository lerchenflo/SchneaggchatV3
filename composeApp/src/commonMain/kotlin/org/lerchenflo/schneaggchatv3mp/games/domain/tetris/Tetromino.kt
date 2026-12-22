package org.lerchenflo.schneaggchatv3mp.games.domain.tetris

enum class TetrominoType {
    I, J, L, O, S, T, Z
}

data class Tetromino(
    val type: TetrominoType,
    val rotation: Int = 0, // 0, 1, 2, 3
) {
    fun rotated(): Tetromino = copy(rotation = (rotation + 1) % 4)

    /** List of (row, col) offsets relative to the pivot. */
    fun getShape(): List<Pair<Int, Int>> {
        return when (type) {
            TetrominoType.I -> when (rotation % 2) {
                0 -> listOf(0 to -1, 0 to 0, 0 to 1, 0 to 2)
                else -> listOf(-1 to 1, 0 to 1, 1 to 1, 2 to 1)
            }
            TetrominoType.J -> when (rotation % 4) {
                0 -> listOf(-1 to -1, 0 to -1, 0 to 0, 0 to 1)
                1 -> listOf(-1 to 1, -1 to 0, 0 to 0, 1 to 0)
                2 -> listOf(0 to -1, 0 to 0, 0 to 1, 1 to 1)
                else -> listOf(1 to -1, 1 to 0, 0 to 0, -1 to 0)
            }
            TetrominoType.L -> when (rotation % 4) {
                0 -> listOf(0 to -1, 0 to 0, 0 to 1, -1 to 1)
                1 -> listOf(-1 to 0, 0 to 0, 1 to 0, 1 to 1)
                2 -> listOf(1 to -1, 0 to -1, 0 to 0, 0 to 1)
                else -> listOf(-1 to -1, -1 to 0, 0 to 0, 1 to 0)
            }
            TetrominoType.O -> listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1)
            TetrominoType.S -> when (rotation % 2) {
                0 -> listOf(0 to -1, 0 to 0, -1 to 0, -1 to 1)
                else -> listOf(-1 to 0, 0 to 0, 0 to 1, 1 to 1)
            }
            TetrominoType.T -> when (rotation % 4) {
                0 -> listOf(0 to -1, 0 to 0, 0 to 1, -1 to 0)
                1 -> listOf(-1 to 0, 0 to 0, 1 to 0, 0 to 1)
                2 -> listOf(0 to -1, 0 to 0, 0 to 1, 1 to 0)
                else -> listOf(-1 to 0, 0 to 0, 1 to 0, 0 to -1)
            }
            TetrominoType.Z -> when (rotation % 2) {
                0 -> listOf(-1 to -1, -1 to 0, 0 to 0, 0 to 1)
                else -> listOf(1 to 0, 0 to 0, 0 to 1, -1 to 1)
            }
        }
    }
}
