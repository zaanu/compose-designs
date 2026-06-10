import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.sin
import kotlin.math.abs

// ── Palette ──────────────────────────────────────────────────────────────────
private val C_FRAME         = Color(0xFF292420)
private val C_WOOD          = Color(0xFFD4B896)
private val C_WOOD_DARK     = Color(0xFFB08050)
private val C_WOOD_LIGHT    = Color(0xFFE8D4B8)
private val C_WHITE_ROOM    = Color(0xFFF5F5F0)
private val C_OFF_WHITE     = Color(0xFFECEAE5)
private val C_STAIR_AREA    = Color(0xFFE0D5C5)
private val C_WINDOW_GLASS  = Color(0xFFD4E8F2)
private val C_BED_FRAME     = Color(0xFFA87850)
private val C_LINEN         = Color(0xFFF2F0EC)
private val C_SOFA          = Color(0xFFBEB5A8)
private val C_SOFA_LIGHT    = Color(0xFFCEC5B8)
private val C_SOFA_DARK     = Color(0xFF6A5A4A)
private val C_CABINET       = Color(0xFFF5F2EE)
private val C_COUNTER       = Color(0xFFE0DDD8)
private val C_PERSON        = Color(0xFF8A7560)
private val C_CONCRETE      = Color(0xFFCDC9C4)
private val C_CONCRETE_DARK = Color(0xFF9E9A95)
private val C_CONCRETE_LITE = Color(0xFFEBE8E4)
private val C_PLANT         = Color(0xFF6A8A58)
private val C_PLANT_POT     = Color(0xFF9A7A5A)

// ── Draw helpers ─────────────────────────────────────────────────────────────

private fun DrawScope.bed(x: Float, y: Float, w: Float, h: Float) {
    drawRect(C_BED_FRAME, Offset(x, y), Size(w * 0.12f, h))
    drawRect(C_BED_FRAME, Offset(x, y + h * 0.85f), Size(w, h * 0.15f))
    drawRect(C_LINEN, Offset(x + w * 0.12f, y + h * 0.05f), Size(w * 0.85f, h * 0.8f))
    drawRoundRect(Color(0xFFF8F6F2), Offset(x + w * 0.14f, y + h * 0.07f),
        Size(w * 0.22f, h * 0.33f), CornerRadius(4f))
    drawRect(Color(0xFFEEECE8), Offset(x + w * 0.14f, y + h * 0.44f), Size(w * 0.83f, h * 0.38f))
}

private fun DrawScope.sofa(x: Float, y: Float, w: Float, h: Float) {
    val armW = w * 0.07f; val backH = h * 0.42f; val seatH = h * 0.42f; val legH = h * 0.16f
    drawRect(C_SOFA, Offset(x + armW, y), Size(w - armW * 2, backH))
    drawRect(C_SOFA, Offset(x, y + backH * 0.15f), Size(armW, backH + seatH))
    drawRect(C_SOFA, Offset(x + w - armW, y + backH * 0.15f), Size(armW, backH + seatH))
    drawRect(C_SOFA_LIGHT, Offset(x + armW, y + backH), Size(w - armW * 2, seatH))
    val cw = (w - armW * 2) / 3f
    for (i in 1..2) drawLine(C_SOFA.copy(alpha = 0.5f),
        Offset(x + armW + cw * i, y + backH), Offset(x + armW + cw * i, y + backH + seatH), 1.5f)
    drawRect(C_SOFA_DARK, Offset(x + armW, y + backH + seatH), Size(w * 0.06f, legH))
    drawRect(C_SOFA_DARK, Offset(x + w - armW - w * 0.06f, y + backH + seatH), Size(w * 0.06f, legH))
}

private fun DrawScope.coffeeTable(x: Float, y: Float, w: Float, h: Float) {
    drawRect(C_WOOD_LIGHT, Offset(x, y), Size(w, h * 0.22f))
    drawLine(C_WOOD_DARK, Offset(x, y), Offset(x + w, y), 2f)
    val lw = w * 0.06f
    drawRect(C_WOOD_DARK, Offset(x + lw, y + h * 0.22f), Size(lw, h * 0.78f))
    drawRect(C_WOOD_DARK, Offset(x + w - lw * 2, y + h * 0.22f), Size(lw, h * 0.78f))
}

private fun DrawScope.kitchenCounter(x: Float, y: Float, w: Float, h: Float) {
    val upperH = h * 0.35f; val gap = h * 0.08f; val lowerH = h * 0.45f; val dw = w / 4f
    drawRect(C_CABINET, Offset(x, y), Size(w, upperH))
    for (i in 0..3) {
        drawRoundRect(C_OFF_WHITE, Offset(x + dw * i + 3, y + 3), Size(dw - 6, upperH - 6),
            CornerRadius(2f), style = Stroke(1.5f))
        drawLine(C_CONCRETE_DARK, Offset(x + dw * i + dw * 0.3f, y + upperH * 0.78f),
            Offset(x + dw * i + dw * 0.7f, y + upperH * 0.78f), 2f)
    }
    drawRect(C_COUNTER, Offset(x, y + upperH + gap), Size(w, h * 0.04f))
    drawRect(C_CABINET, Offset(x, y + upperH + gap + h * 0.04f), Size(w, lowerH))
    for (i in 0..3) {
        drawRoundRect(C_OFF_WHITE, Offset(x + dw * i + 3, y + upperH + gap + h * 0.06f),
            Size(dw - 6, lowerH - h * 0.04f), CornerRadius(2f), style = Stroke(1.5f))
        drawLine(C_CONCRETE_DARK, Offset(x + dw * i + dw * 0.3f, y + upperH + gap + h * 0.3f),
            Offset(x + dw * i + dw * 0.7f, y + upperH + gap + h * 0.3f), 2f)
    }
}

private fun DrawScope.roomWindow(x: Float, y: Float, w: Float, h: Float,
                                  frameColor: Color = C_WOOD_DARK) {
    drawRect(frameColor, Offset(x, y), Size(w, h))
    val ins = w * 0.07f
    drawRect(C_WINDOW_GLASS, Offset(x + ins, y + ins), Size(w - ins * 2, h - ins * 2))
    drawLine(frameColor, Offset(x + w / 2, y), Offset(x + w / 2, y + h), 2.5f)
    drawLine(frameColor, Offset(x, y + h * 0.44f), Offset(x + w, y + h * 0.44f), 2f)
}

private fun DrawScope.spiralStair(cx: Float, top: Float, w: Float, h: Float) {
    drawLine(C_WOOD_DARK, Offset(cx, top), Offset(cx, top + h), 5f)
    val steps = 9
    val sh = h / steps
    for (i in 0 until steps) {
        val y = top + sh * i + sh * 0.28f
        val toRight = i % 2 == 0
        val sw = w * 0.46f
        val sx = if (toRight) cx else cx - sw
        drawRect(C_WOOD_LIGHT, Offset(sx, y), Size(sw, sh * 0.38f))
        drawLine(C_WOOD_DARK, Offset(sx, y), Offset(sx + sw, y), 1.5f)
        drawCircle(C_WOOD_DARK, 3f, Offset(if (toRight) sx + sw - 4 else sx + 4, y + 2))
    }
    // handrail curve approximation
    val path = Path()
    for (i in 0..steps * 4) {
        val t = i.toFloat() / (steps * 4)
        val rx = cx + w * 0.46f * sin(t * Math.PI.toFloat() * steps * 0.5f) * 0.6f
        val ry = top + h * t
        if (i == 0) path.moveTo(rx, ry) else path.lineTo(rx, ry)
    }
    drawPath(path, C_WOOD_DARK, style = Stroke(2f))
}

private fun DrawScope.linearStair(x: Float, y: Float, w: Float, h: Float, steps: Int = 6) {
    val sw = w / steps; val sh = h / steps
    for (i in 0 until steps) {
        val sx = x + sw * i; val sy = y + h - sh * (i + 1)
        drawRect(C_WOOD_LIGHT, Offset(sx, sy), Size(sw, sh))
        drawLine(C_WOOD_DARK, Offset(sx, sy), Offset(sx + sw, sy), 1.5f)
        drawLine(C_WOOD_DARK, Offset(sx + sw, sy), Offset(sx + sw, sy + sh), 1f)
    }
}

private fun DrawScope.person(cx: Float, bottom: Float, totalH: Float, color: Color = C_PERSON) {
    val r = totalH * 0.11f; val legH = totalH * 0.38f; val bodyH = totalH * 0.38f
    drawCircle(color, r, Offset(cx, bottom - legH - bodyH - r))
    drawLine(color, Offset(cx, bottom - legH - bodyH), Offset(cx, bottom - legH), totalH * 0.09f)
    drawLine(color, Offset(cx, bottom - legH), Offset(cx - totalH * 0.07f, bottom), totalH * 0.07f)
    drawLine(color, Offset(cx, bottom - legH), Offset(cx + totalH * 0.05f, bottom), totalH * 0.07f)
    drawLine(color, Offset(cx, bottom - legH - bodyH * 0.7f),
        Offset(cx - totalH * 0.11f, bottom - legH - bodyH * 0.3f), totalH * 0.065f)
    drawLine(color, Offset(cx, bottom - legH - bodyH * 0.7f),
        Offset(cx + totalH * 0.1f, bottom - legH - bodyH * 0.35f), totalH * 0.065f)
}

private fun DrawScope.plant(cx: Float, bottom: Float, h: Float) {
    drawRect(C_PLANT_POT, Offset(cx - h * 0.1f, bottom - h * 0.3f), Size(h * 0.2f, h * 0.3f))
    drawCircle(C_PLANT, h * 0.22f, Offset(cx, bottom - h * 0.52f))
    drawCircle(C_PLANT.copy(alpha = 0.75f), h * 0.14f, Offset(cx - h * 0.15f, bottom - h * 0.44f))
    drawCircle(C_PLANT.copy(alpha = 0.75f), h * 0.13f, Offset(cx + h * 0.14f, bottom - h * 0.42f))
}

private fun DrawScope.bookshelf(x: Float, y: Float, w: Float, h: Float) {
    drawRect(C_WOOD_DARK.copy(alpha = 0.55f), Offset(x, y), Size(w, h))
    val rows = 6; val cols = 3
    val bh = h * 0.12f; val rowGap = h / rows
    val colors = listOf(Color(0xFF8A6A4A), Color(0xFFB08050), Color(0xFF6A5A40),
        Color(0xFFA08868), Color(0xFF7A6048))
    for (r in 0 until rows) for (c in 0 until cols) {
        val bw = w / cols * 0.78f
        drawRect(colors[(r * cols + c) % colors.size],
            Offset(x + w / cols * c + 3, y + rowGap * r + (rowGap - bh) * 0.5f),
            Size(bw, bh))
    }
}

// ── Image 1: Warm steel-frame 3-floor cross section ──────────────────────────

@Composable
fun WarmHouseCrossSection(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val W = size.width; val H = size.height
        val frame = W * 0.022f; val divH = H * 0.038f
        val floorH = (H - frame * 2f - divH * 2f) / 3f
        fun ft(i: Int) = frame + i * (floorH + divH)

        val leftW = W * 0.415f; val ctrW = W * 0.165f
        val rightW = W - frame * 2 - leftW - ctrW
        val leftX = frame; val ctrX = leftX + leftW; val rightX = ctrX + ctrW

        // outer frame
        drawRect(C_FRAME, Offset(0f, 0f), Size(W, frame))
        drawRect(C_FRAME, Offset(0f, H - frame), Size(W, frame))
        drawRect(C_FRAME, Offset(0f, 0f), Size(frame, H))
        drawRect(C_FRAME, Offset(W - frame, 0f), Size(frame, H))
        // right window post
        drawRect(C_WOOD_DARK, Offset(rightX + rightW * 0.7f, frame), Size(W * 0.015f, H - frame * 2))

        for (floor in 0..2) {
            val top = ft(floor); val bot = top + floorH
            if (floor < 2) drawRect(C_FRAME, Offset(0f, bot), Size(W, divH))

            // room fills
            drawRect(C_WOOD, Offset(leftX, top), Size(leftW, floorH))
            for (g in 1..10) {
                val gx = leftX + leftW * g / 11f
                drawLine(C_WOOD_LIGHT.copy(alpha = 0.32f), Offset(gx, top), Offset(gx, bot), 1f)
            }
            drawRect(C_STAIR_AREA, Offset(ctrX, top), Size(ctrW, floorH))
            drawRect(C_WHITE_ROOM, Offset(rightX, top), Size(rightW, floorH))
            roomWindow(rightX + rightW * 0.7f, top + floorH * 0.1f, rightW * 0.26f, floorH * 0.7f)

            when (floor) {
                0 -> { // bedroom + home office
                    bed(leftX + leftW * 0.04f, top + floorH * 0.18f, leftW * 0.76f, floorH * 0.62f)
                    // door
                    val dw = ctrW * 0.52f; val dh = floorH * 0.66f
                    drawRect(C_WOOD_DARK, Offset(ctrX + (ctrW - dw) / 2, top + floorH * 0.3f), Size(dw, dh))
                    drawRect(Color(0xFF5C3A1E), Offset(ctrX + (ctrW - dw) / 2 + 3, top + floorH * 0.32f),
                        Size(dw - 6, dh - 4))
                    spiralStair(ctrX + ctrW * 0.5f, top + floorH * 0.38f, ctrW * 1.1f, floorH * 0.58f)
                    // desk
                    val deskL = rightX + rightW * 0.09f; val deskW = rightW * 0.52f
                    val deskT = top + floorH * 0.52f
                    drawRect(C_OFF_WHITE, Offset(deskL, deskT), Size(deskW, floorH * 0.1f))
                    drawRect(Color(0xFF1E1E1E), Offset(deskL + deskW * 0.38f, deskT - floorH * 0.18f),
                        Size(deskW * 0.28f, floorH * 0.16f))
                    drawLine(Color(0xFF888888), Offset(deskL + deskW * 0.52f, deskT - floorH * 0.02f),
                        Offset(deskL + deskW * 0.52f, deskT), 3f)
                    // chairs
                    for (cx in listOf(0.1f, 0.64f)) {
                        drawRect(Color(0xFF3A3A3A), Offset(deskL + deskW * cx, deskT + floorH * 0.12f),
                            Size(deskW * 0.18f, floorH * 0.25f))
                        drawLine(Color(0xFF555555),
                            Offset(deskL + deskW * cx + deskW * 0.03f, deskT + floorH * 0.37f),
                            Offset(deskL + deskW * cx, deskT + floorH * 0.49f), 2f)
                        drawLine(Color(0xFF555555),
                            Offset(deskL + deskW * cx + deskW * 0.14f, deskT + floorH * 0.37f),
                            Offset(deskL + deskW * cx + deskW * 0.18f, deskT + floorH * 0.49f), 2f)
                    }
                }
                1 -> { // bedroom + kitchen
                    bed(leftX + leftW * 0.04f, top + floorH * 0.18f, leftW * 0.76f, floorH * 0.62f)
                    spiralStair(ctrX + ctrW * 0.5f, top, ctrW * 1.1f, floorH)
                    val dw = ctrW * 0.42f
                    drawRect(C_WOOD_DARK, Offset(ctrX + ctrW * 0.5f, top + floorH * 0.3f), Size(dw, floorH * 0.64f))
                    drawRect(Color(0xFF5C3A1E), Offset(ctrX + ctrW * 0.52f, top + floorH * 0.32f),
                        Size(dw - 4, floorH * 0.62f - 4))
                    kitchenCounter(rightX + rightW * 0.02f, top + floorH * 0.1f, rightW * 0.62f, floorH * 0.82f)
                    drawRect(Color(0xFF2A2A2A), Offset(rightX + rightW * 0.04f, top + floorH * 0.52f),
                        Size(rightW * 0.14f, floorH * 0.3f))
                    drawRect(Color(0xFF0A0A0A), Offset(rightX + rightW * 0.055f, top + floorH * 0.54f),
                        Size(rightW * 0.11f, floorH * 0.12f))
                    drawLine(Color(0xFF9A9A9A), Offset(rightX + rightW * 0.42f, top + floorH * 0.44f),
                        Offset(rightX + rightW * 0.42f, top + floorH * 0.52f), 3f)
                    drawLine(Color(0xFF9A9A9A), Offset(rightX + rightW * 0.38f, top + floorH * 0.44f),
                        Offset(rightX + rightW * 0.46f, top + floorH * 0.44f), 3f)
                }
                2 -> { // living room + kitchen island
                    sofa(leftX + leftW * 0.02f, top + floorH * 0.44f, leftW * 0.72f, floorH * 0.48f)
                    coffeeTable(leftX + leftW * 0.18f, top + floorH * 0.76f, leftW * 0.34f, floorH * 0.2f)
                    person(leftX + leftW * 0.8f, top + floorH * 0.98f, floorH * 0.72f)
                    spiralStair(ctrX + ctrW * 0.5f, top, ctrW * 1.1f, floorH * 0.78f)
                    val isW = rightW * 0.52f; val isT = top + floorH * 0.52f
                    drawRect(Color.White, Offset(rightX + rightW * 0.05f, isT), Size(isW, floorH * 0.14f))
                    drawLine(C_COUNTER, Offset(rightX + rightW * 0.05f, isT),
                        Offset(rightX + rightW * 0.05f + isW, isT), 3f)
                    drawRect(C_CABINET, Offset(rightX + rightW * 0.05f, isT + floorH * 0.14f),
                        Size(isW, floorH * 0.28f))
                    person(rightX + rightW * 0.72f, top + floorH * 0.98f, floorH * 0.68f, Color(0xFF9A8070))
                }
            }
        }
    }
}

// ── Image 2: Modern concrete 3-floor cross section ───────────────────────────

@Composable
fun ModernHouseCrossSection(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val W = size.width; val H = size.height
        val frame = W * 0.024f; val divH = H * 0.032f
        val floorH = (H - frame * 2f - divH * 2f) / 3f
        fun ft(i: Int) = frame + i * (floorH + divH)

        val leftInset = W * 0.11f; val rightInset = W * 0.07f
        val bLeft = leftInset; val bRight = W - rightInset; val bW = bRight - bLeft

        // background
        drawRect(Color(0xFFEEECE8), Offset(0f, 0f), Size(W, H))
        // structural columns
        drawRect(C_CONCRETE, Offset(bLeft, frame), Size(frame, H - frame * 2))
        drawRect(C_CONCRETE, Offset(bRight - frame, frame), Size(frame, H - frame * 2))
        drawRect(C_CONCRETE, Offset(bLeft, H - frame), Size(bW, frame))

        val iLeft = bLeft + frame; val iRight = bRight - frame; val iW = iRight - iLeft
        val cDivX = iLeft + iW * 0.48f; val cDivW = frame * 0.85f

        for (floor in 0..2) {
            val top = ft(floor); val bot = top + floorH
            if (floor < 2) drawRect(C_CONCRETE, Offset(bLeft, bot), Size(bW, divH))

            drawRect(C_CONCRETE_LITE, Offset(iLeft, top), Size(iW, floorH))
            drawRect(Color(0xFF5A5550), Offset(cDivX, top), Size(cDivW, floorH))

            val lW = cDivX - iLeft; val rLeft = cDivX + cDivW; val rW = iRight - rLeft

            when (floor) {
                0 -> { // rooftop terrace + gym/library
                    // skylight
                    val paneW = lW / 5f
                    drawRect(C_WINDOW_GLASS.copy(alpha = 0.38f), Offset(iLeft, top), Size(lW, floorH * 0.07f))
                    for (b in 0..5) drawLine(Color(0xFF5A5550),
                        Offset(iLeft + paneW * b, top), Offset(iLeft + paneW * b, top + floorH * 0.08f), 4f)
                    // terrace
                    drawRect(Color(0xFFE0DDD8), Offset(iLeft, top), Size(lW, floorH))
                    sofa(iLeft + lW * 0.06f, top + floorH * 0.52f, lW * 0.5f, floorH * 0.38f)
                    for (px in listOf(0.04f, 0.24f, 0.52f, 0.72f))
                        plant(iLeft + lW * px + lW * 0.04f, top + floorH * 0.62f, floorH * 0.52f)
                    // gym
                    drawRect(Color(0xFF3A3838), Offset(rLeft + rW * 0.05f, top + floorH * 0.5f),
                        Size(rW * 0.24f, floorH * 0.38f))
                    drawRect(Color(0xFF5A5858), Offset(rLeft + rW * 0.08f, top + floorH * 0.35f),
                        Size(rW * 0.1f, floorH * 0.16f))
                    // bookshelf
                    bookshelf(rLeft + rW * 0.56f, top + floorH * 0.04f, rW * 0.38f, floorH * 0.92f)
                }
                1 -> { // living room + bedroom+office
                    // curtains
                    drawRect(Color(0xFFB8B0A8), Offset(iLeft + 2, top), Size(lW * 0.055f, floorH))
                    drawRect(Color(0xFFB8B0A8), Offset(iLeft + lW * 0.38f, top), Size(lW * 0.055f, floorH))
                    sofa(iLeft + lW * 0.05f, top + floorH * 0.52f, lW * 0.46f, floorH * 0.38f)
                    coffeeTable(iLeft + lW * 0.12f, top + floorH * 0.76f, lW * 0.2f, floorH * 0.17f)
                    // floor lamp
                    drawLine(Color(0xFF3A3A3A), Offset(iLeft + lW * 0.55f, top + floorH * 0.28f),
                        Offset(iLeft + lW * 0.52f, top + floorH * 0.86f), 3f)
                    drawCircle(Color(0xFFE8D898), 12f, Offset(iLeft + lW * 0.55f, top + floorH * 0.28f))
                    plant(iLeft + lW * 0.02f, top + floorH * 0.88f, floorH * 0.34f)
                    linearStair(iLeft + lW * 0.62f, top + floorH * 0.3f, lW * 0.27f, floorH * 0.65f, 5)
                    // bed + pendant + desk + bookshelf
                    bed(rLeft + rW * 0.03f, top + floorH * 0.32f, rW * 0.32f, floorH * 0.52f)
                    for (px in listOf(0.15f, 0.46f)) {
                        drawLine(Color(0xFF2A2A2A), Offset(rLeft + rW * px, top),
                            Offset(rLeft + rW * px, top + floorH * 0.3f), 1.5f)
                        drawCircle(Color(0xFFD0A848), 8f, Offset(rLeft + rW * px, top + floorH * 0.3f))
                    }
                    drawRect(C_OFF_WHITE, Offset(rLeft + rW * 0.38f, top + floorH * 0.5f),
                        Size(rW * 0.28f, floorH * 0.09f))
                    drawRect(Color(0xFF1A1A1A), Offset(rLeft + rW * 0.43f, top + floorH * 0.35f),
                        Size(rW * 0.18f, floorH * 0.14f))
                    bookshelf(iRight - rW * 0.3f, top + floorH * 0.04f, rW * 0.28f, floorH * 0.9f)
                    plant(rLeft + rW * 0.72f, top + floorH * 0.94f, floorH * 0.3f)
                }
                2 -> { // living room + kitchen/dining
                    // TV wall
                    drawRect(Color(0xFFD8D4CE), Offset(iLeft + 2, top + floorH * 0.28f),
                        Size(lW * 0.11f, floorH * 0.58f))
                    drawRect(Color(0xFF1A1A1A), Offset(iLeft + 4, top + floorH * 0.3f),
                        Size(lW * 0.09f, floorH * 0.2f))
                    sofa(iLeft + lW * 0.14f, top + floorH * 0.54f, lW * 0.44f, floorH * 0.36f)
                    coffeeTable(iLeft + lW * 0.2f, top + floorH * 0.76f, lW * 0.18f, floorH * 0.16f)
                    plant(iLeft + lW * 0.05f, top + floorH * 0.9f, floorH * 0.34f)
                    plant(iLeft + lW * 0.62f, top + floorH * 0.9f, floorH * 0.3f)
                    linearStair(iLeft + lW * 0.62f, top + floorH * 0.1f, lW * 0.22f, floorH * 0.82f, 6)
                    // kitchen units
                    kitchenCounter(rLeft + rW * 0.42f, top + floorH * 0.12f, rW * 0.55f, floorH * 0.78f)
                    drawRect(Color(0xFF5A4A3A), Offset(rLeft + rW * 0.44f, top + floorH * 0.45f),
                        Size(rW * 0.12f, floorH * 0.28f))
                    drawRect(Color(0xFF3A3A3A), Offset(rLeft + rW * 0.455f, top + floorH * 0.48f),
                        Size(rW * 0.09f, floorH * 0.1f))
                    for (bx in listOf(0f, 0.06f, 0.12f))
                        drawRect(Color(0xFF6A8A5A), Offset(rLeft + rW * (0.6f + bx), top + floorH * 0.25f),
                            Size(rW * 0.04f, floorH * 0.14f))
                    // dining table + chairs
                    val tLeft = rLeft + rW * 0.02f; val tW = rW * 0.38f
                    drawRect(Color.White, Offset(tLeft, top + floorH * 0.5f), Size(tW, floorH * 0.12f))
                    val cw2 = tW * 0.18f
                    for (i in 0..2) {
                        drawRect(Color(0xFFD8D4CE), Offset(tLeft + tW * 0.04f + tW * 0.28f * i,
                            top + floorH * 0.62f), Size(cw2, floorH * 0.22f))
                        drawRect(Color(0xFFD8D4CE), Offset(tLeft + tW * 0.04f + tW * 0.28f * i,
                            top + floorH * 0.32f), Size(cw2, floorH * 0.18f))
                    }
                }
            }
        }
    }
}

// ── Preview ───────────────────────────────────────────────────────────────────

@Preview(showBackground = true, widthDp = 400, heightDp = 920)
@Composable
fun HouseCrossSectionPreview() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF0F0EC))
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        WarmHouseCrossSection(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp).aspectRatio(1f)
        )
        Spacer(Modifier.height(28.dp))
        ModernHouseCrossSection(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp).aspectRatio(0.88f)
        )
        Spacer(Modifier.height(20.dp))
    }
}
