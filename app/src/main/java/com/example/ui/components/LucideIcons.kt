package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Exact Lucide.dev 24x24 stroke-based vector icons (2dp stroke, rounded caps & joins).
 */
object LucideIcons {

    private fun buildLucideIcon(
        name: String,
        paths: List<String>
    ): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        paths.forEach { d ->
            val nodes = PathParser().parsePathString(d).toNodes()
            builder.addPath(
                pathData = nodes,
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return builder.build()
    }

    /** Lucide: house */
    val House: ImageVector by lazy {
        buildLucideIcon(
            name = "LucideHouse",
            paths = listOf(
                "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8",
                "M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"
            )
        )
    }

    /** Lucide: library-big */
    val LibraryBig: ImageVector by lazy {
        buildLucideIcon(
            name = "LucideLibraryBig",
            paths = listOf(
                "M4 3H10A1 1 0 0 1 11 4V20A1 1 0 0 1 10 21H4A1 1 0 0 1 3 20V4A1 1 0 0 1 4 3Z",
                "M7 3v18",
                "M20.4 18.9c.2.5-.1 1.1-.6 1.3l-1.9.7c-.5.2-1.1-.1-1.3-.6L11.1 5.1c-.2-.5.1-1.1.6-1.3l1.9-.7c.5-.2 1.1.1 1.3.6Z"
            )
        )
    }

    /** Lucide: astroid (4-cusp concave astroid star for Sage AI) */
    val Astroid: ImageVector by lazy {
        buildLucideIcon(
            name = "LucideAstroid",
            paths = listOf(
                "M12 2C12 8.4 15.6 12 22 12C15.6 12 12 15.6 12 22C12 15.6 8.4 12 2 12C8.4 12 12 8.4 12 2Z"
            )
        )
    }

    /** Lucide: shopping-cart */
    val ShoppingCart: ImageVector by lazy {
        buildLucideIcon(
            name = "LucideShoppingCart",
            paths = listOf(
                "M7 21A1 1 0 1 0 9 21A1 1 0 1 0 7 21Z",
                "M18 21A1 1 0 1 0 20 21A1 1 0 1 0 18 21Z",
                "M2.05 2.05h2l2.66 12.42a2 2 0 0 0 2 1.58h9.78a2 2 0 0 0 1.95-1.57l1.65-7.43H5.12"
            )
        )
    }

    /** Lucide: messages-square (Community collaborations & peer/teacher chat) */
    val MessagesSquare: ImageVector by lazy {
        buildLucideIcon(
            name = "LucideMessagesSquare",
            paths = listOf(
                "M14 9a2 2 0 0 1-2 2H6l-4 4V4a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2z",
                "M18 9h2a2 2 0 0 1 2 2v11l-4-4h-6a2 2 0 0 1-2-2v-1"
            )
        )
    }

    /** Lucide: flask-conical */
    val FlaskConical: ImageVector by lazy {
        buildLucideIcon(
            name = "LucideFlaskConical",
            paths = listOf(
                "M10 2v7.527a2 2 0 0 1-.211.896L4.72 20.55a1 1 0 0 0 .9 1.45h12.76a1 1 0 0 0 .9-1.45l-5.069-10.127A2 2 0 0 1 14 9.527V2",
                "M8.5 2h7",
                "M7 16h10"
            )
        )
    }
}
