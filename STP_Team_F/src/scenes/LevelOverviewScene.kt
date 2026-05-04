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

data class Level(val levelNr : Int, val levelDesc : String, )

class LevelOverviewScene (val levelList : List<Level>, val use : String) : Scene() {
    override suspend fun SContainer.sceneMain() {
        //val maxElements = 4
        //val levelAmount = levelList.size
        val xDist = 100 * UI.SCALE  // Distance from the edges of the screen on the x-Axis
        var currentPage = 0

        // Buttons
        uiContainer {

            uiButton("Vorherige Seite", Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)) {
                position(xDist * UI.SCALE, UI.Y_POS * UI.SCALE)

            }.clicked {
                if (currentPage > 0) {
                    //TODO
                    currentPage--
                }
            }

            if (use == "stages") {
                uiButton("Gespeicherte Level", Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)) {
                    centerXOnStage()
                    y = UI.Y_POS * UI.SCALE

                }.clicked {
                    launch {
                        currentPage = 0

                        //TODO("Getter for saved levels")

                        val savedLevelList = listOf(Level(0, "04.05.2026"), Level(1, "08.12.2021"))     // Temporary implementation
                        sceneContainer.changeTo { LevelOverviewScene(savedLevelList, "saved") }
                    }
                }
            } else {
                uiButton("Zurück zur Übersicht", Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)) {
                    centerXOnStage()
                    y = UI.Y_POS * UI.SCALE

                }.clicked {
                    launch {
                        currentPage = 0

                        //TODO("Getter for available stages")

                        val stageList = listOf(Level(0, "First level"), Level(1, "Second level"))      // Temporary implementation
                        sceneContainer.changeTo { LevelOverviewScene(stageList, "stages") }
                    }
                }


                uiButton("Nächste Seite", Size(UI.BUTTON_WIDTH, UI.BUTTON_HEIGHT)) {
                    position((sceneWidth - (xDist + UI.BUTTON_WIDTH)) * UI.SCALE, UI.Y_POS * UI.SCALE)

                }.clicked {
                    //TODO
                }
            }
        }
    }
}
