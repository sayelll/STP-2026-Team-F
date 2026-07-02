package utils

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.Container
import korlibs.korge.view.position
import korlibs.korge.view.roundRect
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import service.server.ServerConnectionClient

fun Container.renderServerFieldMatrix(
    serverClient: ServerConnectionClient,
    selectedFieldId: String?,
    width: Double,
    height: Double,
    onFieldSelected: (String) -> Unit
): Container {
    return uiContainer {
        size = Size(width, height)

        val dimensions = serverClient.getConnectedWorldDimensions() ?: return@uiContainer
        val fields = serverClient.getWorldFields()
        val fieldsByCoordinate = fields.associateBy { field ->
            val coordinate = serverClient.getGridCoordinate(field)
            coordinate.x to coordinate.y
        }
        val gap = if (maxOf(dimensions.columns, dimensions.rows) > 6) 2.0 else 7.0
        val cellWidth = minOf(
            46.0,
            (width - (dimensions.columns - 1) * gap) / dimensions.columns
        )
        val cellHeight = minOf(
            36.0,
            (height - (dimensions.rows - 1) * gap) / dimensions.rows
        )
        val matrixWidth = dimensions.columns * cellWidth + (dimensions.columns - 1) * gap
        val matrixHeight = dimensions.rows * cellHeight + (dimensions.rows - 1) * gap
        val matrixX = (width - matrixWidth) / 2.0
        val matrixY = (height - matrixHeight) / 2.0
        val textSize = minOf(14.0, maxOf(7.0, cellHeight * 0.5))

        for (row in dimensions.rows - 1 downTo 0) {
            val visualRow = dimensions.rows - 1 - row

            for (column in 0 until dimensions.columns) {
                val field = fieldsByCoordinate[column to row] ?: continue
                val isSelected = field.fieldId == selectedFieldId
                val cellColor = when {
                    !serverClient.isSelectableField(field) -> Colors.RED
                    isSelected -> Colors.GREEN
                    else -> Colorization.menuButton
                }
                val cellTextColor = if (isSelected && Colorization.currentColorMode == ColorMode.LIGHT) {
                    Colors.BLACK
                } else {
                    Colorization.text
                }

                uiContainer {
                    size = Size(cellWidth, cellHeight)
                    position(
                        matrixX + column * (cellWidth + gap),
                        matrixY + visualRow * (cellHeight + gap)
                    )

                    roundRect(Size(cellWidth, cellHeight), RectCorners(8), Colorization.menuBorder)
                    roundRect(Size(cellWidth - 4, cellHeight - 4), RectCorners(6), cellColor) {
                        position(2, 2)
                    }
                    localizedText({ "$column,$row" }, textSize, cellTextColor, alignment = TextAlignment.MIDDLE_CENTER) {
                        position(cellWidth / 2, cellHeight / 2 + textSize * 0.3)
                    }

                    if (serverClient.isSelectableField(field)) {
                        uiButton {
                            size = parent?.size!!
                            alpha = 0.0
                        }.clickedByMouseOrProjection {
                            onFieldSelected(field.fieldId)
                        }
                    }
                }
            }
        }
    }
}
