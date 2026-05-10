package scenes

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.SolidRect
import korlibs.korge.view.position
import korlibs.korge.view.graphics
import korlibs.math.geom.vector.StrokeInfo
import korlibs.korge.view.container
import korlibs.korge.view.solidRect
import korlibs.korge.view.text
import korlibs.math.geom.*
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import model.Sink
import model.Source
import model.Point
import renderButton
import kotlin.math.*
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.component3
import kotlin.collections.component4

// This is the main screen where the building phase and simulation will take place
class RoadViewScene : Scene() {
    override suspend fun SContainer.sceneMain() {
        val xDist = 30.0  // Distance from the edges of the screen on the x-Axis

        val testGraph: Graph = Graph()

        val xS = 100.0
        val yS = 100.0
        val source: Source = Source(xS, yS, 90.0, 0.0, "black", 0, testGraph)

        val xP = xS + 100
        val yP = yS + 50
        val point: Point = Point(xP, yP, testGraph)

        drawSource(source)

        // Extendable buttons via logic below
        val extension = uiContainer {
            this.visible = false
            this.mouseEnabled = false
            this.scale = UI.SCALE
            val buttonDist = 65

            // Button to start the Simulation
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist, UI.Y_POS)

                // Button visuals
                renderButton(text = "Starte Simulation")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clicked {
                    //TODO("Implement Simulation Logic")
                    print("Simulation logic not implemented yet")
                }
            }
            // Button to go to the level overview
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist + UI.BUTTON_WIDTH + buttonDist, UI.Y_POS)

                // Button visuals
                renderButton(text = "Zurück zur Übersicht")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clicked {
                    launch {
                        //TODO("Getter for available levels")
                        /*
                                                val stageList = listOf(
                                                    Level(1, "First level"),
                                                    Level(2, "Second level"),
                                                    Level(3, "Third level"),
                                                    Level(4, "Forth level"),
                                                    Level(5, "Fifth level")
                                                )      // Temporary implementation
                                                sceneContainer.changeTo { LevelOverviewScene(stageList, true) }

                         */
                    }
                }
            }

            // Button to save the current gamestate and switch to the save notice
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist + 2 * UI.BUTTON_WIDTH + 2 * buttonDist, UI.Y_POS)

                // Button visuals
                renderButton(text = "Speichern")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clicked {
                    launch {
                        //TODO("Implement Save Logic")
                        sceneContainer.changeTo { LevelSavedNotificationScene() }
                    }
                }
            }

        }

        // Button and logic for extending and retracting the additional buttons above
        uiContainer {
            this.scale = UI.SCALE
            this.mouseEnabled = true
            val buttonWidth = 90
            size = Size(buttonWidth, UI.BUTTON_HEIGHT)
            position(UI.WINDOW_WIDTH - (xDist + buttonWidth), UI.Y_POS)

            // Button visuals
            renderButton(buttonWidth)
            val symbol = text("+", 50, Colors.WHITE, alignment = TextAlignment.MIDDLE_CENTER) {
                x = buttonWidth / 2.0
                y = UI.BUTTON_HEIGHT / 2.0 + 5
            }

            // Button logic
            uiButton {
                size = parent?.size!!
                if (UI.HIDE_BUTTONS) {
                    this.alpha = 0.0
                }
            }.clicked {
                // Extend
                if (extension.visible) {
                    extension.visible = false
                    extension.mouseEnabled = false
                    symbol.text = "+"
                    symbol.textSize = 50.0

                    // Retract
                } else {
                    extension.visible = true
                    extension.mouseEnabled = true
                    symbol.text = "-"
                    symbol.textSize = 65.0
                }
            }
        }
    }

    private fun SContainer.drawLevel(level: Level) {
        // Draw source and sink from level
        val source = level.getSource()
        val sink = level.getSink()

        // TODO Level.sink and Level.source is set nullable. (for testing purpose)
        //drawSource(source)
        //drawSink(sink)

        // Alternative method call in case Level.sink an Level.source is nullable
        /*
        level.getSource()?.let { drawSourceOrSink(it) }
        level.getSink()?.let { drawSourceOrSink(it) }
         */
    }

    private fun SContainer.drawSource(source: Source) {
        val posX = source.getX()
        val posY = source.getY()
        val directionDeg = source.getDirection()


        val rectWidth = 58.0
        val rectHeight = 35.0

        container {
            x = posX
            y = posY
            rotation = Angle.fromDegrees(directionDeg)

            graphics {
                fill(Colors["#494444"]) {
                    roundRect(-rectWidth / 2.0, -rectHeight / 2.0, rectWidth, rectHeight, 6.0)
                }
            }
            graphics {
                val strokeInfo = StrokeInfo(thickness = 2.5)
                stroke(Colors.SKYBLUE, strokeInfo) { moveTo(-20.0, 0.0); lineTo(20.0, 0.0) }
                stroke(Colors.SKYBLUE, strokeInfo) { moveTo(20.0, 0.0); lineTo(5.0, -12.0) }
                stroke(Colors.SKYBLUE, strokeInfo) { moveTo(20.0, 0.0); lineTo(5.0, 12.0) }
            }
        }

        connectSourceWithStreet(source, posX, posY)
    }

    private fun SContainer.connectSourceWithStreet(source: Source, posX: Double, posY: Double) {
        val rectWidth = 58.0
        val directionDeg = source.getDirection()
        val directionRad = directionDeg * PI / 180.0
        val searchRadius: Double = 300.0
        val streetWidth = 35.0
        val startPos = rectWidth / 2.0

        // World coordinates of the road start (arrow tip)
        val startWorldX = posX + startPos * cos(directionRad)
        val startWorldY = posY + startPos * sin(directionRad)

        // Nearest graph point within searchRadius, excluding the source itself
        val nearestPoint = source.getGraph().getPoints()
            .filter { it !== source }
            .filter { p ->
                val dx = p.getX() - startWorldX
                val dy = p.getY() - startWorldY
                sqrt(dx * dx + dy * dy) <= searchRadius
            }
            .minByOrNull { p ->
                val dx = p.getX() - startWorldX
                val dy = p.getY() - startWorldY
                sqrt(dx * dx + dy * dy)
            }

        container {
            x = posX
            y = posY
            rotation = Angle.fromDegrees(directionDeg)

            // Draw road to nearest point before source rect (so rect renders on top)
            if (nearestPoint != null) {
                // Convert world point to local container coordinates
                val dx = nearestPoint.getX() - posX
                val dy = nearestPoint.getY() - posY
                val localX = dx * cos(directionRad) + dy * sin(directionRad)
                val localY = -dx * sin(directionRad) + dy * cos(directionRad)

                // Tension controls how long the curve stays in the source direction before bending
                val tension = sqrt((localX - startPos) * (localX - startPos) + localY * localY) / 2.0

                graphics {
                    stroke(Colors["#494444"], StrokeInfo(thickness = streetWidth)) {
                        moveTo(startPos - 4, 0.0)
                        cubicTo(
                            startPos + tension, 0.0,   // P1: extends in source direction
                            localX - tension, localY,  // P2: arrives parallel to source direction
                            localX, localY
                        )
                    }
                }
            }
        }


    }

    // Depending on the type and screen position, choose the right visual for the source or sink
    private fun SContainer.drawSink(sink: Sink) {
        val x = sink.getX()
        val y = sink.getY()
        val screenWidth = UI.WINDOW_WIDTH * UI.SCALE
        val screenHeight = UI.WINDOW_HEIGHT * UI.SCALE

        // Exception if point is a corner
        // TODO (Maybe this could be fixed)
        val isCorner = (x == 0.0 || x == screenWidth) && (y == 0.0 || y == screenHeight)
        if (isCorner) throw IllegalArgumentException("Point is a corner")

        // Depending on screen side choose right visualisation
        if (x == 0.0) { // Left Screen
            createSink(x, y, "left")
        } else if (x == UI.WINDOW_WIDTH * UI.SCALE) { // Right Screen
            createSink(x, y, "right")
        } else if (y == 0.0) { // Top Screen
            createSink(x, y, "up")
        } else { // Bot Screen
            createSink(x, y, "down")
        }
    }

    // Create a source or sink with the arrow pointing in a direction
    private fun SContainer.createSink(posX: Double, posY: Double, direction: String) {

        val screenWidth = UI.WINDOW_WIDTH * UI.SCALE
        val screenHeight = UI.WINDOW_HEIGHT * UI.SCALE
        // set street depending on direction parameter
        val isVertical = direction == "up" || direction == "down"
        val rectWidth = if (isVertical) 35.0 else 58.0
        val rectHeight = if (isVertical) 58.0 else 35.0

        // Throw Exception if position is not on screen edge
        val onEdge = posX == 0.0 || posX == screenWidth
            || posY == 0.0 || posY == screenHeight
        if (!onEdge) throw IllegalArgumentException(
            "Position ($posX, $posY) is not on screen Edge"
        )

        // Anchor for the visual to stay on screen
        val clampedX = (posX - rectWidth / 2).coerceIn(0.0, screenWidth - rectWidth)
        val clampedY = (posY - rectHeight / 2).coerceIn(0.0, screenHeight - rectHeight)

        position(clampedX, clampedY)

        graphics {
            fill(Colors["#494444"]) {
                roundRect(0.0, 0.0, rectWidth, rectHeight, 6.0)
            }
        }
        graphics {
            // Draw arrow depending on direction parameter
            // Get center point
            val cx = rectWidth / 2.0
            val cy = rectHeight / 2.0
            // Hand over coordinates depending on file direction
            val (start, end, h1, h2) = when (direction) {
                "right" -> listOf(
                    Point(cx - 20, cy),
                    Point(cx + 20, cy),
                    Point(cx + 5, cy - 12),
                    Point(cx + 5, cy + 12)
                )

                "left" -> listOf(Point(cx + 20, cy), Point(cx - 20, cy), Point(cx - 5, cy - 12), Point(cx - 5, cy + 12))
                "up" -> listOf(Point(cx, cy + 20), Point(cx, cy - 20), Point(cx - 12, cy - 5), Point(cx + 12, cy - 5))
                "down" -> listOf(Point(cx, cy - 20), Point(cx, cy + 20), Point(cx - 12, cy + 5), Point(cx + 12, cy + 5))
                else -> throw IllegalArgumentException("Unknown direction: $direction")
            }
            val strokeInfo = StrokeInfo(thickness = 2.5)
            // draw arrow
            stroke(Colors.SKYBLUE, strokeInfo) { moveTo(start.x, start.y); lineTo(end.x, end.y) }
            stroke(Colors.SKYBLUE, strokeInfo) { moveTo(end.x, end.y); lineTo(h1.x, h1.y) }
            stroke(Colors.SKYBLUE, strokeInfo) { moveTo(end.x, end.y); lineTo(h2.x, h2.y) }
        }
    }

}

