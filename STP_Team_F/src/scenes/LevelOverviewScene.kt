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

// Temporary class for saving level data, will later be replaced
data class Level(val levelNr : Int, val levelDesc : String)

// This screen serves both as the level selector as well as the list of all saved constructions
class LevelOverviewScene (val levelList : List<Level>, val isLevelView : Boolean = true) : Scene() {
    override suspend fun SContainer.sceneMain() {
        val maxElements = 4                 // Changeable variable for the maximum amount of displayed results per page
        val levelAmount = levelList.size    // Total amount of all levels / saves
        val xDist = 100 * UI.SCALE          // Distance from the edges of the screen on the x-Axis for buttons and list elements
        var currentPage = 0

        // List of levels / saved constructions
        val listContainer = uiContainer { }

        // Refreshes the list after changing pages
        fun updateList() {
            listContainer.removeChildren()
            val currentResults = levelList.drop(currentPage * maxElements).take(maxElements)
            
            listContainer.apply {
                currentResults.forEachIndexed { index, level ->
                    // Creates clickable level selector
                    uiButton("Level ${level.levelNr}: ${level.levelDesc}", Size(sceneWidth * 0.5, UI.BUTTON_HEIGHT)) {
                        centerXOnStage()
                        y = (150 * UI.SCALE) + (index * (UI.BUTTON_HEIGHT + 20 * UI.SCALE))
                    }.clicked {
                        launch {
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

        updateList()

        // Buttons
        uiContainer {

            // Previous page button
            uiButton("Vorherige Seite", Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)) {
                position(xDist * UI.SCALE, UI.Y_POS * UI.SCALE)

            }.clicked {
                if (currentPage > 0) {
                    currentPage--
                    updateList()
                }
            }

            // Next page button
            uiButton("Nächste Seite", Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)) {
                position((sceneWidth - (xDist + UI.BUTTON_WIDTH)) * UI.SCALE, UI.Y_POS * UI.SCALE)

            }.clicked {
                if ((currentPage + 1) * maxElements < levelAmount) {
                    currentPage++
                    updateList()
                }
            }

            // Button to switch between level overview and saved levels
            if (isLevelView) {
                uiButton("Gespeicherte Level", Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)) {
                    centerXOnStage()
                    y = UI.Y_POS * UI.SCALE

                }.clicked {
                    launch {
                        currentPage = 0

                        //TODO("Getter for saved levels")

                        val savedLevelList = listOf(Level(4, "Level begonnen am 04.05.2026"), Level(2, "Level begonnen am 08.12.2021"))     // Temporary implementation
                        sceneContainer.changeTo { LevelOverviewScene(savedLevelList, false) }
                    }
                }
            } else {
                uiButton("Zurück zur Übersicht", Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)) {
                    centerXOnStage()
                    y = UI.Y_POS * UI.SCALE

                }.clicked {
                    launch {
                        currentPage = 0

                        //TODO("Getter for available levels")

                        val stageList = listOf(Level(1, "First level"), Level(2, "Second level"), Level(3, "Third level"), Level(4, "Forth level"), Level(5, "Fifth level"))      // Temporary implementation


                        sceneContainer.changeTo { LevelOverviewScene(stageList, true) }
                    }
                }
            }



        }
    }
}
