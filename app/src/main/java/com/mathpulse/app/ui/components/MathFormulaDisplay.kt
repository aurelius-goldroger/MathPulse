package com.mathpulse.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathpulse.app.domain.model.MathToken

private const val TABULAR_NUMERALS = "tnum"

/**
 * Ultra-low-latency native Jetpack Compose mathematical formula renderer.
 * Renders arithmetic, powers, square roots with Canvas vinculum, derivatives,
 * and definite integrals cleanly without WebView overhead or horizontal clipping.
 */
@Composable
fun MathFormulaDisplay(
    tokens: List<MathToken>,
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 44f,
    color: Color = MaterialTheme.colorScheme.onBackground
) {
    if (tokens.isEmpty()) {
        Box(modifier = modifier)
        return
    }

    val complexity = remember(tokens) { estimateTokenComplexity(tokens) }
    val hasCalculus = remember(tokens) { containsCalculusToken(tokens) }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val availableWidthDp = if (constraints.hasBoundedWidth) {
            maxWidth.value.coerceAtLeast(180f)
        } else {
            360f
        }
        val effectiveFontSizeSp = remember(complexity, hasCalculus, fontSizeSp, availableWidthDp) {
            computeFittedFontSizeSp(
                baseFontSizeSp = fontSizeSp,
                complexity = complexity,
                hasCalculus = hasCalculus,
                availableWidthDp = availableWidthDp
            )
        }

        MathTokenRow(
            tokens = tokens,
            fontSizeSp = effectiveFontSizeSp,
            color = color,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        )
    }
}

@Composable
private fun MathTokenRow(
    tokens: List<MathToken>,
    fontSizeSp: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        tokens.forEach { token ->
            RenderMathToken(
                token = token,
                fontSizeSp = fontSizeSp,
                color = color
            )
        }
    }
}

@Composable
private fun RenderMathToken(
    token: MathToken,
    fontSizeSp: Float,
    color: Color
) {
    when (token) {
        is MathToken.Text -> MathTextToken(
            value = token.value,
            fontSizeSp = fontSizeSp,
            color = color
        )

        is MathToken.Operator -> MathOperatorToken(
            symbol = token.symbol,
            fontSizeSp = fontSizeSp,
            color = color
        )

        is MathToken.Power -> MathPowerToken(
            base = token.base,
            exponent = token.exponent,
            fontSizeSp = fontSizeSp,
            color = color
        )

        is MathToken.SquareRoot -> MathSquareRootToken(
            radicand = token.radicand,
            fontSizeSp = fontSizeSp,
            color = color
        )

        is MathToken.Derivative -> MathDerivativeToken(
            expressionTokens = token.expressionTokens,
            evaluateAt = token.evaluateAt,
            fontSizeSp = fontSizeSp,
            color = color
        )

        is MathToken.DefiniteIntegral -> MathDefiniteIntegralToken(
            lowerBound = token.lowerBound,
            upperBound = token.upperBound,
            integrandTokens = token.integrandTokens,
            variable = token.variable,
            fontSizeSp = fontSizeSp,
            color = color
        )
    }
}

@Composable
private fun MathTextToken(
    value: String,
    fontSizeSp: Float,
    color: Color
) {
    Text(
        text = value,
        color = color,
        maxLines = 1,
        softWrap = false,
        style = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 1.15f).sp,
            fontFeatureSettings = TABULAR_NUMERALS
        )
    )
}

@Composable
private fun MathOperatorToken(
    symbol: String,
    fontSizeSp: Float,
    color: Color
) {
    val isBracket = symbol == "(" || symbol == ")" || symbol == "[" || symbol == "]"
    val operatorColor = if (isBracket) {
        color.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.primary
    }

    val startPadding = when (symbol) {
        "(", "[" -> (fontSizeSp * 0.08f).dp.coerceIn(1.5.dp, 6.dp)
        ")", "]" -> (fontSizeSp * 0.03f).dp.coerceIn(1.dp, 3.dp)
        else -> (fontSizeSp * 0.18f).dp.coerceIn(3.dp, 10.dp)
    }
    val endPadding = when (symbol) {
        "(", "[" -> (fontSizeSp * 0.03f).dp.coerceIn(1.dp, 3.dp)
        ")", "]" -> (fontSizeSp * 0.08f).dp.coerceIn(1.5.dp, 6.dp)
        else -> (fontSizeSp * 0.18f).dp.coerceIn(3.dp, 10.dp)
    }

    Text(
        text = symbol,
        color = operatorColor,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.padding(start = startPadding, end = endPadding),
        style = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = if (isBracket) FontWeight.Normal else FontWeight.Medium,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 1.15f).sp,
            fontFeatureSettings = TABULAR_NUMERALS
        )
    )
}

@Composable
private fun MathPowerToken(
    base: String,
    exponent: String,
    fontSizeSp: Float,
    color: Color
) {
    val exponentColor = MaterialTheme.colorScheme.secondary
    val exponentFontSizeSp = (fontSizeSp * 0.56f).coerceAtLeast(10f)
    val verticalLiftDp = (fontSizeSp * 0.14f).dp

    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = base,
            color = color,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.15f).sp,
                fontFeatureSettings = TABULAR_NUMERALS
            )
        )
        Text(
            text = exponent,
            color = exponentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .padding(start = 1.5.dp)
                .offset(y = -verticalLiftDp),
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = exponentFontSizeSp.sp,
                lineHeight = (exponentFontSizeSp * 1.05f).sp,
                fontFeatureSettings = TABULAR_NUMERALS
            )
        )
    }
}

@Composable
private fun MathSquareRootToken(
    radicand: String,
    fontSizeSp: Float,
    color: Color
) {
    val radicalColor = MaterialTheme.colorScheme.primary
    val hookWidth = (fontSizeSp * 0.58f).dp
    val topBarInset = (fontSizeSp * 0.14f).dp
    val endTailInset = (fontSizeSp * 0.14f).dp
    val strokeWidthDp = (fontSizeSp * 0.068f).dp.coerceIn(1.6.dp, 3.8.dp)
    val radicalPath = remember { Path() }

    Box(
        modifier = Modifier
            .drawBehind {
                val strokePx = strokeWidthDp.toPx()
                val hw = hookWidth.toPx()
                val w = size.width
                val h = size.height
                val topY = strokePx * 0.75f

                radicalPath.reset()
                radicalPath.moveTo(hw * 0.06f, h * 0.56f)
                radicalPath.lineTo(hw * 0.25f, h * 0.47f)
                radicalPath.lineTo(hw * 0.54f, h * 0.87f)
                radicalPath.lineTo(hw * 0.88f, topY)
                radicalPath.lineTo(w - strokePx * 0.4f, topY)

                drawPath(
                    path = radicalPath,
                    color = radicalColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
            .padding(
                start = hookWidth,
                top = topBarInset,
                end = endTailInset
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = radicand,
            color = color,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.12f).sp,
                fontFeatureSettings = TABULAR_NUMERALS
            )
        )
    }
}

@Composable
private fun MathDerivativeToken(
    expressionTokens: List<MathToken>,
    evaluateAt: Int?,
    fontSizeSp: Float,
    color: Color
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val fractionTextSizeSp = (fontSizeSp * 0.62f).coerceAtLeast(11f)
    val barWidth = (fontSizeSp * 0.96f).dp.coerceAtLeast(16.dp)
    val barThickness = (fontSizeSp * 0.055f).dp.coerceIn(1.4.dp, 3.dp)
    val pillFontSizeSp = (fontSizeSp * 0.44f).coerceIn(12f, 16f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (fontSizeSp >= 28f) 10.dp else 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "d",
                    color = accentColor,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Italic,
                        fontSize = fractionTextSizeSp.sp,
                        lineHeight = (fractionTextSizeSp * 1.05f).sp
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .height(barThickness)
                        .background(accentColor, RoundedCornerShape(1.dp))
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "dx",
                    color = accentColor,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Italic,
                        fontSize = fractionTextSizeSp.sp,
                        lineHeight = (fractionTextSizeSp * 1.05f).sp
                    )
                )
            }

            Spacer(modifier = Modifier.width((fontSizeSp * 0.14f).dp.coerceIn(3.dp, 8.dp)))

            Text(
                text = "(",
                color = color.copy(alpha = 0.72f),
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Light,
                    fontSize = (fontSizeSp * 1.08f).sp,
                    lineHeight = (fontSizeSp * 1.15f).sp
                )
            )

            MathTokenRow(
                tokens = expressionTokens,
                fontSizeSp = fontSizeSp,
                color = color,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            Text(
                text = ")",
                color = color.copy(alpha = 0.72f),
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Light,
                    fontSize = (fontSizeSp * 1.08f).sp,
                    lineHeight = (fontSizeSp * 1.15f).sp
                )
            )
        }

        if (evaluateAt != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                )
            ) {
                Text(
                    text = "em x = $evaluateAt",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = pillFontSizeSp.sp,
                        lineHeight = (pillFontSizeSp * 1.25f).sp,
                        fontFeatureSettings = TABULAR_NUMERALS
                    )
                )
            }
        }
    }
}

@Composable
private fun MathDefiniteIntegralToken(
    lowerBound: Int,
    upperBound: Int,
    integrandTokens: List<MathToken>,
    variable: String,
    fontSizeSp: Float,
    color: Color
) {
    val integralColor = MaterialTheme.colorScheme.primary
    val boundColor = MaterialTheme.colorScheme.secondary
    val integralHeight = (fontSizeSp * 1.72f).dp
    val integralWidth = (fontSizeSp * 0.54f).dp
    val strokeWidthDp = (fontSizeSp * 0.072f).dp.coerceIn(1.6.dp, 3.8.dp)
    val boundFontSizeSp = (fontSizeSp * 0.48f).coerceAtLeast(10f)
    val integralPath = remember { Path() }

    val needsParentheses = remember(integrandTokens) {
        integrandTokens.any { token ->
            token is MathToken.Operator && (token.symbol == "+" || token.symbol == "−" || token.symbol == "-")
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(
            modifier = Modifier.size(width = integralWidth, height = integralHeight)
        ) {
            val w = size.width
            val h = size.height
            val strokePx = strokeWidthDp.toPx()

            integralPath.reset()
            integralPath.moveTo(w * 0.90f, h * 0.09f)
            integralPath.cubicTo(
                x1 = w * 0.74f,
                y1 = h * 0.01f,
                x2 = w * 0.58f,
                y2 = h * 0.09f,
                x3 = w * 0.55f,
                y3 = h * 0.28f
            )
            integralPath.lineTo(w * 0.45f, h * 0.72f)
            integralPath.cubicTo(
                x1 = w * 0.42f,
                y1 = h * 0.91f,
                x2 = w * 0.26f,
                y2 = h * 0.99f,
                x3 = w * 0.10f,
                y3 = h * 0.91f
            )

            drawPath(
                path = integralPath,
                color = integralColor,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        Column(
            modifier = Modifier
                .height(integralHeight)
                .padding(start = 1.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = upperBound.toString(),
                color = boundColor,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = boundFontSizeSp.sp,
                    lineHeight = (boundFontSizeSp * 1.05f).sp,
                    fontFeatureSettings = TABULAR_NUMERALS
                )
            )
            Text(
                text = lowerBound.toString(),
                color = boundColor,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = boundFontSizeSp.sp,
                    lineHeight = (boundFontSizeSp * 1.05f).sp,
                    fontFeatureSettings = TABULAR_NUMERALS
                )
            )
        }

        Spacer(modifier = Modifier.width((fontSizeSp * 0.14f).dp.coerceIn(3.dp, 8.dp)))

        if (needsParentheses) {
            Text(
                text = "(",
                color = color.copy(alpha = 0.72f),
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Light,
                    fontSize = (fontSizeSp * 1.06f).sp,
                    lineHeight = (fontSizeSp * 1.15f).sp
                )
            )
        }

        MathTokenRow(
            tokens = integrandTokens,
            fontSizeSp = fontSizeSp,
            color = color,
            modifier = Modifier.padding(horizontal = if (needsParentheses) 2.dp else 0.dp)
        )

        if (needsParentheses) {
            Text(
                text = ")",
                color = color.copy(alpha = 0.72f),
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Light,
                    fontSize = (fontSizeSp * 1.06f).sp,
                    lineHeight = (fontSizeSp * 1.15f).sp
                )
            )
        }

        Spacer(modifier = Modifier.width((fontSizeSp * 0.18f).dp.coerceIn(4.dp, 10.dp)))

        Text(
            text = "d$variable",
            color = integralColor,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontStyle = FontStyle.Italic,
                fontSize = (fontSizeSp * 0.88f).sp,
                lineHeight = (fontSizeSp * 1.12f).sp
            )
        )
    }
}

private fun containsCalculusToken(tokens: List<MathToken>): Boolean =
    tokens.any { token ->
        when (token) {
            is MathToken.Derivative, is MathToken.DefiniteIntegral -> true
            else -> false
        }
    }

private fun estimateTokenComplexity(tokens: List<MathToken>): Float {
    var total = 0f
    for (token in tokens) {
        total += when (token) {
            is MathToken.Text -> token.value.length.coerceAtLeast(1) * 1.0f
            is MathToken.Operator -> when (token.symbol) {
                "(", ")", "[", "]" -> 0.85f
                else -> token.symbol.length + 1.25f
            }

            is MathToken.Power -> token.base.length + (token.exponent.length * 0.65f) + 0.35f
            is MathToken.SquareRoot -> token.radicand.length + 1.65f
            is MathToken.Derivative -> 4.1f + estimateTokenComplexity(token.expressionTokens)
            is MathToken.DefiniteIntegral -> {
                val boundChars = maxOf(
                    token.lowerBound.toString().length,
                    token.upperBound.toString().length
                )
                val parenAllowance = if (token.integrandTokens.any {
                        it is MathToken.Operator && (it.symbol == "+" || it.symbol == "−" || it.symbol == "-")
                    }
                ) 1.6f else 0f
                3.8f + (boundChars * 0.65f) + token.variable.length + parenAllowance +
                    estimateTokenComplexity(token.integrandTokens)
            }
        }
    }
    return total.coerceAtLeast(1f)
}

private fun computeFittedFontSizeSp(
    baseFontSizeSp: Float,
    complexity: Float,
    hasCalculus: Boolean,
    availableWidthDp: Float
): Float {
    val safeBase = baseFontSizeSp.coerceAtLeast(12f)
    val calculusCap = if (hasCalculus && safeBase > 34f) {
        safeBase * 0.84f
    } else {
        safeBase
    }
    val targetWidthDp = (availableWidthDp - 12f).coerceAtLeast(160f)
    val estimatedWidthAtCap = complexity * calculusCap * 0.63f
    val fitRatio = if (estimatedWidthAtCap > targetWidthDp) {
        targetWidthDp / estimatedWidthAtCap
    } else {
        1f
    }
    val minSize = minOf(calculusCap, (safeBase * 0.48f).coerceAtLeast(12f))
    return (calculusCap * fitRatio).coerceIn(minSize, calculusCap)
}
