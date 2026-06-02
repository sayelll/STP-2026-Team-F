package scenes

import korlibs.image.color.Colors
import korlibs.image.text.TextAlignment
import korlibs.korge.scene.Scene
import korlibs.korge.ui.clicked
import korlibs.korge.ui.uiButton
import korlibs.korge.ui.uiContainer
import korlibs.korge.view.SContainer
import korlibs.korge.view.align.centerXOnStage
import korlibs.korge.view.container
import korlibs.korge.view.position
import korlibs.korge.view.roundRect
import korlibs.korge.view.text
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import utils.Constants
import utils.UI
import utils.renderButton

// This screen comes up after saving a level successfully
class SettingsScene(
    val roadGraph: Graph,
    val roadLevel: Level
) : Scene() {
    override suspend fun SContainer.sceneInit() {
        uiContainer {
            this.scale = UI.SCALE

            // Settings list
            uiContainer {
                val width = 700.0
                val height = 400.0
                size = Size(width, height)
                x = (UI.WINDOW_WIDTH - width) / 2
                y = (UI.WINDOW_HEIGHT - height) / 2

                // Background
                uiContainer {
                    roundRect(Size(width, height), RectCorners(20), Colors.BLACK) {
                    }

                    roundRect(Size(width - Constants.SETTINGS_LINE_HEIGHT, height - Constants.SETTINGS_LINE_HEIGHT), RectCorners(18), Colors.WHITE) {
                        position(2, 2)
                    }
                }

                // Colorblind mode toggle
                uiContainer {
                    size = Size(width - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                    position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y)

                    text("Farbenblind Modus", Constants.SETTINGS_TEXT_SIZE, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                        position(0, UI.BUTTON_HEIGHT / 2 + 6)
                    }

                    // Divider line
                    roundRect(Size(width - 2 * Constants.SETTINGS_PADDING_X, Constants.SETTINGS_LINE_HEIGHT - 1), RectCorners(2), Colors.BLACK) {
                        position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                    }

                    // Button
                    uiContainer {
                        size = Size(Constants.SETTINGS_COLORBLIND_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                        position(width - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_COLORBLIND_BUTTON_WIDTH, 0)

                        // Button visual
                        renderButton(Constants.SETTINGS_COLORBLIND_BUTTON_WIDTH, UI.BUTTON_HEIGHT, "")
                        val text = text("", 20, alignment = TextAlignment.MIDDLE_CENTER) {
                            x = Constants.SETTINGS_COLORBLIND_BUTTON_WIDTH / 2.0
                            y = UI.BUTTON_HEIGHT / 2.0 + 2
                        }
                        text.text = if (UI.colorBlind) "Ausschalten" else "Anschalten"

                        // Button logic
                        uiButton {
                            size = parent!!.size
                            if (UI.HIDE_BUTTONS) {
                                this.alpha = 0.0
                            }
                        }.clicked {
                            UI.colorBlind = !UI.colorBlind
                            text.text = if (UI.colorBlind) "Ausschalten" else "Anschalten"
                        }
                    }
                }

                // Friction coefficient switch
                uiContainer {
                    size = Size(width - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                    position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + 3 * UI.BUTTON_HEIGHT)

                    text("Wetterlage", Constants.SETTINGS_TEXT_SIZE, Colors.BLACK, alignment = TextAlignment.MIDDLE_LEFT) {
                        position(0, UI.BUTTON_HEIGHT / 2 + 6)
                    }

                    // Divider line
                    roundRect(Size(width - 2 * Constants.SETTINGS_PADDING_X, Constants.SETTINGS_LINE_HEIGHT - 1), RectCorners(2), Colors.BLACK) {
                        position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                    }

                    var sunButtonVisual = container { }
                    var rainButtonVisual = container { }
                    var snowButtonVisual = container { }

                    // Sun
                    uiContainer {
                        size = Size(Constants.SETTINGS_WEATHER_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                        position(width - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_WEATHER_BUTTON_WIDTH, 0)

                        // Button visual
                        sunButtonVisual = renderButton(Constants.SETTINGS_WEATHER_BUTTON_WIDTH, UI.BUTTON_HEIGHT, "Sonne")

                        // Button logic
                        uiButton {
                            size = parent!!.size
                            if (UI.HIDE_BUTTONS) {
                                this.alpha = 0.0
                            }
                            if (Constants.weather == Constants.WEATHER_SUN) {
                                sunButtonVisual.alpha = 1.0
                            }
                        }.clicked {
                            Constants.weather = Constants.WEATHER_SUN
                            sunButtonVisual.alpha = 0.5
                            rainButtonVisual.alpha = 1.0
                            snowButtonVisual.alpha = 1.0
                        }
                    }

                    // Rain
                    uiContainer {
                        size = Size(Constants.SETTINGS_WEATHER_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                        position(width - 2 * Constants.SETTINGS_PADDING_X - 2 * Constants.SETTINGS_WEATHER_BUTTON_WIDTH - Constants.SETTINGS_BUTTON_DIST, 0)

                        // Button visual
                        rainButtonVisual = renderButton(Constants.SETTINGS_WEATHER_BUTTON_WIDTH, UI.BUTTON_HEIGHT, "Regen")

                        // Button logic
                        uiButton {
                            size = parent!!.size
                            if (UI.HIDE_BUTTONS) {
                                this.alpha = 0.0
                            }
                            if (Constants.weather == Constants.WEATHER_RAIN) {
                                sunButtonVisual.alpha = 1.0
                            }
                        }.clicked {
                            Constants.weather = Constants.WEATHER_RAIN
                            sunButtonVisual.alpha = 1.0
                            rainButtonVisual.alpha = 0.5
                            snowButtonVisual.alpha = 1.0
                        }
                    }

                    // Snow
                    uiContainer {
                        size = Size(Constants.SETTINGS_WEATHER_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                        position(width - 2 * Constants.SETTINGS_PADDING_X - 3 * Constants.SETTINGS_WEATHER_BUTTON_WIDTH - 2 * Constants.SETTINGS_BUTTON_DIST, 0)

                        // Button visual
                        snowButtonVisual = renderButton(Constants.SETTINGS_WEATHER_BUTTON_WIDTH, UI.BUTTON_HEIGHT, "Schnee")

                        // Button logic
                        uiButton {
                            size = parent!!.size
                            if (UI.HIDE_BUTTONS) {
                                this.alpha = 0.0
                            }
                            if (Constants.weather == Constants.WEATHER_SNOW) {
                                sunButtonVisual.alpha = 1.0
                            }
                        }.clicked {
                            Constants.weather = Constants.WEATHER_SUN
                            sunButtonVisual.alpha = 1.0
                            rainButtonVisual.alpha = 1.0
                            snowButtonVisual.alpha = 0.5
                        }
                    }

                }
            }

            // Button to return to the saved levels view
            uiContainer {
                size = UI.DEFAULT_BUTTON_SIZE
                centerXOnStage()
                y = UI.Y_POS

                // Button visual
                renderButton(text = "Zurück zum Level")

                // Button logic
                uiButton {
                    size = parent?.size!!
                    if (UI.HIDE_BUTTONS) {
                        this.alpha = 0.0
                    }
                }.clicked {
                    launch {
                        sceneContainer.changeTo { RoadViewScene(roadGraph, roadLevel) }
                    }
                }
            }
        }
    }
}
