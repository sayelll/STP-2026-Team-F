package scenes

import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.position
import korlibs.math.geom.Size
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import model.Sink
import model.Source
import renderButton


// This screen serves both as the level selector as well as the list of all saved constructions
class LevelOverviewScene (val levelList : List<Level>, val isLevelView : Boolean = true) : Scene() {
    override suspend fun SContainer.sceneMain() {
        val maxElements = 4                 // Changeable variable for the maximum amount of displayed results per page
        val levelAmount = levelList.size    // Total amount of all levels / saves
        val xDist = 100                     // Distance from the edges of the screen on the x-Axis for buttons and list elements
        var currentPage = 0

        // List of levels / saved constructions
        val listContainer = uiContainer {
            this.scale = UI.SCALE
        }

        // Refreshes the list after changing pages
        fun updateList() {
            listContainer.removeChildren()
            val currentResults = levelList.drop(currentPage * maxElements).take(maxElements)

            listContainer.apply {
                currentResults.forEachIndexed { index, level ->
                    // Creates clickable level selector
                    uiContainer {
                        val selectorWidth = UI.WINDOW_WIDTH - 2 * xDist
                        val selectorHeight = 70
                        size = Size(selectorWidth, selectorHeight)
                        position(xDist.toDouble(), 70.0 + index * (UI.BUTTON_HEIGHT * 2 + 30))

                        // Button visual
                        renderButton(selectorWidth, selectorHeight, "Level ${level.getId()}: ${level.getDescription()}")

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
                                createExampleLevel(4, "Level begonnen am 04.05.2026", 70.0, 260.0, 730.0, 260.0, "yellow"),
                                createExampleLevel(2, "Level begonnen am 08.12.2021", 90.0, 180.0, 700.0, 300.0, "blue")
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
                                createExampleLevel(1, "First level", 80.0, 120.0, 720.0, 120.0, "red"),
                                createExampleLevel(2, "Second level", 90.0, 180.0, 700.0, 300.0, "blue"),
                                createExampleLevel(3, "Third level", 120.0, 330.0, 680.0, 130.0, "green"),
                                createExampleLevel(4, "Forth level", 70.0, 260.0, 730.0, 260.0, "yellow"),
                                createExampleLevel(5, "Fifth level", 140.0, 110.0, 660.0, 340.0, "purple")
                            )      // Temporary implementation

                            sceneContainer.changeTo { LevelOverviewScene(stageList, true) }
                        }
                    }
                }
            }

        }
    }

}

private fun createExampleLevel(
    id: Int,
    description: String,
    sourceX: Double,
    sourceY: Double,
    sinkX: Double,
    sinkY: Double,
    color: String
): Level {
    val graph = Graph()
    val source = Source(sourceX, sourceY, 0.0, 1.0, color, 0, graph)
    val sink = Sink(sinkX, sinkY, color, 0, graph)
    return Level(id, description, sink, source)
}
