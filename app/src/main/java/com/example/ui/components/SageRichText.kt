package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoraSerifFontFamily

/**
 * Native Compose Markdown + LaTeX/KaTeX Math Renderer for Sage AI Tutor.
 * Works 100% offline and renders headings, lists, bold/italic/code, tables,
 * blockquotes, inline math ($...$, \(...\)), and 2D display math ($$...$$, \[...\])
 * with stacked fractions, radical bars, matrices, big operators, and subscripts/superscripts.
 */
@Composable
fun SageMarkdownMathContent(
    markdown: String,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    isUserBubble: Boolean = false,
    baseTextStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    SelectionContainer(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            blocks.forEach { block ->
                when (block) {
                    is MdBlock.Heading -> {
                        val size = when (block.level) {
                            1 -> 20.sp
                            2 -> 18.sp
                            3 -> 16.sp
                            else -> 15.sp
                        }
                        RichParagraphWithInlineMath(
                            text = block.text,
                            textColor = if (isUserBubble) textColor else MaterialTheme.colorScheme.primary,
                            isUserBubble = isUserBubble,
                            style = baseTextStyle.copy(
                                fontFamily = LoraSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = size,
                                lineHeight = (size.value + 6f).sp
                            )
                        )
                    }

                    is MdBlock.Paragraph -> {
                        RichParagraphWithInlineMath(
                            text = block.text,
                            textColor = textColor,
                            isUserBubble = isUserBubble,
                            style = baseTextStyle
                        )
                    }

                    is MdBlock.MathBlock -> {
                        MathFormulaCard(
                            latex = block.latex,
                            textColor = textColor,
                            isUserBubble = isUserBubble
                        )
                    }

                    is MdBlock.CodeBlock -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isUserBubble) {
                                Color.Black.copy(alpha = 0.24f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isUserBubble) textColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (block.language.isNotBlank()) {
                                    Text(
                                        text = block.language.uppercase(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }
                                Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    Text(
                                        text = block.code,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        color = textColor
                                    )
                                }
                            }
                        }
                    }

                    is MdBlock.BlockQuote -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(
                                        color = if (isUserBubble) textColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(2.dp)
                                    )
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            RichParagraphWithInlineMath(
                                text = block.text,
                                textColor = textColor.copy(alpha = 0.9f),
                                isUserBubble = isUserBubble,
                                style = baseTextStyle.copy(fontStyle = FontStyle.Italic),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is MdBlock.BulletItem -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (block.indent * 14).dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "•",
                                style = baseTextStyle,
                                fontWeight = FontWeight.Bold,
                                color = if (isUserBubble) textColor else MaterialTheme.colorScheme.primary
                            )
                            RichParagraphWithInlineMath(
                                text = block.text,
                                textColor = textColor,
                                isUserBubble = isUserBubble,
                                style = baseTextStyle,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is MdBlock.NumberedItem -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${block.number}.",
                                style = baseTextStyle,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                color = if (isUserBubble) textColor else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                            RichParagraphWithInlineMath(
                                text = block.text,
                                textColor = textColor,
                                isUserBubble = isUserBubble,
                                style = baseTextStyle,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is MdBlock.TableBlock -> {
                        MarkdownTableView(
                            headers = block.headers,
                            rows = block.rows,
                            textColor = textColor,
                            isUserBubble = isUserBubble
                        )
                    }

                    MdBlock.Divider -> {
                        HorizontalDivider(
                            color = textColor.copy(alpha = 0.18f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RichParagraphWithInlineMath(
    text: String,
    textColor: Color,
    isUserBubble: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    // Check if there are structural inline math tokens (\frac, \sqrt, \begin{, \sum_, \int_)
    // that benefit from 2D stacked rendering rather than inline Unicode/spans.
    val segments = remember(text) { splitParagraphForStructuralMath(text) }
    val codeBg = if (isUserBubble) Color.Black.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant
    val accentColor = if (isUserBubble) textColor else MaterialTheme.colorScheme.primary

    if (segments.size == 1 && segments[0] is ParagraphPiece.TextRun) {
        val annotated = remember(text, textColor, codeBg, accentColor) {
            buildInlineMarkdownAndMathAnnotatedString(
                input = text,
                baseColor = textColor,
                codeBg = codeBg,
                mathAccent = accentColor
            )
        }
        Text(
            text = annotated,
            style = style,
            color = textColor,
            modifier = modifier
        )
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            segments.forEach { piece ->
                when (piece) {
                    is ParagraphPiece.TextRun -> {
                        if (piece.content.isNotBlank()) {
                            val annotated = remember(piece.content, textColor, codeBg, accentColor) {
                                buildInlineMarkdownAndMathAnnotatedString(
                                    input = piece.content,
                                    baseColor = textColor,
                                    codeBg = codeBg,
                                    mathAccent = accentColor
                                )
                            }
                            Text(
                                text = annotated,
                                style = style,
                                color = textColor
                            )
                        }
                    }

                    is ParagraphPiece.StructuralMath -> {
                        MathFormulaCard(
                            latex = piece.latex,
                            textColor = textColor,
                            isUserBubble = isUserBubble
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MathFormulaCard(
    latex: String,
    textColor: Color,
    isUserBubble: Boolean
) {
    val ast = remember(latex) { LatexParser.parse(latex) }
    val cardBg = if (isUserBubble) {
        Color.Black.copy(alpha = 0.20f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val cardBorder = if (isUserBubble) {
        textColor.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            RenderMathNodes(
                nodes = ast,
                color = textColor,
                fontSize = 17.sp
            )
        }
    }
}

@Composable
private fun MarkdownTableView(
    headers: List<String>,
    rows: List<List<String>>,
    textColor: Color,
    isUserBubble: Boolean
) {
    val borderColor = if (isUserBubble) textColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outline
    val headerBg = if (isUserBubble) Color.Black.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val codeBg = if (isUserBubble) Color.Black.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant
    val accent = if (isUserBubble) textColor else MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Column {
            // Header row
            Row(modifier = Modifier.background(headerBg)) {
                headers.forEachIndexed { idx, cell ->
                    Box(
                        modifier = Modifier
                            .width(136.dp)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = buildInlineMarkdownAndMathAnnotatedString(cell, textColor, codeBg, accent),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }
                    if (idx < headers.lastIndex) {
                        Box(modifier = Modifier.width(1.dp).height(34.dp).background(borderColor))
                    }
                }
            }
            HorizontalDivider(color = borderColor)
            rows.forEachIndexed { rIdx, row ->
                Row {
                    headers.indices.forEach { cIdx ->
                        val cell = row.getOrNull(cIdx).orEmpty()
                        Box(
                            modifier = Modifier
                                .width(136.dp)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = buildInlineMarkdownAndMathAnnotatedString(cell, textColor, codeBg, accent),
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor
                            )
                        }
                        if (cIdx < headers.lastIndex) {
                            Box(modifier = Modifier.width(1.dp).height(34.dp).background(borderColor))
                        }
                    }
                }
                if (rIdx < rows.lastIndex) {
                    HorizontalDivider(color = borderColor.copy(alpha = 0.5f))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 2D Recursive LaTeX Math Renderer (Compose)
// ---------------------------------------------------------------------------

private sealed interface MathNode {
    data class Symbol(val text: String, val italic: Boolean = false, val bold: Boolean = false) : MathNode
    data class Group(val children: List<MathNode>) : MathNode
    data class Frac(val num: List<MathNode>, val den: List<MathNode>) : MathNode
    data class Sqrt(val index: List<MathNode>?, val body: List<MathNode>) : MathNode
    data class Script(val base: List<MathNode>, val sup: List<MathNode>?, val sub: List<MathNode>?) : MathNode
    data class BigOp(val symbol: String, val lower: List<MathNode>?, val upper: List<MathNode>?) : MathNode
    data class Matrix(val leftDelim: String, val rightDelim: String, val rows: List<List<List<MathNode>>>) : MathNode
    data class Accent(val accentChar: String, val body: List<MathNode>) : MathNode
}

@Composable
private fun RenderMathNodes(
    nodes: List<MathNode>,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        nodes.forEach { node ->
            RenderMathNode(node = node, color = color, fontSize = fontSize)
        }
    }
}

@Composable
private fun RenderMathNode(
    node: MathNode,
    color: Color,
    fontSize: TextUnit
) {
    when (node) {
        is MathNode.Symbol -> {
            Text(
                text = node.text,
                fontFamily = LoraSerifFontFamily,
                fontSize = fontSize,
                fontStyle = if (node.italic) FontStyle.Italic else FontStyle.Normal,
                fontWeight = if (node.bold) FontWeight.Bold else FontWeight.Medium,
                color = color
            )
        }

        is MathNode.Group -> {
            RenderMathNodes(nodes = node.children, color = color, fontSize = fontSize)
        }

        is MathNode.Frac -> {
            val childSize = (fontSize.value * 0.80f).coerceAtLeast(11f).sp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .padding(horizontal = 3.dp)
            ) {
                RenderMathNodes(
                    nodes = node.num,
                    color = color,
                    fontSize = childSize,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.4.dp)
                        .background(color.copy(alpha = 0.85f))
                )
                RenderMathNodes(
                    nodes = node.den,
                    color = color,
                    fontSize = childSize,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }

        is MathNode.Sqrt -> {
            val childSize = (fontSize.value * 0.92f).coerceAtLeast(12f).sp
            val indexSize = (fontSize.value * 0.62f).coerceAtLeast(9f).sp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                if (node.index != null) {
                    Box(modifier = Modifier.padding(bottom = 10.dp, end = 1.dp)) {
                        RenderMathNodes(nodes = node.index, color = color, fontSize = indexSize)
                    }
                }
                Box(
                    modifier = Modifier
                        .drawBehind {
                            val strokeWidth = 1.5.dp.toPx()
                            val h = size.height
                            val w = size.width
                            val leftGap = 11.dp.toPx()
                            val path = Path().apply {
                                moveTo(1.dp.toPx(), h * 0.56f)
                                lineTo(leftGap * 0.38f, h * 0.50f)
                                lineTo(leftGap * 0.62f, h * 0.90f)
                                lineTo(leftGap, 2.dp.toPx())
                                lineTo(w, 2.dp.toPx())
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(
                                    width = strokeWidth,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                        .padding(start = 13.dp, top = 5.dp, end = 4.dp, bottom = 2.dp)
                ) {
                    RenderMathNodes(nodes = node.body, color = color, fontSize = childSize)
                }
            }
        }

        is MathNode.Script -> {
            val scriptSize = (fontSize.value * 0.70f).coerceAtLeast(10f).sp
            Row(verticalAlignment = Alignment.CenterVertically) {
                RenderMathNodes(nodes = node.base, color = color, fontSize = fontSize)
                Column(
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.padding(start = 1.dp)
                ) {
                    if (node.sup != null) {
                        Box(modifier = Modifier.padding(bottom = if (node.sub != null) 0.dp else 8.dp)) {
                            RenderMathNodes(nodes = node.sup, color = color, fontSize = scriptSize)
                        }
                    }
                    if (node.sub != null) {
                        Box(modifier = Modifier.padding(top = if (node.sup != null) 0.dp else 8.dp)) {
                            RenderMathNodes(nodes = node.sub, color = color, fontSize = scriptSize)
                        }
                    }
                }
            }
        }

        is MathNode.BigOp -> {
            val limitSize = (fontSize.value * 0.66f).coerceAtLeast(10f).sp
            val opSize = (fontSize.value * 1.28f).sp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 3.dp)
            ) {
                if (node.upper != null) {
                    RenderMathNodes(nodes = node.upper, color = color, fontSize = limitSize)
                }
                Text(
                    text = node.symbol,
                    fontFamily = LoraSerifFontFamily,
                    fontSize = opSize,
                    fontWeight = FontWeight.Medium,
                    color = color
                )
                if (node.lower != null) {
                    RenderMathNodes(nodes = node.lower, color = color, fontSize = limitSize)
                }
            }
        }

        is MathNode.Matrix -> {
            val cellSize = (fontSize.value * 0.90f).coerceAtLeast(12f).sp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 3.dp)
            ) {
                MatrixBracket(symbol = node.leftDelim, color = color)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    node.rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { cell ->
                                RenderMathNodes(nodes = cell, color = color, fontSize = cellSize)
                            }
                        }
                    }
                }
                if (node.rightDelim.isNotBlank()) {
                    MatrixBracket(symbol = node.rightDelim, color = color)
                }
            }
        }

        is MathNode.Accent -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = node.accentChar,
                    fontSize = (fontSize.value * 0.68f).sp,
                    color = color,
                    lineHeight = (fontSize.value * 0.5f).sp
                )
                RenderMathNodes(nodes = node.body, color = color, fontSize = fontSize)
            }
        }
    }
}

@Composable
private fun MatrixBracket(symbol: String, color: Color) {
    Box(
        modifier = Modifier
            .width(10.dp)
            .fillMaxHeight()
            .drawBehind {
                val stroke = 1.6.dp.toPx()
                val w = size.width
                val h = size.height
                when (symbol) {
                    "(" -> {
                        val path = Path().apply {
                            moveTo(w * 0.85f, 1.dp.toPx())
                            quadraticTo(w * 0.1f, h * 0.5f, w * 0.85f, h - 1.dp.toPx())
                        }
                        drawPath(path, color = color, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    ")" -> {
                        val path = Path().apply {
                            moveTo(w * 0.15f, 1.dp.toPx())
                            quadraticTo(w * 0.9f, h * 0.5f, w * 0.15f, h - 1.dp.toPx())
                        }
                        drawPath(path, color = color, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                    "[" -> {
                        val path = Path().apply {
                            moveTo(w * 0.85f, 1.dp.toPx())
                            lineTo(w * 0.25f, 1.dp.toPx())
                            lineTo(w * 0.25f, h - 1.dp.toPx())
                            lineTo(w * 0.85f, h - 1.dp.toPx())
                        }
                        drawPath(path, color = color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    "]" -> {
                        val path = Path().apply {
                            moveTo(w * 0.15f, 1.dp.toPx())
                            lineTo(w * 0.75f, 1.dp.toPx())
                            lineTo(w * 0.75f, h - 1.dp.toPx())
                            lineTo(w * 0.15f, h - 1.dp.toPx())
                        }
                        drawPath(path, color = color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    "|" -> {
                        drawLine(color, Offset(w * 0.5f, 1.dp.toPx()), Offset(w * 0.5f, h - 1.dp.toPx()), stroke)
                    }
                    "{" -> {
                        val path = Path().apply {
                            moveTo(w * 0.85f, 1.dp.toPx())
                            quadraticTo(w * 0.35f, h * 0.08f, w * 0.45f, h * 0.38f)
                            lineTo(w * 0.12f, h * 0.5f)
                            lineTo(w * 0.45f, h * 0.62f)
                            quadraticTo(w * 0.35f, h * 0.92f, w * 0.85f, h - 1.dp.toPx())
                        }
                        drawPath(path, color = color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
    )
}

// ---------------------------------------------------------------------------
// LaTeX Parser (for 2D AST + Inline Unicode fallback)
// ---------------------------------------------------------------------------

private object LatexParser {
    private val symbolMap = mapOf(
        "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ", "epsilon" to "ε",
        "varepsilon" to "ε", "zeta" to "ζ", "eta" to "η", "theta" to "θ", "vartheta" to "ϑ",
        "iota" to "ι", "kappa" to "κ", "lambda" to "λ", "mu" to "μ", "nu" to "ν",
        "xi" to "ξ", "pi" to "π", "varpi" to "ϖ", "rho" to "ρ", "sigma" to "σ",
        "tau" to "τ", "upsilon" to "υ", "phi" to "φ", "varphi" to "ϕ", "chi" to "χ",
        "psi" to "ψ", "omega" to "ω",
        "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ", "Lambda" to "Λ", "Xi" to "Ξ",
        "Pi" to "Π", "Sigma" to "Σ", "Upsilon" to "Υ", "Phi" to "Φ", "Psi" to "Ψ",
        "Omega" to "Ω",
        "times" to "×", "cdot" to "·", "div" to "÷", "pm" to "±", "mp" to "∓",
        "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥", "neq" to "≠", "ne" to "≠",
        "approx" to "≈", "equiv" to "≡", "propto" to "∝", "sim" to "∼", "simeq" to "≃",
        "cong" to "≅", "ll" to "≪", "gg" to "≫", "ast" to "*", "star" to "⋆",
        "rightarrow" to "→", "to" to "→", "leftarrow" to "←", "gets" to "←",
        "leftrightarrow" to "↔", "Rightarrow" to "⇒", "implies" to "⇒", "Leftarrow" to "⇐",
        "Leftrightarrow" to "⇔", "iff" to "⇔", "rightleftharpoons" to "⇌",
        "uparrow" to "↑", "downarrow" to "↓", "mapsto" to "↦",
        "partial" to "∂", "nabla" to "∇", "infty" to "∞", "forall" to "∀", "exists" to "∃",
        "nexists" to "∄", "in" to "∈", "notin" to "∉", "ni" to "∋", "subset" to "⊂",
        "subseteq" to "⊆", "supset" to "⊃", "supseteq" to "⊇", "cup" to "∪", "cap" to "∩",
        "emptyset" to "∅", "varnothing" to "∅", "degree" to "°", "circ" to "°",
        "hbar" to "ℏ", "ell" to "ℓ", "Re" to "ℜ", "Im" to "ℑ", "aleph" to "ℵ",
        "therefore" to "∴", "because" to "∵", "angle" to "∠", "perp" to "⊥",
        "parallel" to "∥", "triangle" to "△", "cdots" to "⋯", "ldots" to "…", "dots" to "…",
        "vdots" to "⋮", "ddots" to "⋱", "prime" to "′", "neg" to "¬", "land" to "∧",
        "lor" to "∨", "oplus" to "⊕", "otimes" to "⊗", "AA" to "Å", "angstrom" to "Å",
        "ohm" to "Ω", "micro" to "μ", "percent" to "%"
    )

    private val functionNames = setOf(
        "sin", "cos", "tan", "csc", "sec", "cot", "arcsin", "arccos", "arctan",
        "sinh", "cosh", "tanh", "log", "ln", "lg", "exp", "det", "dim", "ker",
        "max", "min", "sup", "inf", "arg", "deg", "gcd", "mod", "Pr"
    )

    fun parse(input: String): List<MathNode> {
        val cleaned = input.trim()
        val scanner = Scanner(cleaned)
        return parseSequence(scanner)
    }

    private fun parseSequence(s: Scanner, stopAtBrace: Boolean = false): List<MathNode> {
        val list = mutableListOf<MathNode>()
        while (!s.eof()) {
            s.skipWhitespace()
            if (s.eof()) break
            val ch = s.peek()
            if (stopAtBrace && ch == '}') {
                s.advance()
                break
            }
            if (ch == '^' || ch == '_') {
                // Attach script to previous node if possible
                val base = if (list.isNotEmpty()) listOf(list.removeAt(list.lastIndex)) else listOf(MathNode.Symbol(""))
                var sup: List<MathNode>? = null
                var sub: List<MathNode>? = null
                while (!s.eof() && (s.peek() == '^' || s.peek() == '_')) {
                    val op = s.advance()
                    val arg = parseArg(s)
                    if (op == '^') sup = arg else sub = arg
                }
                list.add(MathNode.Script(base = base, sup = sup, sub = sub))
                continue
            }
            list.add(parseSingle(s))
        }
        return list
    }

    private fun parseSingle(s: Scanner): MathNode {
        s.skipWhitespace()
        if (s.eof()) return MathNode.Symbol("")
        val ch = s.peek()
        return when (ch) {
            '{' -> {
                s.advance()
                MathNode.Group(parseSequence(s, stopAtBrace = true))
            }
            '\\' -> parseCommand(s)
            else -> {
                s.advance()
                val isLetter = ch in 'a'..'z' || ch in 'A'..'Z'
                val display = when (ch) {
                    '-' -> " − "
                    '+' -> " + "
                    '=' -> " = "
                    '<' -> " < "
                    '>' -> " > "
                    else -> ch.toString()
                }
                MathNode.Symbol(display, italic = isLetter)
            }
        }
    }

    private fun parseArg(s: Scanner): List<MathNode> {
        s.skipWhitespace()
        if (s.eof()) return emptyList()
        return if (s.peek() == '{') {
            s.advance()
            parseSequence(s, stopAtBrace = true)
        } else {
            listOf(parseSingle(s))
        }
    }

    private fun parseCommand(s: Scanner): MathNode {
        s.advance() // consume '\'
        if (s.eof()) return MathNode.Symbol("")
        val next = s.peek()
        if (!next.isLetter()) {
            s.advance()
            return when (next) {
                ' ', ',', ';', ':', '!' -> MathNode.Symbol(" ")
                '{', '}', '$', '%', '&', '#' -> MathNode.Symbol(next.toString())
                '\\' -> MathNode.Symbol("  ")
                '|' -> MathNode.Symbol("‖")
                else -> MathNode.Symbol(next.toString())
            }
        }

        val cmd = s.readLetters()
        return when (cmd) {
            "frac", "dfrac", "tfrac", "cfrac" -> {
                val num = parseArg(s)
                val den = parseArg(s)
                MathNode.Frac(num, den)
            }

            "sqrt" -> {
                s.skipWhitespace()
                val index = if (!s.eof() && s.peek() == '[') {
                    s.advance()
                    val inner = s.readUntil(']')
                    parse(inner)
                } else null
                val body = parseArg(s)
                MathNode.Sqrt(index, body)
            }

            "sum", "prod", "int", "iint", "oint", "lim" -> {
                val symbol = when (cmd) {
                    "sum" -> "∑"
                    "prod" -> "∏"
                    "int" -> "∫"
                    "iint" -> "∬"
                    "oint" -> "∮"
                    else -> "lim"
                }
                var lower: List<MathNode>? = null
                var upper: List<MathNode>? = null
                while (!s.eof() && (s.peek() == '_' || s.peek() == '^')) {
                    val op = s.advance()
                    val arg = parseArg(s)
                    if (op == '_') lower = arg else upper = arg
                }
                MathNode.BigOp(symbol, lower, upper)
            }

            "begin" -> {
                val env = extractBracedRaw(s)
                val endTag = "\\end{$env}"
                val body = s.readUntilString(endTag)
                val (leftD, rightD) = when (env) {
                    "pmatrix" -> "(" to ")"
                    "bmatrix" -> "[" to "]"
                    "vmatrix" -> "|" to "|"
                    "Bmatrix" -> "{" to "}"
                    "cases" -> "{" to ""
                    else -> "(" to ")"
                }
                val parsedRows = body.split("\\\\")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .map { rowStr ->
                        rowStr.split("&").map { cell -> parse(cell) }
                    }
                MathNode.Matrix(leftD, rightD, parsedRows)
            }

            "text", "textrm", "mathrm", "operatorname", "ce", "pu" -> {
                val raw = extractBracedRaw(s)
                if (cmd == "ce") {
                    MathNode.Group(parse(formatChemistryInsideCe(raw)))
                } else {
                    MathNode.Symbol(raw, italic = false)
                }
            }

            "mathbf", "textbf", "boldsymbol" -> {
                val raw = extractBracedRaw(s)
                MathNode.Symbol(raw, italic = false, bold = true)
            }

            "vec", "overrightarrow" -> MathNode.Accent("→", parseArg(s))
            "hat" -> MathNode.Accent("^", parseArg(s))
            "bar", "overline" -> MathNode.Accent("¯", parseArg(s))
            "dot" -> MathNode.Accent("·", parseArg(s))
            "tilde" -> MathNode.Accent("~", parseArg(s))

            "xrightarrow", "xleftarrow" -> {
                val labelNodes = parseArg(s)
                val arrow = if (cmd == "xrightarrow") "→" else "←"
                MathNode.Group(listOf(MathNode.BigOp(arrow, lower = null, upper = labelNodes)))
            }

            "left", "right" -> {
                s.skipWhitespace()
                if (!s.eof()) {
                    val d = s.advance()
                    if (d == '.') MathNode.Symbol("")
                    else if (d == '\\') {
                        val esc = s.readLetters()
                        MathNode.Symbol(symbolMap[esc] ?: esc)
                    } else MathNode.Symbol(d.toString())
                } else MathNode.Symbol("")
            }

            "quad" -> MathNode.Symbol("   ")
            "qquad" -> MathNode.Symbol("     ")

            else -> {
                when {
                    cmd in functionNames -> MathNode.Symbol("$cmd ", italic = false)
                    symbolMap.containsKey(cmd) -> MathNode.Symbol(symbolMap.getValue(cmd), italic = false)
                    else -> MathNode.Symbol(cmd, italic = false)
                }
            }
        }
    }

    private fun extractBracedRaw(s: Scanner): String {
        s.skipWhitespace()
        if (s.eof() || s.peek() != '{') return ""
        s.advance()
        val sb = StringBuilder()
        var depth = 1
        while (!s.eof() && depth > 0) {
            val c = s.advance()
            when (c) {
                '{' -> {
                    depth++
                    sb.append(c)
                }
                '}' -> {
                    depth--
                    if (depth > 0) sb.append(c)
                }
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun formatChemistryInsideCe(raw: String): String {
        return raw
            .replace("<->", "\\rightleftharpoons")
            .replace("->", "\\rightarrow")
            .replace(Regex("([A-Za-z)])(\\d+)")) { "${it.groupValues[1]}_{${it.groupValues[2]}}" }
    }

    fun toInlineUnicode(latex: String): String {
        var out = latex.trim()
        out = out.replace(Regex("""\\ce\{([^}]*)\}""")) { formatChemistryInsideCe(it.groupValues[1]) }
        out = out.replace(Regex("""\\(?:text|mathrm|mathbf|textbf|operatorname)\{([^}]*)\}""")) { it.groupValues[1] }
        out = out.replace(Regex("""\\(?:d|t)?frac\{([^{}]+)\}\{([^{}]+)\}""")) {
            "(${it.groupValues[1]})/(${it.groupValues[2]})"
        }
        out = out.replace(Regex("""\\sqrt\{([^{}]+)\}""")) { "√(${it.groupValues[1]})" }
        out = out.replace(Regex("""\\(?:vec|overrightarrow)\{([^{}]+)\}""")) { "${it.groupValues[1]}⃗" }
        out = out.replace(Regex("""\\(?:bar|overline)\{([^{}]+)\}""")) { "${it.groupValues[1]}̄" }
        out = out.replace("\\left", "").replace("\\right", "")
        out = out.replace("\\sum", "∑").replace("\\prod", "∏").replace("\\int", "∫").replace("\\lim", "lim")
        symbolMap.entries.sortedByDescending { it.key.length }.forEach { (k, v) ->
            out = out.replace("\\$k", v)
        }
        out = out.replace("\\,", " ").replace("\\;", " ").replace("\\quad", "  ")
        out = out.replace("\\{", "{").replace("\\}", "}").replace("\\%", "%")
        return out.replace(Regex("""\s+"""), " ").trim()
    }

    private class Scanner(private val src: String) {
        private var pos = 0
        fun eof(): Boolean = pos >= src.length
        fun peek(): Char = src[pos]
        fun advance(): Char = src[pos++]
        fun skipWhitespace() {
            while (!eof() && src[pos].isWhitespace()) pos++
        }
        fun readLetters(): String {
            val start = pos
            while (!eof() && src[pos].isLetter()) pos++
            return src.substring(start, pos)
        }
        fun readUntil(ch: Char): String {
            val start = pos
            while (!eof() && src[pos] != ch) pos++
            val res = src.substring(start, pos)
            if (!eof() && src[pos] == ch) pos++
            return res
        }
        fun readUntilString(target: String): String {
            val idx = src.indexOf(target, pos)
            return if (idx == -1) {
                val rest = src.substring(pos)
                pos = src.length
                rest
            } else {
                val res = src.substring(pos, idx)
                pos = idx + target.length
                res
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Markdown + Inline Math Parsers
// ---------------------------------------------------------------------------

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class MathBlock(val latex: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
    data class BlockQuote(val text: String) : MdBlock
    data class BulletItem(val text: String, val indent: Int = 0) : MdBlock
    data class NumberedItem(val number: String, val text: String) : MdBlock
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data object Divider : MdBlock
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.replace("\r\n", "\n").lines()
    val blocks = mutableListOf<MdBlock>()
    val paraBuf = mutableListOf<String>()

    fun flushPara() {
        if (paraBuf.isNotEmpty()) {
            blocks.add(MdBlock.Paragraph(paraBuf.joinToString("\n").trim()))
            paraBuf.clear()
        }
    }

    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        // 1. Fenced code block ```
        if (trimmed.startsWith("```")) {
            flushPara()
            val lang = trimmed.removePrefix("```").trim()
            val codeBuf = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeBuf.add(lines[i])
                i++
            }
            blocks.add(MdBlock.CodeBlock(lang, codeBuf.joinToString("\n")))
            i++
            continue
        }

        // 2. Display math block $$...$$ or \[...\]
        if (trimmed.startsWith("$$") || trimmed.startsWith("\\[")) {
            flushPara()
            val closeDelim = if (trimmed.startsWith("$$")) "$$" else "\\]"
            val openDelim = if (trimmed.startsWith("$$")) "$$" else "\\["
            val afterOpen = trimmed.removePrefix(openDelim)
            if (afterOpen.contains(closeDelim)) {
                val latex = afterOpen.substringBefore(closeDelim).trim()
                val trailing = afterOpen.substringAfter(closeDelim).trim()
                if (latex.isNotEmpty()) blocks.add(MdBlock.MathBlock(latex))
                if (trailing.isNotEmpty()) paraBuf.add(trailing)
                i++
                continue
            } else {
                val mathBuf = mutableListOf<String>()
                if (afterOpen.isNotBlank()) mathBuf.add(afterOpen)
                i++
                while (i < lines.size) {
                    val cur = lines[i]
                    if (cur.contains(closeDelim)) {
                        mathBuf.add(cur.substringBefore(closeDelim))
                        break
                    }
                    mathBuf.add(cur)
                    i++
                }
                blocks.add(MdBlock.MathBlock(mathBuf.joinToString("\n").trim()))
                i++
                continue
            }
        }

        // 3. Blank line
        if (trimmed.isEmpty()) {
            flushPara()
            i++
            continue
        }

        // 4. Horizontal rule
        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushPara()
            blocks.add(MdBlock.Divider)
            i++
            continue
        }

        // 5. Headings
        val headingMatch = Regex("""^(#{1,4})\s+(.+)$""").matchEntire(trimmed)
        if (headingMatch != null) {
            flushPara()
            blocks.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2].trim()))
            i++
            continue
        }

        // 6. Markdown table
        if (trimmed.startsWith("|") && i + 1 < lines.size && isTableSeparatorLine(lines[i + 1].trim())) {
            flushPara()
            val headers = splitTableRow(trimmed)
            i += 2 // skip header + separator
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().startsWith("|")) {
                rows.add(splitTableRow(lines[i].trim()))
                i++
            }
            blocks.add(MdBlock.TableBlock(headers, rows))
            continue
        }

        // 7. Blockquote
        if (trimmed.startsWith(">")) {
            flushPara()
            val quoteBuf = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteBuf.add(lines[i].trim().removePrefix(">").trim())
                i++
            }
            blocks.add(MdBlock.BlockQuote(quoteBuf.joinToString("\n")))
            continue
        }

        // 8. Bullet list
        val bulletMatch = Regex("""^(\s*)[-*•]\s+(.+)$""").matchEntire(line)
        if (bulletMatch != null) {
            flushPara()
            val indent = (bulletMatch.groupValues[1].length / 2).coerceIn(0, 3)
            blocks.add(MdBlock.BulletItem(bulletMatch.groupValues[2].trim(), indent))
            i++
            continue
        }

        // 9. Numbered list
        val numMatch = Regex("""^\s*(\d+)[.)]\s+(.+)$""").matchEntire(line)
        if (numMatch != null) {
            flushPara()
            blocks.add(MdBlock.NumberedItem(numMatch.groupValues[1], numMatch.groupValues[2].trim()))
            i++
            continue
        }

        paraBuf.add(trimmed)
        i++
    }
    flushPara()
    return blocks
}

private fun isTableSeparatorLine(line: String): Boolean {
    if (!line.contains("|")) return false
    val cleaned = line.replace("|", "").replace("-", "").replace(":", "").trim()
    return cleaned.isEmpty() && line.contains("-")
}

private fun splitTableRow(line: String): List<String> {
    return line.trim()
        .removePrefix("|")
        .removeSuffix("|")
        .split("|")
        .map { it.trim() }
}

private sealed interface ParagraphPiece {
    data class TextRun(val content: String) : ParagraphPiece
    data class StructuralMath(val latex: String) : ParagraphPiece
}

private fun splitParagraphForStructuralMath(text: String): List<ParagraphPiece> {
    val result = mutableListOf<ParagraphPiece>()
    val buf = StringBuilder()
    var i = 0

    while (i < text.length) {
        // Check $$...$$ inside paragraph
        if (text.startsWith("$$", i)) {
            val end = text.indexOf("$$", i + 2)
            if (end != -1) {
                val latex = text.substring(i + 2, end).trim()
                if (buf.isNotEmpty()) {
                    result.add(ParagraphPiece.TextRun(buf.toString()))
                    buf.clear()
                }
                if (latex.isNotEmpty()) result.add(ParagraphPiece.StructuralMath(latex))
                i = end + 2
                continue
            }
        }
        // Check \[...\] inside paragraph
        if (text.startsWith("\\[", i)) {
            val end = text.indexOf("\\]", i + 2)
            if (end != -1) {
                val latex = text.substring(i + 2, end).trim()
                if (buf.isNotEmpty()) {
                    result.add(ParagraphPiece.TextRun(buf.toString()))
                    buf.clear()
                }
                if (latex.isNotEmpty()) result.add(ParagraphPiece.StructuralMath(latex))
                i = end + 2
                continue
            }
        }
        // Check \(...\) structural
        if (text.startsWith("\\(", i)) {
            val end = text.indexOf("\\)", i + 2)
            if (end != -1) {
                val latex = text.substring(i + 2, end)
                if (hasStructuralLatex(latex)) {
                    if (buf.isNotEmpty()) {
                        result.add(ParagraphPiece.TextRun(buf.toString()))
                        buf.clear()
                    }
                    result.add(ParagraphPiece.StructuralMath(latex.trim()))
                    i = end + 2
                    continue
                }
            }
        }
        // Check $...$ structural
        if (text[i] == '$' && (i == 0 || text[i - 1] != '\\') && !text.startsWith("$$", i)) {
            val end = findClosingSingleDollar(text, i + 1)
            if (end != -1) {
                val latex = text.substring(i + 1, end)
                if (hasStructuralLatex(latex)) {
                    if (buf.isNotEmpty()) {
                        result.add(ParagraphPiece.TextRun(buf.toString()))
                        buf.clear()
                    }
                    result.add(ParagraphPiece.StructuralMath(latex.trim()))
                    i = end + 1
                    continue
                }
            }
        }
        buf.append(text[i])
        i++
    }
    if (buf.isNotEmpty()) {
        result.add(ParagraphPiece.TextRun(buf.toString()))
    }
    if (result.isEmpty()) result.add(ParagraphPiece.TextRun(text))
    return result
}

private fun hasStructuralLatex(latex: String): Boolean {
    return latex.contains("\\frac") ||
        latex.contains("\\dfrac") ||
        latex.contains("\\tfrac") ||
        latex.contains("\\sqrt") ||
        latex.contains("\\begin{") ||
        latex.contains("\\sum_") ||
        latex.contains("\\int_") ||
        latex.contains("\\prod_")
}

private fun findClosingSingleDollar(text: String, start: Int): Int {
    if (start >= text.length || text[start].isWhitespace()) return -1
    var i = start
    while (i < text.length) {
        if (text[i] == '\n') return -1
        if (text[i] == '$' && text[i - 1] != '\\' && !text.startsWith("$$", i)) {
            if (!text[i - 1].isWhitespace()) return i
        }
        i++
    }
    return -1
}

private fun buildInlineMarkdownAndMathAnnotatedString(
    input: String,
    baseColor: Color,
    codeBg: Color,
    mathAccent: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < input.length) {
        // Escaped character
        if (input[i] == '\\' && i + 1 < input.length && input[i + 1] in charArrayOf('$', '*', '_', '`')) {
            append(input[i + 1])
            i += 2
            continue
        }

        // Inline LaTeX \(...\)
        if (input.startsWith("\\(", i)) {
            val end = input.indexOf("\\)", i + 2)
            if (end != -1) {
                appendInlineMathSpan(input.substring(i + 2, end), mathAccent)
                i = end + 2
                continue
            }
        }

        // Inline LaTeX $...$
        if (input[i] == '$' && !input.startsWith("$$", i)) {
            val end = findClosingSingleDollar(input, i + 1)
            if (end != -1) {
                appendInlineMathSpan(input.substring(i + 1, end), mathAccent)
                i = end + 1
                continue
            }
        }

        // Inline code `...`
        if (input[i] == '`') {
            val end = input.indexOf('`', i + 1)
            if (end != -1) {
                withStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        background = codeBg,
                        color = baseColor,
                        fontSize = 14.sp
                    )
                ) {
                    append(" ${input.substring(i + 1, end)} ")
                }
                i = end + 1
                continue
            }
        }

        // Bold + Italic ***...***
        if (input.startsWith("***", i)) {
            val end = input.indexOf("***", i + 3)
            if (end != -1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                    append(buildInlineMarkdownAndMathAnnotatedString(input.substring(i + 3, end), baseColor, codeBg, mathAccent))
                }
                i = end + 3
                continue
            }
        }

        // Bold **...**
        if (input.startsWith("**", i)) {
            val end = input.indexOf("**", i + 2)
            if (end != -1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(buildInlineMarkdownAndMathAnnotatedString(input.substring(i + 2, end), baseColor, codeBg, mathAccent))
                }
                i = end + 2
                continue
            }
        }

        // Strikethrough ~~...~~
        if (input.startsWith("~~", i)) {
            val end = input.indexOf("~~", i + 2)
            if (end != -1) {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                    append(buildInlineMarkdownAndMathAnnotatedString(input.substring(i + 2, end), baseColor, codeBg, mathAccent))
                }
                i = end + 2
                continue
            }
        }

        // Italic *...* (single asterisk, not space after)
        if (input[i] == '*' && i + 1 < input.length && !input[i + 1].isWhitespace()) {
            val end = input.indexOf('*', i + 1)
            if (end != -1 && !input[end - 1].isWhitespace()) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(buildInlineMarkdownAndMathAnnotatedString(input.substring(i + 1, end), baseColor, codeBg, mathAccent))
                }
                i = end + 1
                continue
            }
        }

        append(input[i])
        i++
    }
}

private fun AnnotatedString.Builder.appendInlineMathSpan(rawLatex: String, mathColor: Color) {
    val unicode = LatexParser.toInlineUnicode(rawLatex)
    withStyle(
        SpanStyle(
            fontFamily = LoraSerifFontFamily,
            fontWeight = FontWeight.Medium,
            color = mathColor
        )
    ) {
        var idx = 0
        while (idx < unicode.length) {
            val ch = unicode[idx]
            if ((ch == '^' || ch == '_') && idx + 1 < unicode.length) {
                val shift = if (ch == '^') BaselineShift.Superscript else BaselineShift.Subscript
                idx++
                val content = if (unicode[idx] == '{') {
                    val close = unicode.indexOf('}', idx + 1)
                    if (close != -1) {
                        val inner = unicode.substring(idx + 1, close)
                        idx = close + 1
                        inner
                    } else {
                        val rest = unicode.substring(idx + 1)
                        idx = unicode.length
                        rest
                    }
                } else {
                    val single = unicode[idx].toString()
                    idx++
                    single
                }
                withStyle(SpanStyle(baselineShift = shift, fontSize = 12.sp)) {
                    append(content)
                }
                continue
            }
            if (ch == '{' || ch == '}') {
                idx++
                continue
            }
            if (ch in 'a'..'z' || ch in 'A'..'Z') {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(ch)
                }
            } else {
                append(ch)
            }
            idx++
        }
    }
}
