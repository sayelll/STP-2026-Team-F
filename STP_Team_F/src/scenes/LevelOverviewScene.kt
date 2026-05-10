package scenes

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.position
import korlibs.korge.view.roundRect
import korlibs.korge.view.text
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import utils.UI
import utils.renderButton
import model.Sink
import model.Source


// This screen serves both as the level selector as well as the list of all saved constructions
class LevelOverviewScene (val levelList : List<Level>, val isLevelView : Boolean = true) : Scene() {
    override suspend fun SContainer.sceneMain() {
        val maxElements = 4                // Changeable variable for the maximum amount of displayed results per page
        val levelAmount = levelList.size   // Total amount of all levels / saves
        val xDist = 70.0                   // Distance from the edges of the screen on the x-Axis for buttons and list elements
        val innerBorder = 20               // Distance from rectangle to selectors on both x- and y-Axis
        val upperOuterBorder = 10
        val borderThickness = 6

        var currentPage = 0

        val selectorWidth = UI.WINDOW_WIDTH - (2 * xDist + 2 * innerBorder)
        val selectorHeight = 100
        val selectorDistY = 32


        uiContainer {
            this.scale = UI.SCALE
            val width = selectorWidth + (2 * innerBorder)
            val height = (selectorHeight * maxElements) + (selectorDistY * (maxElements - 1)) + (2 * innerBorder)
            position(xDist, upperOuterBorder)

            roundRect(Size(width, height), RectCorners(20), Colors.BLACK)

            roundRect(Size(width - borderThickness, height - borderThickness), RectCorners(15), UI.BACKGROUND_COLOR) {
                position(borderThickness / 2, borderThickness / 2)
            }
        }

        // List of levels / saved constructions
        val listContainer = uiContainer { this.scale = UI.SCALE }

        // Refreshes the list after changing pages
        fun updateList() {
            listContainer.removeChildren()
            val currentResults = levelList.drop(currentPage * maxElements).take(maxElements)

            listContainer.apply {
                currentResults.forEachIndexed { index, level ->
                    // Creates clickable level selector
                    uiContainer {
                        size = Size(selectorWidth, selectorHeight)
                        position(xDist + innerBorder, upperOuterBorder + innerBorder + index * (selectorHeight + selectorDistY))

                        // Button visual
                        roundRect(Size(selectorWidth, selectorHeight), RectCorners(20), Colors.BLACK) { }
                        roundRect(Size(selectorWidth - borderThickness, selectorHeight - borderThickness), RectCorners(15), Colors.WHITE) {
                            position(borderThickness / 2, borderThickness / 2)
                        }
                        text("Level $index", 26, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(40, selectorHeight / 2)
                        }
                        text(level.getDescription(), 18, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(150, selectorHeight / 2)
                        }

                        // Button logic
                        uiButton {
                            size = parent?.size!!
                            if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                        }.clicked {
                            launch {
                                // Decide which view to switch to, depending on which one we are on right now
                                if(isLevelView) {
                                    //TODO("Getter for level with levelNr")

                                    sceneContainer.changeTo { RoadViewScene() }
                                } else {
                                    //TODO("Implement load logic")

                                    sceneContainer.changeTo { RoadViewScene() }
                                }

                            }

                        }
                    }
                }
            }
        }

        updateList()

        // Buttons
        uiContainer {
            this.scale = UI.SCALE

            // Previous page button
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position(xDist, UI.Y_POS)

                // Button visual
                renderButton(text = "Vorherige Seite")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    if (currentPage > 0) {
                        currentPage--
                        updateList()
                    }
                }
            }

            // Next page button
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                position((UI.WINDOW_WIDTH - (xDist + UI.BUTTON_WIDTH)), UI.Y_POS)

                // Button visual
                renderButton(text = "Nächste Seite")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                }.clicked {
                    if ((currentPage + 1) * maxElements < levelAmount) {
                        currentPage++
                        updateList()
                    }
                }
            }

            // Button to switch between level overview and saved levels
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                centerXOnStage()
                y = UI.Y_POS

                // Switch to saved levels
                if (isLevelView) {

                    // Button visual
                    renderButton(text = "Gespeicherte Level")

                    // Button logic
                    uiButton {
                        size = parent?.size!!
                        if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                    }.clicked {
                        launch {
                            currentPage = 0

                            //TODO("Getter for saved levels")

                            val savedLevelList = listOf(
                                createTemporaryLevel(4, "Level begonnen am 04.05.2026"),
                                createTemporaryLevel(2, "Level begonnen am 08.12.2021")
                            )     // Temporary implementation
                            sceneContainer.changeTo { LevelOverviewScene(savedLevelList, false) }
                        }
                    }

                    // Switch to level overview
                } else {

                    // Button visual
                    renderButton(text = "Zur Übersicht")

                    // Button logic
                    uiButton {
                        size = parent?.size!!
                        if (UI.HIDE_BUTTONS) { this.alpha = 0.0 }
                    }.clicked {
                        launch {
                            currentPage = 0

                            //TODO("Getter for available levels")

                            val stageList = listOf(
                                createTemporaryLevel(1, "First level"),
                                createTemporaryLevel(2, "Second level"),
                                createTemporaryLevel(3, "Third level"),
                                createTemporaryLevel(4, "Forth level"),
                                createTemporaryLevel(5, "Fifth level")
                            )      // Temporary implementation

                            sceneContainer.changeTo { LevelOverviewScene(stageList, true) }
                        }
                    }
                }
            }

        }
    }

}

// Creates a dummy Source and Sink as well as a Graph object to initialize a temporary Level object.
private fun createTemporaryLevel(id: Int, description: String): Level {
    val graph = Graph()
    val source = Source(80.0, 120.0, 0.0, 1.0, "red", 0, graph)
    val sink = Sink(720.0, 120.0, "red", 0, graph)
    return Level(id, description, sink, source)
}
