package com.example.ui.image

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

@Composable
fun CurvesEditor(
    points: List<Offset>,
    onPointsChange: (List<Offset>) -> Unit,
    modifier: Modifier = Modifier,
    curveColor: Color = Color(0xFF00E5FF), // Cyan vibrant curve color
    gridColor: Color = Color.White.copy(alpha = 0.12f),
    pointColor: Color = Color.White
) {
    // Keep track of which point index is currently selected/dragged
    var draggedIndex by remember { mutableStateOf(-1) }
    val density = LocalDensity.current
    val touchRadiusPx = with(density) { 24.dp.toPx() } // Friendly target size

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(points) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        val w = size.width
                        val h = size.height
                        if (w <= 0 || h <= 0) return@detectTapGestures

                        // Normalize tap coordinate to math coordinates [0..1]
                        // Recall: Compose (0,0) is top-left, but curves (0,0) is bottom-left
                        val nx = tapOffset.x / w
                        val ny = 1f - (tapOffset.y / h)

                        // Check if we tapped close to an existing point to select/deselect
                        var clickedIndex = -1
                        for (i in points.indices) {
                            val px = points[i].x * w
                            val py = (1f - points[i].y) * h
                            val dist = sqrt((tapOffset.x - px) * (tapOffset.x - px) + (tapOffset.y - py) * (tapOffset.y - py))
                            if (dist < touchRadiusPx) {
                                clickedIndex = i
                                break
                            }
                        }

                        if (clickedIndex != -1) {
                            // If clicked a middle point, double-click or select delete could happen,
                            // or just do nothing for a simple tap.
                            // Let's make a tap on a middle point (not start/end) delete it!
                            if (clickedIndex != 0 && clickedIndex != points.lastIndex) {
                                val updated = points.toMutableList()
                                updated.removeAt(clickedIndex)
                                onPointsChange(updated.sortedBy { it.x })
                            }
                        } else {
                            // Add a new point
                            val updated = points.toMutableList()
                            updated.add(Offset(nx.coerceIn(0.01f, 0.99f), ny.coerceIn(0f, 1f)))
                            onPointsChange(updated.sortedBy { it.x })
                        }
                    }
                )
            }
            .pointerInput(points) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val w = size.width
                        val h = size.height
                        
                        // Find closest point
                        var closestIndex = -1
                        var minDist = Float.MAX_VALUE
                        for (i in points.indices) {
                            val px = points[i].x * w
                            val py = (1f - points[i].y) * h
                            val dist = sqrt((startOffset.x - px) * (startOffset.x - px) + (startOffset.y - py) * (startOffset.y - py))
                            if (dist < touchRadiusPx && dist < minDist) {
                                minDist = dist
                                closestIndex = i
                            }
                        }
                        draggedIndex = closestIndex
                    },
                    onDragEnd = {
                        draggedIndex = -1
                    },
                    onDragCancel = {
                        draggedIndex = -1
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (draggedIndex == -1) return@detectDragGestures

                        val w = size.width
                        val h = size.height
                        if (w <= 0 || h <= 0) return@detectDragGestures

                        // Current coordinates of selected point in pixels
                        val currentPt = points[draggedIndex]
                        var px = currentPt.x * w + dragAmount.x
                        var py = (1f - currentPt.y) * h + dragAmount.y

                        // Normalize back to [0..1]
                        var nx = px / w
                        var ny = 1f - (py / h)

                        // Clamp values
                        ny = ny.coerceIn(0f, 1f)

                        val updated = points.toMutableList()
                        if (draggedIndex == 0) {
                            // Start point is locked to X=0
                            nx = 0f
                        } else if (draggedIndex == points.lastIndex) {
                            // End point is locked to X=1
                            nx = 1f
                        } else {
                            // Middle points are restricted between their neighbors' X values to maintain sorted order
                            val prevX = points[draggedIndex - 1].x
                            val nextX = points[draggedIndex + 1].x
                            nx = nx.coerceIn(prevX + 0.02f, nextX - 0.02f)
                        }

                        updated[draggedIndex] = Offset(nx, ny)
                        onPointsChange(updated)
                    }
                )
            }
    ) {
        val w = size.width
        val h = size.height

        // 1. Draw Grid Lines (4 vertical, 4 horizontal)
        for (i in 1..3) {
            val ratio = i / 4f
            // Vertical grid lines
            drawLine(
                color = gridColor,
                start = Offset(w * ratio, 0f),
                end = Offset(w * ratio, h),
                strokeWidth = 1.dp.toPx()
            )
            // Horizontal grid lines
            drawLine(
                color = gridColor,
                start = Offset(0f, h * ratio),
                end = Offset(w, h * ratio),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Draw diagonal reference line
        drawLine(
            color = gridColor.copy(alpha = 0.05f),
            start = Offset(0f, h),
            end = Offset(w, 0f),
            strokeWidth = 1.5.dp.toPx()
        )

        // 2. Draw Curve Lines
        if (points.isNotEmpty()) {
            val path = Path()
            // Start at first point
            val firstPx = points[0].x * w
            val firstPy = (1f - points[0].y) * h
            path.moveTo(firstPx, firstPy)

            for (i in 1 until points.size) {
                val px = points[i].x * w
                val py = (1f - points[i].y) * h
                path.lineTo(px, py)
            }

            drawPath(
                path = path,
                color = curveColor,
                style = Stroke(width = 3.5.dp.toPx())
            )
        }

        // 3. Draw Point Dots
        for (i in points.indices) {
            val px = points[i].x * w
            val py = (1f - points[i].y) * h
            
            // Draw an outer glowing circle
            drawCircle(
                color = curveColor.copy(alpha = 0.25f),
                radius = 12.dp.toPx(),
                center = Offset(px, py)
            )
            // Draw the point center
            drawCircle(
                color = if (i == draggedIndex) curveColor else pointColor,
                radius = 6.dp.toPx(),
                center = Offset(px, py)
            )
        }
    }
}
