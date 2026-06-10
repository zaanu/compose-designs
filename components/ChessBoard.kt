/*
 * Copyright 2026 Kyriakos Georgiopoulos
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import android.app.Activity
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.zengrip.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

// --- DESIGN SYSTEM: CYBER MAGENTA GRADIENT ---
val CyberMagentaGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF11998E), Color(0xFFFF00FF))
)
val MagentaAccent = Color(0xFFFF00FF)
val TealAccent = Color(0xFF11998E)
val TextMuted = Color(0xFFA0AAB2)
val SurfaceDark = Color(0xFF1A1B22)
val SurfaceVariant = Color(0xFF2C2D35)

// --- 1. DATA MODELS ---

enum class PieceColor { WHITE, BLACK }
enum class PieceType { KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN }
enum class GameStatus { PLAYING, CHECKMATE, STALEMATE, TIMEOUT_WHITE, TIMEOUT_BLACK, PUZZLE_SOLVED }
enum class ChessScreen { SETTINGS, GAME }

@Immutable
data class Piece(val type: PieceType, val color: PieceColor, val hasMoved: Boolean = false) {
    val symbol: String
        get() = when (type) {
            PieceType.KING -> "♚"
            PieceType.QUEEN -> "♛"
            PieceType.ROOK -> "♜"
            PieceType.BISHOP -> "♝"
            PieceType.KNIGHT -> "♞"
            PieceType.PAWN -> "♟"
        }
}

@Immutable
data class Position(val row: Int, val col: Int) {
    val index: Int get() = row * 8 + col
}

val POSITIONS = Array(64) { i -> Position(i / 8, i % 8) }

fun getPos(row: Int, col: Int): Position = POSITIONS[row * 8 + col]

@Immutable
data class Move(val from: Position, val to: Position)

@Immutable
data class ImmutableBoard(val squares: List<Piece?>)

data class BoardTheme(val name: String, val light: Color, val dark: Color)

val AppThemes = listOf(
    BoardTheme("Wood", Color(0xFFE6D3B3), Color(0xFFB08C6A)),
    BoardTheme("Marble", Color(0xFFE8EDF9), Color(0xFFB7C0D8)),
    BoardTheme("Green", Color(0xFFE8EDD8), Color(0xFF7B9A6B)),
    BoardTheme("Midnight", Color(0xFF9D84B7), Color(0xFF523A78)),
    BoardTheme("Coral", Color(0xFFFFCCB6), Color(0xFFF38181)),
    BoardTheme("Mono", Color(0xFFE0E0E0), Color(0xFF616161))
)

data class ChessPuzzle(
    val name: String,
    val context: String,
    val fen: String,
    val playerTurn: PieceColor,
    val era: String = "",
    val year: Int = 0,
    val white: String = "",
    val black: String = "",
    val site: String = "",
    val result: String = "",
    val eco: String = "",
    val opening: String = "",
    val sourceBook: String = ""
)

data class GameSettings(
    val theme: BoardTheme = AppThemes[0],
    val difficultyDepth: Int = 3,
    val timersEnabled: Boolean = true,
    val timerMinutes: Int = 10,
    val puzzleModeEnabled: Boolean = false,
    val highlightLastMove: Boolean = true
)

// --- 2. RAW JSON LOADER ---

@Serializable
private data class RawBattle(
    val id: String = "",
    val name: String = "",
    val white: String = "",
    val black: String = "",
    val event: String = "",
    val site: String = "",
    val date: String = "",
    val year: Int = 0,
    val era: String = "",
    val result: String = "",
    val eco: String = "",
    val opening: String = "",
    val variation: String = "",
    @SerialName("sourceBook") val sourceBook: String = "",
    val pgn: String = ""
)

private val lenientJson = Json { ignoreUnknownKeys = true }

object HistoricalBattleLoader {

    fun load(context: Context): List<ChessPuzzle> {
        val json = context.resources.openRawResource(R.raw.historical_battles)
            .bufferedReader()
            .use { it.readText() }

        val battles = lenientJson.decodeFromString<List<RawBattle>>(json)

        return battles.mapNotNull { battle ->
            if (battle.name.isBlank() || battle.pgn.isBlank()) return@mapNotNull null

            val fen = PgnToFen.puzzleFenFromPgn(battle.pgn) ?: return@mapNotNull null
            val playerTurn = PgnToFen.sideToMoveFromFen(fen)

            ChessPuzzle(
                name = battle.name,
                context = battle.event.ifBlank { "Historical battle." },
                fen = fen,
                playerTurn = playerTurn,
                era = battle.era,
                year = battle.year,
                white = battle.white,
                black = battle.black,
                site = battle.site,
                result = battle.result,
                eco = battle.eco,
                opening = battle.opening,
                sourceBook = battle.sourceBook
            )
        }
    }
}

/**
 * Lightweight PGN replay engine that converts a PGN move-text string into a FEN.
 *
 * Replays the full game on an 8×8 board array, then rewinds a few plies
 * to produce a puzzle position where the winning side has a forced continuation.
 */
object PgnToFen {

    private val MOVE_REGEX = Regex(
        """(?:\d+\.+\s*)?([KQRBN]?)([a-h]?)([1-8]?)(x?)([a-h])([1-8])(=[QRBN])?[+#]?|O-O-O[+#]?|O-O[+#]?"""
    )
    private val COMMENT_REGEX = Regex("\\{[^\\}]*\\}")
    private val VARIATION_REGEX = Regex("\\([^\\)]*\\)")
    private val RESULT_REGEX = Regex("(1-0|0-1|1/2-1/2|\\*)$")

    /**
     * Produces a puzzle FEN by replaying the PGN and rewinding [rewindPlies] half-moves
     * from the end, so the player is presented with a winning continuation.
     *
     * Uses a circular buffer of size [rewindPlies]+1 to avoid storing every
     * intermediate FEN — only the most recent positions are kept in memory.
     *
     * @return a valid FEN string or `null` if the PGN cannot be parsed.
     */
    fun puzzleFenFromPgn(pgn: String, rewindPlies: Int = 4): String? {
        val board = initialBoard()
        var whiteToMove = true
        val castleRights = booleanArrayOf(true, true, true, true) // KQkq

        val cleanPgn = pgn
            .replace(COMMENT_REGEX, "")
            .replace(VARIATION_REGEX, "")
            .replace(RESULT_REGEX, "")
            .trim()

        val tokens = MOVE_REGEX.findAll(cleanPgn).map { it.value.trim() }.toList()
        if (tokens.isEmpty()) return null

        val bufSize = rewindPlies + 1
        val ring = arrayOfNulls<String>(bufSize)
        var totalMoves = 0

        for (token in tokens) {
            val success = applyMoveToken(board, token, whiteToMove, castleRights)
            if (!success) break
            whiteToMove = !whiteToMove
            ring[totalMoves % bufSize] = toFen(board, whiteToMove, castleRights)
            totalMoves++
        }

        if (totalMoves == 0) return null

        val targetPly = (totalMoves - rewindPlies).coerceIn(0, totalMoves - 1)
        return ring[targetPly % bufSize]
    }

    fun sideToMoveFromFen(fen: String): PieceColor {
        val parts = fen.split(" ")
        return if (parts.size > 1 && parts[1] == "b") PieceColor.BLACK else PieceColor.WHITE
    }

    // ---- internal replay helpers ----

    private fun initialBoard(): CharArray {
        val b = CharArray(64) { '.' }
        val backRank = "rnbqkbnr"
        for (c in 0..7) {
            b[c] = backRank[c]            // row 0 = rank 8 (black)
            b[8 + c] = 'p'               // row 1 = rank 7
            b[48 + c] = 'P'              // row 6 = rank 2
            b[56 + c] = backRank[c].uppercaseChar() // row 7 = rank 1 (white)
        }
        return b
    }

    /**
     * Applies a single SAN token (e.g. "Nf3", "exd5", "O-O") to the board.
     *
     * Resolves disambiguation by scanning all candidate source squares for
     * pieces of the matching type that can legally reach the target square.
     *
     * @return `true` if the move was applied successfully.
     */
    private fun applyMoveToken(
        board: CharArray,
        token: String,
        whiteToMove: Boolean,
        castleRights: BooleanArray
    ): Boolean {
        val clean = token.replace("+", "").replace("#", "")

        // Castling
        if (clean == "O-O-O" || clean == "O-O") {
            val row = if (whiteToMove) 7 else 0
            val kingCol = 4
            val isQueenside = clean == "O-O-O"
            val rookCol = if (isQueenside) 0 else 7
            val kingDest = if (isQueenside) 2 else 6
            val rookDest = if (isQueenside) 3 else 5

            board[row * 8 + kingDest] = board[row * 8 + kingCol]
            board[row * 8 + kingCol] = '.'
            board[row * 8 + rookDest] = board[row * 8 + rookCol]
            board[row * 8 + rookCol] = '.'
            updateCastleRights(castleRights, row, kingCol)
            return true
        }

        val m = MOVE_REGEX.matchEntire(clean) ?: return false
        val pieceChar = m.groupValues[1].ifEmpty { "" }
        val disambigFile = m.groupValues[2].firstOrNull()
        val disambigRank = m.groupValues[3].firstOrNull()
        val destFile = m.groupValues[5].firstOrNull() ?: return false
        val destRank = m.groupValues[6].firstOrNull() ?: return false
        val promotion = m.groupValues[7].removePrefix("=").firstOrNull()

        val destCol = destFile - 'a'
        val destRow = 8 - (destRank - '0')

        val searchPiece = when {
            pieceChar.isEmpty() -> if (whiteToMove) 'P' else 'p'
            whiteToMove -> pieceChar[0]
            else -> pieceChar[0].lowercaseChar()
        }

        // Find the source square
        var srcRow = -1
        var srcCol = -1
        for (r in 0..7) {
            for (c in 0..7) {
                if (board[r * 8 + c] != searchPiece) continue
                if (disambigFile != null && c != disambigFile - 'a') continue
                if (disambigRank != null && r != 8 - (disambigRank - '0')) continue
                if (canReach(board, searchPiece, r, c, destRow, destCol)) {
                    srcRow = r; srcCol = c
                }
            }
        }

        if (srcRow == -1) return false

        board[destRow * 8 + destCol] = if (promotion != null) {
            if (whiteToMove) promotion.uppercaseChar() else promotion.lowercaseChar()
        } else {
            searchPiece
        }
        board[srcRow * 8 + srcCol] = '.'

        // En-passant capture
        if (searchPiece.lowercaseChar() == 'p' && srcCol != destCol && board[destRow * 8 + destCol] == searchPiece) {
            board[srcRow * 8 + destCol] = '.'
        }

        updateCastleRights(castleRights, srcRow, srcCol)
        updateCastleRights(castleRights, destRow, destCol)
        return true
    }

    /**
     * Tests whether [piece] at ([sr],[sc]) can reach ([dr],[dc]) by its movement rules.
     * Does not verify check-legality — only geometric reachability and path clearance.
     */
    private fun canReach(
        board: CharArray, piece: Char,
        sr: Int, sc: Int, dr: Int, dc: Int
    ): Boolean {
        val dRow = dr - sr
        val dCol = dc - sc
        return when (piece.lowercaseChar()) {
            'p' -> {
                val dir = if (piece.isUpperCase()) -1 else 1
                val startRow = if (piece.isUpperCase()) 6 else 1
                when {
                    dCol == 0 && dRow == dir && board[dr * 8 + dc] == '.' -> true
                    dCol == 0 && dRow == dir * 2 && sr == startRow
                            && board[(sr + dir) * 8 + sc] == '.'
                            && board[dr * 8 + dc] == '.' -> true

                    abs(dCol) == 1 && dRow == dir && board[dr * 8 + dc] != '.' -> true
                    abs(dCol) == 1 && dRow == dir -> true  // en-passant
                    else -> false
                }
            }

            'n' -> (abs(dRow) == 2 && abs(dCol) == 1) || (abs(dRow) == 1 && abs(dCol) == 2)
            'b' -> abs(dRow) == abs(dCol) && dRow != 0 && isPathClear(board, sr, sc, dr, dc)
            'r' -> (dRow == 0 || dCol == 0) && (dRow != 0 || dCol != 0) && isPathClear(
                board,
                sr,
                sc,
                dr,
                dc
            )

            'q' -> ((abs(dRow) == abs(dCol) && dRow != 0) || (dRow == 0 || dCol == 0) && (dRow != 0 || dCol != 0)) && isPathClear(
                board,
                sr,
                sc,
                dr,
                dc
            )

            'k' -> abs(dRow) <= 1 && abs(dCol) <= 1 && (dRow != 0 || dCol != 0)
            else -> false
        }
    }

    private fun isPathClear(board: CharArray, sr: Int, sc: Int, dr: Int, dc: Int): Boolean {
        val stepR = (dr - sr).coerceIn(-1, 1)
        val stepC = (dc - sc).coerceIn(-1, 1)
        var r = sr + stepR
        var c = sc + stepC
        while (r != dr || c != dc) {
            if (board[r * 8 + c] != '.') return false
            r += stepR
            c += stepC
        }
        return true
    }

    private fun updateCastleRights(rights: BooleanArray, row: Int, col: Int) {
        if (row == 7 && col == 4) {
            rights[0] = false; rights[1] = false
        } // White king
        if (row == 0 && col == 4) {
            rights[2] = false; rights[3] = false
        } // Black king
        if (row == 7 && col == 7) rights[0] = false // White K-side rook
        if (row == 7 && col == 0) rights[1] = false // White Q-side rook
        if (row == 0 && col == 7) rights[2] = false // Black K-side rook
        if (row == 0 && col == 0) rights[3] = false // Black Q-side rook
    }

    private fun toFen(board: CharArray, whiteToMove: Boolean, castleRights: BooleanArray): String {
        val sb = StringBuilder()
        for (r in 0..7) {
            var empty = 0
            for (c in 0..7) {
                val ch = board[r * 8 + c]
                if (ch == '.') {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty); empty = 0
                    }
                    sb.append(ch)
                }
            }
            if (empty > 0) sb.append(empty)
            if (r < 7) sb.append('/')
        }
        sb.append(if (whiteToMove) " w " else " b ")
        val castle = buildString {
            if (castleRights[0]) append('K')
            if (castleRights[1]) append('Q')
            if (castleRights[2]) append('k')
            if (castleRights[3]) append('q')
        }
        sb.append(castle.ifEmpty { "-" })
        sb.append(" - 0 1")
        return sb.toString()
    }
}

// --- 3. MINIMAX AI ENGINE ---

/**
 * Chess AI engine using minimax with alpha-beta pruning, piece-square tables
 * for positional awareness, and quiescence search to avoid the horizon effect.
 *
 * ### Evaluation
 * Each piece has a base material value (centipawns) plus a positional bonus
 * read from piece-square tables (PST). The PST values encourage pieces to
 * occupy strong squares (e.g. knights in the centre, pawns advancing).
 *
 * ### Search
 * - **Alpha-beta pruning** with move ordering at every node (not just root).
 * - **Quiescence search** at leaf nodes extends the search along capture
 *   chains so the engine does not mis-evaluate tactical positions.
 * - **Mate-distance scoring** — checkmates closer to the root score higher,
 *   so the engine prefers the fastest mate and avoids delaying.
 */
class ChessAI(private val state: ChessBoardState) {

    companion object {
        private const val MATE_SCORE = 100_000
        private const val PAWN_VALUE = 100
        private const val KNIGHT_VALUE = 320
        private const val BISHOP_VALUE = 330
        private const val ROOK_VALUE = 500
        private const val QUEEN_VALUE = 900
        private const val KING_VALUE = 20_000

        // Piece-square tables (from White's perspective, index 0 = a8)
        // Values are centipawn bonuses; mirrored vertically for Black.
        private val PAWN_PST = intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0,
            50, 50, 50, 50, 50, 50, 50, 50,
            10, 10, 20, 30, 30, 20, 10, 10,
            5, 5, 10, 25, 25, 10, 5, 5,
            0, 0, 0, 35, 35, 0, 0, 0,
            5, -5, -10, 0, 0, -10, -5, 5,
            5, 10, 10, -20, -20, 10, 10, 5,
            0, 0, 0, 0, 0, 0, 0, 0
        )
        private val KNIGHT_PST = intArrayOf(
            -50, -40, -30, -30, -30, -30, -40, -50,
            -40, -20, 0, 0, 0, 0, -20, -40,
            -30, 0, 10, 15, 15, 10, 0, -30,
            -30, 5, 15, 20, 20, 15, 5, -30,
            -30, 0, 15, 20, 20, 15, 0, -30,
            -30, 5, 10, 15, 15, 10, 5, -30,
            -40, -20, 0, 5, 5, 0, -20, -40,
            -50, -40, -30, -30, -30, -30, -40, -50
        )
        private val BISHOP_PST = intArrayOf(
            -20, -10, -10, -10, -10, -10, -10, -20,
            -10, 0, 0, 0, 0, 0, 0, -10,
            -10, 0, 10, 10, 10, 10, 0, -10,
            -10, 5, 5, 10, 10, 5, 5, -10,
            -10, 0, 5, 10, 10, 5, 0, -10,
            -10, 10, 10, 10, 10, 10, 10, -10,
            -10, 5, 0, 0, 0, 0, 5, -10,
            -20, -10, -10, -10, -10, -10, -10, -20
        )
        private val ROOK_PST = intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0,
            5, 10, 10, 10, 10, 10, 10, 5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            0, 0, 0, 5, 5, 0, 0, 0
        )
        private val QUEEN_PST = intArrayOf(
            -20, -10, -10, -5, -5, -10, -10, -20,
            -10, 0, 0, 0, 0, 0, 0, -10,
            -10, 0, 5, 5, 5, 5, 0, -10,
            -5, 0, 5, 5, 5, 5, 0, -5,
            0, 0, 5, 5, 5, 5, 0, -5,
            -10, 5, 5, 5, 5, 5, 0, -10,
            -10, 0, 5, 0, 0, 0, 0, -10,
            -20, -10, -10, -5, -5, -10, -10, -20
        )
        private val KING_MID_PST = intArrayOf(
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -20, -30, -30, -40, -40, -30, -30, -20,
            -10, -20, -20, -20, -20, -20, -20, -10,
            20, 20, 0, 0, 0, 0, 20, 20,
            20, 30, 10, 0, 0, 10, 30, 20
        )
    }

    private val pieceValues = IntArray(6).apply {
        this[PieceType.PAWN.ordinal] = PAWN_VALUE
        this[PieceType.KNIGHT.ordinal] = KNIGHT_VALUE
        this[PieceType.BISHOP.ordinal] = BISHOP_VALUE
        this[PieceType.ROOK.ordinal] = ROOK_VALUE
        this[PieceType.QUEEN.ordinal] = QUEEN_VALUE
        this[PieceType.KING.ordinal] = KING_VALUE
    }

    private val pstByType = arrayOf(
        PAWN_PST, KNIGHT_PST, BISHOP_PST, ROOK_PST, QUEEN_PST, KING_MID_PST
    )

    /**
     * Evaluates the board using material balance and piece-square tables.
     *
     * For each piece the score is `materialValue + positionalBonus`.
     * The PST index is mirrored for Black pieces so both sides benefit
     * from the same positional heuristics.
     *
     * Additional bonuses:
     * - **Bishop pair**: +30 cp for having both bishops (strong in open positions).
     *
     * Positive scores favour White, negative favour Black.
     */
    private fun evaluateBoard(board: Array<Piece?>): Int {
        var score = 0
        var whiteBishops = 0
        var blackBishops = 0

        for (i in 0..63) {
            val piece = board[i] ?: continue
            val material = pieceValues[piece.type.ordinal]
            val pst = pstByType[piece.type.ordinal]

            // For White, index is as-is. For Black, mirror vertically.
            val pstIndex =
                if (piece.color == PieceColor.WHITE) i else (56 - (i / 8) * 8 + i % 8).let { (7 - i / 8) * 8 + i % 8 }
            val positional = pst[pstIndex]

            if (piece.type == PieceType.BISHOP) {
                if (piece.color == PieceColor.WHITE) whiteBishops++ else blackBishops++
            }

            score += if (piece.color == PieceColor.WHITE) {
                material + positional
            } else {
                -(material + positional)
            }
        }

        // Bishop pair bonus
        if (whiteBishops >= 2) score += 30
        if (blackBishops >= 2) score -= 30

        return score
    }

    /**
     * Finds the best move for [aiColor] using minimax with alpha-beta pruning.
     *
     * Moves are ordered heuristically at the root: captures by MVV-LVA
     * (Most Valuable Victim – Least Valuable Attacker), then non-captures
     * that give check, then remaining moves.
     */
    suspend fun calculateBestMove(board: Array<Piece?>, aiColor: PieceColor, depth: Int): Move? =
        withContext(Dispatchers.Default) {
            val pieceCount = board.count { it != null }
            if (pieceCount == 32 && aiColor == PieceColor.WHITE) {
                val isE4 = Random.nextBoolean()
                return@withContext if (isE4) {
                    Move(getPos(6, 4), getPos(4, 4))
                } else {
                    Move(getPos(6, 3), getPos(4, 3))
                }
            }
            if (pieceCount == 32 && aiColor == PieceColor.BLACK) {
                return@withContext Move(getPos(1, 4), getPos(3, 4))
            }

            val isMaximizing = aiColor == PieceColor.WHITE
            var bestMove: Move? = null
            var bestValue = if (isMaximizing) Int.MIN_VALUE else Int.MAX_VALUE
            val orderedMoves = getOrderedLegalMoves(board, aiColor)

            for (move in orderedMoves) {
                val simulatedBoard = applyMove(board, move)
                val boardValue = minimax(
                    simulatedBoard, depth - 1, Int.MIN_VALUE, Int.MAX_VALUE,
                    !isMaximizing, depth
                )

                if (isMaximizing) {
                    if (boardValue > bestValue) {
                        bestValue = boardValue; bestMove = move
                    }
                } else {
                    if (boardValue < bestValue) {
                        bestValue = boardValue; bestMove = move
                    }
                }
            }

            bestMove
        }

    /**
     * Minimax search with alpha-beta pruning and quiescence extension.
     *
     * At every interior node moves are ordered heuristically so the most
     * promising branches are searched first, dramatically improving pruning.
     *
     * When depth reaches 0 the search continues into [quiescence] — a
     * capture-only search that resolves tactical exchanges before returning
     * a static evaluation.
     *
     * Checkmate is scored relative to [maxDepth] so the engine prefers
     * shorter mating sequences.
     *
     * @param alpha the best score the maximiser can guarantee so far
     * @param beta  the best score the minimiser can guarantee so far
     * @param maxDepth the original search depth (for mate-distance scoring)
     */
    private fun minimax(
        board: Array<Piece?>,
        depth: Int,
        alpha: Int,
        beta: Int,
        isMaximizingPlayer: Boolean,
        maxDepth: Int
    ): Int {
        if (depth == 0) return quiescence(board, alpha, beta, isMaximizingPlayer)

        val currentColor = if (isMaximizingPlayer) PieceColor.WHITE else PieceColor.BLACK
        val moves = getOrderedLegalMoves(board, currentColor)

        if (moves.isEmpty()) {
            return if (state.isKingInCheck(currentColor, board)) {
                // Mate-distance: prefer faster checkmates
                val distFromRoot = maxDepth - depth
                if (isMaximizingPlayer) -(MATE_SCORE - distFromRoot) else (MATE_SCORE - distFromRoot)
            } else {
                0 // stalemate
            }
        }

        var a = alpha
        var b = beta

        return if (isMaximizingPlayer) {
            var maxEval = Int.MIN_VALUE
            for (move in moves) {
                val eval = minimax(applyMove(board, move), depth - 1, a, b, false, maxDepth)
                if (eval > maxEval) maxEval = eval
                if (eval > a) a = eval
                if (b <= a) break
            }
            maxEval
        } else {
            var minEval = Int.MAX_VALUE
            for (move in moves) {
                val eval = minimax(applyMove(board, move), depth - 1, a, b, true, maxDepth)
                if (eval < minEval) minEval = eval
                if (eval < b) b = eval
                if (b <= a) break
            }
            minEval
        }
    }

    /**
     * Quiescence search — extends the search along **capture chains** so the
     * engine does not stop evaluating in the middle of a piece exchange.
     *
     * At each node:
     * 1. Compute the **stand-pat** (static evaluation). If it already causes a
     *    cutoff, return immediately.
     * 2. Generate only capture moves and search them recursively.
     *
     * This eliminates the *horizon effect* where the engine pushes losing
     * captures just beyond the search horizon, producing blunders.
     *
     * Capped at 6 extra plies to keep search time bounded.
     */
    private fun quiescence(
        board: Array<Piece?>,
        alpha: Int,
        beta: Int,
        isMaximizing: Boolean,
        qDepth: Int = 0
    ): Int {
        val standPat = evaluateBoard(board)

        if (qDepth >= 6) return standPat

        if (isMaximizing) {
            if (standPat >= beta) return beta
            var a = if (standPat > alpha) standPat else alpha
            val color = PieceColor.WHITE
            val captures = getOrderedCaptures(board, color)
            for (move in captures) {
                val eval = quiescence(applyMove(board, move), a, beta, false, qDepth + 1)
                if (eval > a) a = eval
                if (a >= beta) return beta
            }
            return a
        } else {
            if (standPat <= alpha) return alpha
            var b = if (standPat < beta) standPat else beta
            val color = PieceColor.BLACK
            val captures = getOrderedCaptures(board, color)
            for (move in captures) {
                val eval = quiescence(applyMove(board, move), alpha, b, true, qDepth + 1)
                if (eval < b) b = eval
                if (b <= alpha) return alpha
            }
            return b
        }
    }

    /**
     * Returns all legal moves ordered by heuristic priority:
     * 1. Captures sorted by MVV-LVA (Most Valuable Victim – Least Valuable Attacker)
     * 2. Non-captures that deliver check
     * 3. All other quiet moves
     */
    private fun getOrderedLegalMoves(board: Array<Piece?>, color: PieceColor): List<Move> {
        val captures = ArrayList<Move>(16)
        val checks = ArrayList<Move>(8)
        val quiet = ArrayList<Move>(32)

        for (i in 0..63) {
            val piece = board[i] ?: continue
            if (piece.color != color) continue
            val pos = POSITIONS[i]
            val targets = state.calculateStrictLegalMoves(piece, pos, board)
            for (target in targets) {
                val move = Move(pos, target)
                if (board[target.index] != null) {
                    captures.add(move)
                } else {
                    val sim = applyMove(board, move)
                    val enemy =
                        if (color == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
                    if (state.isKingInCheck(enemy, sim)) checks.add(move) else quiet.add(move)
                }
            }
        }

        // MVV-LVA: sort captures by victim value desc, then attacker value asc
        captures.sortWith(Comparator { m1, m2 ->
            val v1 = pieceValues[board[m1.to.index]!!.type.ordinal] -
                    pieceValues[board[m1.from.index]!!.type.ordinal]
            val v2 = pieceValues[board[m2.to.index]!!.type.ordinal] -
                    pieceValues[board[m2.from.index]!!.type.ordinal]
            v2.compareTo(v1)
        })

        val result = ArrayList<Move>(captures.size + checks.size + quiet.size)
        result.addAll(captures)
        result.addAll(checks)
        result.addAll(quiet)
        return result
    }

    /**
     * Returns only legal capture moves, ordered by MVV-LVA.
     * Used by [quiescence] to extend the search along tactical lines.
     */
    private fun getOrderedCaptures(board: Array<Piece?>, color: PieceColor): List<Move> {
        val captures = ArrayList<Move>(16)
        for (i in 0..63) {
            val piece = board[i] ?: continue
            if (piece.color != color) continue
            val pos = POSITIONS[i]
            val targets = state.calculateStrictLegalMoves(piece, pos, board)
            for (target in targets) {
                if (board[target.index] != null) captures.add(Move(pos, target))
            }
        }
        captures.sortWith(Comparator { m1, m2 ->
            val v1 = pieceValues[board[m1.to.index]!!.type.ordinal] -
                    pieceValues[board[m1.from.index]!!.type.ordinal]
            val v2 = pieceValues[board[m2.to.index]!!.type.ordinal] -
                    pieceValues[board[m2.from.index]!!.type.ordinal]
            v2.compareTo(v1)
        })
        return captures
    }

    private fun applyMove(board: Array<Piece?>, move: Move): Array<Piece?> {
        val newBoard = board.copyOf()
        val piece = newBoard[move.from.index] ?: return newBoard

        if (piece.type == PieceType.KING && abs(move.from.col - move.to.col) == 2) {
            val isKingside = move.to.col > move.from.col
            val rookCol = if (isKingside) 7 else 0
            val rookDestCol = if (isKingside) 5 else 3
            val rFrom = getPos(move.from.row, rookCol).index
            val rTo = getPos(move.from.row, rookDestCol).index

            val rook = newBoard[rFrom]
            if (rook != null) {
                newBoard[rFrom] = null
                newBoard[rTo] = rook.copy(hasMoved = true)
            }
        }

        val isPromotion = piece.type == PieceType.PAWN && (move.to.row == 0 || move.to.row == 7)

        newBoard[move.from.index] = null
        newBoard[move.to.index] = if (isPromotion) {
            piece.copy(type = PieceType.QUEEN, hasMoved = true)
        } else {
            piece.copy(hasMoved = true)
        }

        return newBoard
    }
}

// --- 4. DUAL-STATE HOLDER ---

class ChessBoardState {
    var internalBoard = createInitialBoard()
        private set

    var uiBoard by mutableStateOf(ImmutableBoard(internalBoard.toList()))
        private set

    var selectedPosition by mutableStateOf<Position?>(null)
        private set

    var validMoves by mutableStateOf<Set<Position>>(emptySet())
        private set

    var currentTurn by mutableStateOf<PieceColor?>(null)
        private set

    var checkedKingColor by mutableStateOf<PieceColor?>(null)
        private set

    var gameStatus by mutableStateOf(GameStatus.PLAYING)
        private set

    var lastMove by mutableStateOf<Move?>(null)
        private set

    var whiteTimeMillis by mutableLongStateOf(10 * 60 * 1000L)
        private set

    var blackTimeMillis by mutableLongStateOf(10 * 60 * 1000L)
        private set

    var activePuzzle: ChessPuzzle? = null
        private set

    var isDecidingTurn by mutableStateOf(false)
        private set

    fun startGame(timerMinutes: Int, puzzle: ChessPuzzle?) {
        activePuzzle = puzzle

        if (puzzle != null) {
            loadFen(puzzle.fen)
            currentTurn = puzzle.playerTurn
            isDecidingTurn = false
        } else {
            internalBoard = createInitialBoard()
            uiBoard = ImmutableBoard(internalBoard.toList())
            currentTurn = null
            isDecidingTurn = true
        }

        checkedKingColor = null
        gameStatus = GameStatus.PLAYING
        lastMove = null

        val totalMillis = timerMinutes * 60 * 1000L
        whiteTimeMillis = totalMillis
        blackTimeMillis = totalMillis

        clearSelection()
    }

    fun finishCoinToss(startingColor: PieceColor) {
        currentTurn = startingColor
        isDecidingTurn = false
    }

    fun prepareNewGame(timerMinutes: Int) {
        startGame(timerMinutes, activePuzzle)
    }

    private fun loadFen(fen: String) {
        val arr = arrayOfNulls<Piece>(64)
        val rows = fen.split(" ")[0].split("/")

        for (r in 0..7) {
            var c = 0
            for (char in rows[r]) {
                if (char.isDigit()) {
                    c += char.digitToInt()
                } else {
                    val color = if (char.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
                    val type = when (char.lowercaseChar()) {
                        'p' -> PieceType.PAWN
                        'n' -> PieceType.KNIGHT
                        'b' -> PieceType.BISHOP
                        'r' -> PieceType.ROOK
                        'q' -> PieceType.QUEEN
                        'k' -> PieceType.KING
                        else -> PieceType.PAWN
                    }

                    if (c < 8) {
                        arr[getPos(r, c).index] = Piece(type, color)
                        c++
                    }
                }
            }
        }

        internalBoard = arr
        uiBoard = ImmutableBoard(arr.toList())
    }

    fun tickTime(amountMillis: Long) {
        if (currentTurn == PieceColor.WHITE) {
            whiteTimeMillis = max(0L, whiteTimeMillis - amountMillis)
            if (whiteTimeMillis <= 0L) gameStatus = GameStatus.TIMEOUT_WHITE
        } else if (currentTurn == PieceColor.BLACK) {
            blackTimeMillis = max(0L, blackTimeMillis - amountMillis)
            if (blackTimeMillis <= 0L) gameStatus = GameStatus.TIMEOUT_BLACK
        }
    }

    fun executeMove(move: Move) {
        val pieceToMove = internalBoard[move.from.index] ?: return
        val newBoard = internalBoard.copyOf()

        if (pieceToMove.type == PieceType.KING && abs(move.from.col - move.to.col) == 2) {
            val isKingside = move.to.col > move.from.col
            val rookCol = if (isKingside) 7 else 0
            val rookDestCol = if (isKingside) 5 else 3
            val rFrom = getPos(move.from.row, rookCol).index
            val rTo = getPos(move.from.row, rookDestCol).index

            val rook = newBoard[rFrom]
            if (rook != null) {
                newBoard[rFrom] = null
                newBoard[rTo] = rook.copy(hasMoved = true)
            }
        }

        val isPromotion =
            pieceToMove.type == PieceType.PAWN && (move.to.row == 0 || move.to.row == 7)

        newBoard[move.from.index] = null
        newBoard[move.to.index] = if (isPromotion) {
            pieceToMove.copy(type = PieceType.QUEEN, hasMoved = true)
        } else {
            pieceToMove.copy(hasMoved = true)
        }

        internalBoard = newBoard
        uiBoard = ImmutableBoard(internalBoard.toList())
        lastMove = move

        finalizeTurn()
    }

    fun onSquareClicked(position: Position) {
        if (currentTurn == null || gameStatus != GameStatus.PLAYING || isDecidingTurn) return

        val currentlySelected = selectedPosition
        val clickedPiece = internalBoard[position.index]

        if (currentlySelected == null) {
            if (clickedPiece != null && clickedPiece.color == currentTurn) {
                selectedPosition = position
                validMoves = calculateStrictLegalMoves(clickedPiece, position).toSet()
            }
        } else {
            when {
                currentlySelected == position -> clearSelection()
                clickedPiece != null && clickedPiece.color == currentTurn -> {
                    selectedPosition = position
                    validMoves = calculateStrictLegalMoves(clickedPiece, position).toSet()
                }

                position in validMoves -> {
                    executeMove(Move(currentlySelected, position))
                    clearSelection()
                }

                else -> clearSelection()
            }
        }
    }

    private fun finalizeTurn() {
        val nextTurn = if (currentTurn == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
        currentTurn = nextTurn

        val isCheck = isKingInCheck(nextTurn, internalBoard)
        checkedKingColor = if (isCheck) nextTurn else null

        if (!playerHasAnyLegalMoves(nextTurn)) {
            gameStatus = if (activePuzzle != null && isCheck) {
                GameStatus.PUZZLE_SOLVED
            } else if (isCheck) {
                GameStatus.CHECKMATE
            } else {
                GameStatus.STALEMATE
            }
        }
    }

    private fun clearSelection() {
        selectedPosition = null
        validMoves = emptySet()
    }

    private fun playerHasAnyLegalMoves(color: PieceColor): Boolean {
        for (i in 0..63) {
            val piece = internalBoard[i] ?: continue
            if (piece.color == color && calculateStrictLegalMoves(
                    piece,
                    POSITIONS[i]
                ).isNotEmpty()
            ) {
                return true
            }
        }
        return false
    }

    /**
     * Filters pseudo-legal moves to only those that do not leave the king in check.
     *
     * For castling moves, additionally verifies that the king does not pass
     * through an attacked square.
     */
    fun calculateStrictLegalMoves(
        piece: Piece,
        pos: Position,
        currentBoard: Array<Piece?> = internalBoard
    ): List<Position> {
        val pseudoMoves = getPseudoLegalMoves(piece, pos, currentBoard)
        val strictMoves = ArrayList<Position>(pseudoMoves.size)

        for (targetPos in pseudoMoves) {
            if (piece.type == PieceType.KING && abs(pos.col - targetPos.col) == 2) {
                if (isKingInCheck(piece.color, currentBoard)) continue

                val direction = if (targetPos.col > pos.col) 1 else -1
                val passBoard = currentBoard.copyOf()
                passBoard[pos.index] = null
                passBoard[getPos(pos.row, pos.col + direction).index] = piece

                if (isKingInCheck(piece.color, passBoard)) continue
            }

            val simulatedBoard = currentBoard.copyOf()
            simulatedBoard[pos.index] = null
            simulatedBoard[targetPos.index] = piece

            if (!isKingInCheck(piece.color, simulatedBoard)) {
                strictMoves.add(targetPos)
            }
        }

        return strictMoves
    }

    /**
     * Determines whether the king of [color] is under attack on [currentBoard].
     *
     * Scans outward from the king's position along all attack vectors (knight jumps,
     * sliding rays, pawn captures) rather than iterating every enemy piece, giving
     * O(1)-bounded work per direction instead of O(n) pseudo-legal generation.
     */
    fun isKingInCheck(color: PieceColor, currentBoard: Array<Piece?>): Boolean {
        var kingRow = -1
        var kingCol = -1

        for (i in 0..63) {
            val p = currentBoard[i]
            if (p != null && p.type == PieceType.KING && p.color == color) {
                kingRow = i / 8
                kingCol = i % 8
                break
            }
        }

        if (kingRow == -1) return false

        val enemy = if (color == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE

        // Knight attacks
        val knightOffsets = intArrayOf(-2, -1, -2, 1, -1, -2, -1, 2, 1, -2, 1, 2, 2, -1, 2, 1)
        for (k in knightOffsets.indices step 2) {
            val r = kingRow + knightOffsets[k]
            val c = kingCol + knightOffsets[k + 1]
            if (r in 0..7 && c in 0..7) {
                val p = currentBoard[r * 8 + c]
                if (p != null && p.color == enemy && p.type == PieceType.KNIGHT) return true
            }
        }

        // Pawn attacks
        val pawnDir = if (color == PieceColor.WHITE) -1 else 1
        for (dc in intArrayOf(-1, 1)) {
            val r = kingRow + pawnDir
            val c = kingCol + dc
            if (r in 0..7 && c in 0..7) {
                val p = currentBoard[r * 8 + c]
                if (p != null && p.color == enemy && p.type == PieceType.PAWN) return true
            }
        }

        // King adjacency
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val r = kingRow + dr
                val c = kingCol + dc
                if (r in 0..7 && c in 0..7) {
                    val p = currentBoard[r * 8 + c]
                    if (p != null && p.color == enemy && p.type == PieceType.KING) return true
                }
            }
        }

        // Sliding attacks: diagonals (bishop/queen) and straights (rook/queen)
        val slideDirs = intArrayOf(-1, -1, -1, 1, 1, -1, 1, 1, -1, 0, 1, 0, 0, -1, 0, 1)
        for (d in slideDirs.indices step 2) {
            val dr = slideDirs[d]
            val dc = slideDirs[d + 1]
            val isDiagonal = dr != 0 && dc != 0
            var r = kingRow + dr
            var c = kingCol + dc
            while (r in 0..7 && c in 0..7) {
                val p = currentBoard[r * 8 + c]
                if (p != null) {
                    if (p.color == enemy) {
                        if (p.type == PieceType.QUEEN) return true
                        if (isDiagonal && p.type == PieceType.BISHOP) return true
                        if (!isDiagonal && p.type == PieceType.ROOK) return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }

        return false
    }

    /**
     * Generates pseudo-legal moves for [piece] at [pos] without considering
     * whether they leave the king in check. Sliding pieces (bishop, rook, queen)
     * ray-cast in each direction until blocked.
     */
    private fun getPseudoLegalMoves(
        piece: Piece,
        pos: Position,
        currentBoard: Array<Piece?>
    ): List<Position> {
        val moves = ArrayList<Position>()

        fun addIfValid(r: Int, c: Int): Boolean {
            if (r !in 0..7 || c !in 0..7) return false

            val targetPos = getPos(r, c)
            val targetPiece = currentBoard[targetPos.index]

            return when {
                targetPiece == null -> {
                    moves.add(targetPos)
                    true
                }

                targetPiece.color != piece.color -> {
                    moves.add(targetPos)
                    false
                }

                else -> false
            }
        }

        fun slide(dr: Int, dc: Int) {
            var r = pos.row + dr
            var c = pos.col + dc

            while (addIfValid(r, c)) {
                r += dr
                c += dc
            }
        }

        when (piece.type) {
            PieceType.PAWN -> {
                val dir = if (piece.color == PieceColor.WHITE) -1 else 1
                val startRow = if (piece.color == PieceColor.WHITE) 6 else 1

                if (pos.row + dir in 0..7) {
                    val forward1 = getPos(pos.row + dir, pos.col)
                    if (currentBoard[forward1.index] == null) {
                        moves.add(forward1)

                        if (pos.row == startRow) {
                            val forward2 = getPos(pos.row + dir * 2, pos.col)
                            if (currentBoard[forward2.index] == null) {
                                moves.add(forward2)
                            }
                        }
                    }

                    for (dc in listOf(-1, 1)) {
                        if (pos.col + dc in 0..7) {
                            val target = getPos(pos.row + dir, pos.col + dc)
                            val targetPiece = currentBoard[target.index]
                            if (targetPiece != null && targetPiece.color != piece.color) {
                                moves.add(target)
                            }
                        }
                    }
                }
            }

            PieceType.KNIGHT -> {
                listOf(
                    -2 to -1, -2 to 1,
                    -1 to -2, -1 to 2,
                    1 to -2, 1 to 2,
                    2 to -1, 2 to 1
                ).forEach { (dr, dc) ->
                    addIfValid(pos.row + dr, pos.col + dc)
                }
            }

            PieceType.BISHOP -> {
                slide(-1, -1)
                slide(-1, 1)
                slide(1, -1)
                slide(1, 1)
            }

            PieceType.ROOK -> {
                slide(-1, 0)
                slide(1, 0)
                slide(0, -1)
                slide(0, 1)
            }

            PieceType.QUEEN -> {
                slide(-1, -1)
                slide(-1, 1)
                slide(1, -1)
                slide(1, 1)
                slide(-1, 0)
                slide(1, 0)
                slide(0, -1)
                slide(0, 1)
            }

            PieceType.KING -> {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr != 0 || dc != 0) {
                            addIfValid(pos.row + dr, pos.col + dc)
                        }
                    }
                }

                if (!piece.hasMoved) {
                    val kRook = currentBoard[getPos(pos.row, 7).index]
                    if (kRook?.type == PieceType.ROOK &&
                        kRook.color == piece.color &&
                        !kRook.hasMoved &&
                        currentBoard[getPos(pos.row, 5).index] == null &&
                        currentBoard[getPos(pos.row, 6).index] == null
                    ) {
                        moves.add(getPos(pos.row, 6))
                    }

                    val qRook = currentBoard[getPos(pos.row, 0).index]
                    if (qRook?.type == PieceType.ROOK &&
                        qRook.color == piece.color &&
                        !qRook.hasMoved &&
                        currentBoard[getPos(pos.row, 1).index] == null &&
                        currentBoard[getPos(pos.row, 2).index] == null &&
                        currentBoard[getPos(pos.row, 3).index] == null
                    ) {
                        moves.add(getPos(pos.row, 2))
                    }
                }
            }
        }

        return moves
    }

    private fun createInitialBoard(): Array<Piece?> {
        val arr = arrayOfNulls<Piece>(64)

        for (col in 0..7) {
            arr[getPos(1, col).index] = Piece(PieceType.PAWN, PieceColor.BLACK)
            arr[getPos(6, col).index] = Piece(PieceType.PAWN, PieceColor.WHITE)
        }

        val order = arrayOf(
            PieceType.ROOK,
            PieceType.KNIGHT,
            PieceType.BISHOP,
            PieceType.QUEEN,
            PieceType.KING,
            PieceType.BISHOP,
            PieceType.KNIGHT,
            PieceType.ROOK
        )

        for (col in 0..7) {
            arr[getPos(0, col).index] = Piece(order[col], PieceColor.BLACK)
            arr[getPos(7, col).index] = Piece(order[col], PieceColor.WHITE)
        }

        return arr
    }
}

// --- 5. NAVIGATION & UI COMPONENTS ---

@Composable
fun ChessApp() {
    val view = LocalView.current
    val context = LocalContext.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    val historicalBattles = remember(context) {
        HistoricalBattleLoader.load(context)
    }

    var currentScreen by remember { mutableStateOf(ChessScreen.SETTINGS) }
    var appSettings by remember { mutableStateOf(GameSettings()) }
    val gameState = remember { ChessBoardState() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        AnimatedContent(
            targetState = currentScreen,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                if (targetState == ChessScreen.GAME) {
                    slideInHorizontally(tween(500, easing = EaseOutCubic)) { it } +
                            fadeIn(tween(300)) togetherWith
                            slideOutHorizontally(tween(500, easing = EaseOutCubic)) { -it } +
                            fadeOut(tween(300))
                } else {
                    slideInHorizontally(tween(500, easing = EaseOutCubic)) { -it } +
                            fadeIn(tween(300)) togetherWith
                            slideOutHorizontally(tween(500, easing = EaseOutCubic)) { it } +
                            fadeOut(tween(300))
                }
            },
            label = "ScreenTransition"
        ) { screen ->
            when (screen) {
                ChessScreen.SETTINGS -> {
                    SettingsScreen(
                        settings = appSettings,
                        historicalBattles = historicalBattles,
                        onSettingsChanged = { appSettings = it },
                        onStartGame = { puzzle ->
                            gameState.startGame(appSettings.timerMinutes, puzzle)
                            currentScreen = ChessScreen.GAME
                        }
                    )
                }

                ChessScreen.GAME -> {
                    ChessGameScreen(
                        gameState = gameState,
                        settings = appSettings,
                        onNavigateBack = { currentScreen = ChessScreen.SETTINGS }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    historicalBattles: List<ChessPuzzle>,
    onSettingsChanged: (GameSettings) -> Unit,
    onStartGame: (ChessPuzzle?) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isGeneratingPuzzle by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .statusBarsPadding()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Chess Setup",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Text(
                text = "AI Engine Difficulty",
                color = TextMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
            )

            val difficulties = listOf(2 to "Casual", 3 to "Standard", 4 to "Expert")
            val selectedIndex =
                max(0, difficulties.indexOfFirst { it.first == settings.difficultyDepth })

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(50))
                    .background(SurfaceDark)
                    .padding(6.dp)
            ) {
                val segmentWidth = maxWidth / difficulties.size
                val indicatorOffset by animateDpAsState(
                    targetValue = segmentWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.75f,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "IndicatorOffset"
                )

                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(CyberMagentaGradient)
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    difficulties.forEach { (depth, label) ->
                        val isSelected = settings.difficultyDepth == depth
                        val textColor by animateColorAsState(
                            targetValue = if (isSelected) Color.White else TextMuted,
                            label = "DiffText"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    onSettingsChanged(settings.copy(difficultyDepth = depth))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = textColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(SurfaceDark)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onSettingsChanged(settings.copy(timersEnabled = !settings.timersEnabled))
                    }
                    .padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Blitz Timers",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (settings.timersEnabled) {
                            "${settings.timerMinutes} minutes per player"
                        } else {
                            "Off"
                        },
                        color = MagentaAccent.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                }

                Switch(
                    checked = settings.timersEnabled,
                    onCheckedChange = {
                        onSettingsChanged(settings.copy(timersEnabled = it))
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MagentaAccent,
                        uncheckedThumbColor = Color.Gray,
                        uncheckedTrackColor = SurfaceVariant,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }

            AnimatedVisibility(
                visible = settings.timersEnabled,
                enter = expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec = spring(
                        dampingRatio = 0.8f,
                        stiffness = Spring.StiffnessLow
                    )
                ) + fadeIn(tween(300)) + slideInVertically(initialOffsetY = { -it / 6 }),
                exit = shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    animationSpec = tween(250, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(200))
            ) {
                Column {
                    Text(
                        text = "Time Control",
                        color = TextMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .padding(bottom = 12.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(
                            start = 24.dp,
                            end = 24.dp,
                            bottom = 24.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(listOf(1, 3, 5, 10, 15, 30)) { mins ->
                            val isSelected = settings.timerMinutes == mins
                            val textColor by animateColorAsState(
                                targetValue = if (isSelected) Color.White else TextMuted,
                                label = "ChipText"
                            )
                            val gradientAlpha by animateFloatAsState(
                                targetValue = if (isSelected) 1f else 0f,
                                label = "ChipGradientAlpha"
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfaceVariant)
                                    .clickable {
                                        onSettingsChanged(settings.copy(timerMinutes = mins))
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .alpha(gradientAlpha)
                                        .background(CyberMagentaGradient)
                                )

                                Text(
                                    text = "$mins min",
                                    color = textColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(
                                        horizontal = 20.dp,
                                        vertical = 12.dp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                color = SurfaceVariant,
                thickness = 1.dp,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onSettingsChanged(settings.copy(puzzleModeEnabled = !settings.puzzleModeEnabled))
                    }
                    .padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Historical Battles",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (settings.puzzleModeEnabled) {
                            "Play famous positions from chess history"
                        } else {
                            "Off"
                        },
                        color = MagentaAccent.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                }

                Switch(
                    checked = settings.puzzleModeEnabled,
                    onCheckedChange = {
                        onSettingsChanged(settings.copy(puzzleModeEnabled = it))
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MagentaAccent,
                        uncheckedThumbColor = Color.Gray,
                        uncheckedTrackColor = SurfaceVariant,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }

            HorizontalDivider(
                color = SurfaceVariant,
                thickness = 1.dp,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onSettingsChanged(settings.copy(highlightLastMove = !settings.highlightLastMove))
                    }
                    .padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Highlight Moves",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Subtly outline previous action",
                        color = TextMuted,
                        fontSize = 14.sp
                    )
                }

                Switch(
                    checked = settings.highlightLastMove,
                    onCheckedChange = {
                        onSettingsChanged(settings.copy(highlightLastMove = it))
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MagentaAccent,
                        uncheckedThumbColor = Color.Gray,
                        uncheckedTrackColor = SurfaceVariant,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Board Theme",
                color = TextMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 12.dp, start = 4.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(AppThemes) { theme ->
                    val isSelected = settings.theme == theme
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.05f else 1f,
                        label = "ThemeScale"
                    )
                    val gradientAlpha by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        label = "ThemeGradientAlpha"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .scale(scale)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onSettingsChanged(settings.copy(theme = theme))
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .alpha(gradientAlpha)
                                    .background(CyberMagentaGradient)
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize(if (isSelected) 0.9f else 1f)
                                    .clip(RoundedCornerShape(12.dp))
                            ) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(theme.light)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(theme.dark)
                                    )
                                }
                            }
                        }

                        Text(
                            text = theme.name,
                            color = if (isSelected) MagentaAccent else TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(64.dp)
                .navigationBarsPadding()
                .clip(RoundedCornerShape(20.dp))
                .background(if (isGeneratingPuzzle) SurfaceVariant else Color.Transparent)
                .background(
                    if (!isGeneratingPuzzle) CyberMagentaGradient else SolidColor(Color.Transparent)
                )
                .clickable(enabled = !isGeneratingPuzzle) {
                    if (settings.puzzleModeEnabled && historicalBattles.isNotEmpty()) {
                        isGeneratingPuzzle = true
                        coroutineScope.launch {
                            val finalPuzzle = historicalBattles.random()
                            onStartGame(finalPuzzle)
                            isGeneratingPuzzle = false
                        }
                    } else if (!settings.puzzleModeEnabled) {
                        onStartGame(null)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (isGeneratingPuzzle) {
                CircularProgressIndicator(
                    color = MagentaAccent,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Text(
                    text = if (settings.puzzleModeEnabled) {
                        "PLAY HISTORICAL BATTLE"
                    } else {
                        "START MATCH"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 1.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun ChessGameScreen(
    gameState: ChessBoardState,
    settings: GameSettings,
    onNavigateBack: () -> Unit
) {
    val chessAI = remember { ChessAI(gameState) }
    var isThinking by remember { mutableStateOf(false) }

    val userColor = gameState.activePuzzle?.playerTurn ?: PieceColor.WHITE
    val aiColor = if (userColor == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE

    LaunchedEffect(gameState.currentTurn, gameState.gameStatus, gameState.isDecidingTurn) {
        if (settings.timersEnabled &&
            gameState.gameStatus == GameStatus.PLAYING &&
            gameState.currentTurn != null &&
            !gameState.isDecidingTurn
        ) {
            while (true) {
                delay(100)
                gameState.tickTime(100)
            }
        }
    }

    LaunchedEffect(gameState.currentTurn, gameState.gameStatus) {
        if (gameState.gameStatus == GameStatus.PLAYING &&
            gameState.currentTurn == aiColor &&
            !gameState.isDecidingTurn
        ) {
            try {
                isThinking = true

                val move = chessAI.calculateBestMove(
                    gameState.internalBoard,
                    aiColor,
                    settings.difficultyDepth
                )

                if (move != null) {
                    delay(600)
                    gameState.executeMove(move)
                }
            } finally {
                isThinking = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF121212))
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 24.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .background(SurfaceDark, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = Color.White
                    )
                }

                if (gameState.activePuzzle != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 52.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val puzzle = gameState.activePuzzle!!
                        Text(
                            text = puzzle.white + " vs " + puzzle.black,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )

                        val subtitle = buildString {
                            if (puzzle.era.isNotEmpty()) append(puzzle.era)
                            if (puzzle.year > 0) {
                                if (isNotEmpty()) append(", ")
                                append(puzzle.year)
                            }
                        }
                        if (subtitle.isNotEmpty()) {
                            Text(
                                text = subtitle,
                                color = TealAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    val turnText = when (gameState.gameStatus) {
                        GameStatus.CHECKMATE -> "CHECKMATE!"
                        GameStatus.STALEMATE -> "STALEMATE"
                        GameStatus.PUZZLE_SOLVED -> "PUZZLE SOLVED!"
                        GameStatus.PLAYING -> when {
                            gameState.checkedKingColor != null -> "CHECK!"
                            isThinking -> "AI calculating..."
                            gameState.currentTurn == userColor -> "Your Turn"
                            else -> "Deciding..."
                        }

                        else -> ""
                    }

                    Text(
                        text = turnText,
                        color = if (
                            gameState.checkedKingColor != null ||
                            gameState.gameStatus == GameStatus.CHECKMATE
                        ) {
                            Color(0xFFEF5350)
                        } else {
                            Color.White
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            if (gameState.activePuzzle != null) {
                val puzzle = gameState.activePuzzle!!
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceDark)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = puzzle.context,
                        color = Color(0xFFE0E0E0),
                        fontSize = 14.sp
                    )

                    HorizontalDivider(
                        color = SurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    val details = buildList {
                        if (puzzle.site.isNotBlank()) add("📍" to puzzle.site)
                        if (puzzle.result.isNotBlank()) add("🏆" to puzzle.result)
                        if (puzzle.eco.isNotBlank()) add("📖" to puzzle.eco)
                        if (puzzle.opening.isNotBlank()) add("♟" to puzzle.opening)
                        if (puzzle.sourceBook.isNotBlank()) add("📚" to puzzle.sourceBook)
                    }

                    for ((icon, value) in details) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(text = icon, fontSize = 13.sp)
                            Text(
                                text = value,
                                color = TextMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (settings.timersEnabled) {
                        PlayerTimer(
                            timeMillis = gameState.blackTimeMillis,
                            isActive = gameState.currentTurn == aiColor && !gameState.isDecidingTurn,
                            playerName = "AI (${aiColor.name})"
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    ChessBoard(
                        boardState = gameState.uiBoard,
                        selectedPosition = gameState.selectedPosition,
                        validMoves = gameState.validMoves,
                        checkedKingColor = gameState.checkedKingColor,
                        lastMove = if (settings.highlightLastMove) gameState.lastMove else null,
                        lightSquareColor = settings.theme.light,
                        darkSquareColor = settings.theme.dark,
                        modifier = Modifier.alpha(
                            if (gameState.isDecidingTurn || isThinking) 0.5f else 1f
                        ),
                        onSquareClick = { pos ->
                            if (!gameState.isDecidingTurn &&
                                !isThinking &&
                                gameState.currentTurn == userColor
                            ) {
                                gameState.onSquareClicked(pos)
                            }
                        }
                    )

                    if (settings.timersEnabled) {
                        Spacer(modifier = Modifier.height(16.dp))
                        PlayerTimer(
                            timeMillis = gameState.whiteTimeMillis,
                            isActive = gameState.currentTurn == userColor && !gameState.isDecidingTurn,
                            playerName = "You (${userColor.name})"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.navigationBarsPadding())
        }

        if (gameState.isDecidingTurn) {
            TurnDeciderAnimation(onDecided = { gameState.finishCoinToss(it) })
        }

        if (gameState.gameStatus != GameStatus.PLAYING) {
            GameOverDialog(
                status = gameState.gameStatus,
                winnerColor = when (gameState.gameStatus) {
                    GameStatus.CHECKMATE ->
                        if (gameState.currentTurn == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE

                    GameStatus.TIMEOUT_WHITE -> PieceColor.BLACK
                    GameStatus.TIMEOUT_BLACK -> PieceColor.WHITE
                    GameStatus.PUZZLE_SOLVED -> userColor
                    else -> null
                },
                onPlayAgain = { gameState.prepareNewGame(settings.timerMinutes) }
            )
        }
    }
}

@Composable
fun PlayerTimer(timeMillis: Long, isActive: Boolean, playerName: String) {
    val totalSeconds = timeMillis / 1000
    val timeString = "${(totalSeconds / 60).toString().padStart(2, '0')}:${
        (totalSeconds % 60).toString().padStart(2, '0')
    }"

    val textColor by animateColorAsState(
        targetValue = if (isActive) Color.White else TextMuted,
        label = "TimerText"
    )

    val gradientAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(400),
        label = "TimerBg"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDark)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .alpha(gradientAlpha)
                .background(CyberMagentaGradient)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = playerName,
                color = textColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = timeString,
                color = textColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GameOverDialog(
    status: GameStatus,
    winnerColor: PieceColor?,
    onPlayAgain: () -> Unit
) {
    val titleText = when (status) {
        GameStatus.STALEMATE -> "Draw"
        GameStatus.TIMEOUT_WHITE -> "White out of time!"
        GameStatus.TIMEOUT_BLACK -> "Black out of time!"
        GameStatus.CHECKMATE ->
            "${winnerColor?.name?.lowercase()?.replaceFirstChar { it.uppercase() }} Wins!"

        GameStatus.PUZZLE_SOLVED -> "Brilliant!"
        else -> ""
    }

    AlertDialog(
        onDismissRequest = {},
        icon = {
            Text(
                text = when {
                    status == GameStatus.STALEMATE -> "🤝"
                    status.name.contains("TIMEOUT") -> "⏰"
                    else -> "👑"
                },
                fontSize = 48.sp
            )
        },
        title = {
            Text(
                text = titleText,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = "Would you like to play another game?",
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(CyberMagentaGradient)
                    .clickable { onPlayAgain() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "PLAY AGAIN",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        containerColor = SurfaceDark,
        titleContentColor = Color.White,
        textContentColor = Color(0xFFE0E0E0),
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun TurnDeciderAnimation(onDecided: (PieceColor) -> Unit) {
    val rotationY = remember { Animatable(0f) }
    val scale = remember { Animatable(0.5f) }
    val alpha = remember { Animatable(1f) }
    var chosenColor by remember { mutableStateOf<PieceColor?>(null) }

    LaunchedEffect(Unit) {
        val isWhiteStart = Random.nextBoolean()
        chosenColor = if (isWhiteStart) PieceColor.WHITE else PieceColor.BLACK

        launch {
            scale.animateTo(1.5f, tween(800, easing = EaseOutBack))
        }

        rotationY.animateTo(
            targetValue = (360f * 15f) + if (isWhiteStart) 0f else 180f,
            animationSpec = tween(3500, easing = FastOutSlowInEasing)
        )

        scale.animateTo(1.8f, tween(200, easing = EaseOut))
        scale.animateTo(1.5f, tween(300, easing = EaseIn))

        delay(800)

        launch {
            scale.animateTo(3f, tween(400))
        }

        alpha.animateTo(0f, tween(400))
        onDecided(chosenColor!!)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f * alpha.value)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Who plays first?",
                color = Color.White.copy(alpha = alpha.value),
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier.padding(bottom = 32.dp)
            )

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        this.rotationY = rotationY.value
                        scaleX = scale.value
                        scaleY = scale.value
                        this.alpha = alpha.value
                        cameraDistance = 12f * density
                    }
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(Color.Gray.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "♚",
                    fontSize = 64.sp,
                    color = if ((rotationY.value % 360) < 90f || (rotationY.value % 360) > 270f) {
                        Color.White
                    } else {
                        Color.Black
                    },
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ChessBoard(
    boardState: ImmutableBoard,
    selectedPosition: Position?,
    validMoves: Set<Position>,
    checkedKingColor: PieceColor?,
    lastMove: Move?,
    lightSquareColor: Color,
    darkSquareColor: Color,
    modifier: Modifier = Modifier,
    onSquareClick: (Position) -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black)
            .padding(4.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (row in 0..7) {
                Row(modifier = Modifier.weight(1f)) {
                    for (col in 0..7) {
                        key(row, col) {
                            val pos = getPos(row, col)
                            val piece = boardState.squares[pos.index]
                            val clickAction = remember(pos) { { onSquareClick(pos) } }
                            val isLastMove = pos == lastMove?.from || pos == lastMove?.to

                            ChessSquare(
                                modifier = Modifier.weight(1f),
                                piece = piece,
                                isLightSquare = (row + col) % 2 == 0,
                                isSelected = pos == selectedPosition,
                                isValidMove = pos in validMoves,
                                isLastMove = isLastMove,
                                isKingInDanger = piece?.type == PieceType.KING && piece.color == checkedKingColor,
                                lightColor = lightSquareColor,
                                darkColor = darkSquareColor,
                                onClick = clickAction
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChessSquare(
    modifier: Modifier = Modifier,
    piece: Piece?,
    isLightSquare: Boolean,
    isSelected: Boolean,
    isValidMove: Boolean,
    isLastMove: Boolean,
    isKingInDanger: Boolean,
    lightColor: Color,
    darkColor: Color,
    onClick: () -> Unit
) {
    val targetBackgroundColor = when {
        isKingInDanger -> Color(0xFFE53935)
        isSelected -> MagentaAccent.copy(alpha = 0.4f)
        isLightSquare -> lightColor
        else -> darkColor
    }

    val animatedBackgroundColor by animateColorAsState(
        targetValue = targetBackgroundColor,
        animationSpec = tween(300),
        label = "SquareColor"
    )

    val baseScale = remember { Animatable(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "SelectPulse")
    val selectedScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = androidx.compose.animation.core.EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SelectedScale"
    )

    LaunchedEffect(isKingInDanger) {
        if (isKingInDanger) {
            baseScale.animateTo(1.4f, tween(100, easing = FastOutLinearInEasing))
            baseScale.animateTo(1f, tween(300, easing = LinearOutSlowInEasing))
        } else {
            baseScale.snapTo(1f)
        }
    }

    val validMoveAlpha by animateFloatAsState(
        targetValue = if (isValidMove) 1f else 0f,
        animationSpec = tween(200),
        label = "ValidMoveAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(animatedBackgroundColor)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (isLastMove) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(4.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(TealAccent.copy(alpha = 0.7f))
                )
            }
        }

        if (piece != null) {
            Text(
                text = piece.symbol,
                fontSize = 36.sp,
                color = if (piece.color == PieceColor.WHITE) Color.White else Color.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.scale(if (isSelected) selectedScale else baseScale.value)
            )
        }

        if (isValidMove) {
            Box(
                modifier = Modifier
                    .size(if (piece != null) 36.dp else 12.dp)
                    .alpha(validMoveAlpha)
                    .clip(CircleShape)
                    .background(
                        if (piece != null) {
                            Color.Transparent
                        } else {
                            MagentaAccent.copy(alpha = 0.8f)
                        }
                    )
                    .border(
                        width = if (piece != null) 3.dp else 0.dp,
                        color = MagentaAccent.copy(alpha = 0.8f),
                        shape = CircleShape
                    )
            )
        }
    }
}