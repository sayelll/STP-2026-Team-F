package scenes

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
import korlibs.math.geom.RectCorners
import korlibs.math.geom.Size
import kotlinx.coroutines.launch
import model.Graph
import model.Level
import utils.AppLanguage
import utils.ColorMode
import utils.Colorization
import utils.Colorization.colorBlind
import utils.Colorization.currentColorMode
import utils.Constants
import utils.Strings
import utils.UI
import utils.localizedText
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
                size = Size(Constants.SETTINGS_BOX_WIDTH, Constants.SETTINGS_BOX_HEIGHT)
                x = (UI.WINDOW_WIDTH - Constants.SETTINGS_BOX_WIDTH) / 2
                y = (UI.WINDOW_HEIGHT - Constants.SETTINGS_BOX_HEIGHT) / 2

                // Background
                uiContainer {
                    roundRect(Size(Constants.SETTINGS_BOX_WIDTH, Constants.SETTINGS_BOX_HEIGHT), RectCorners(20),
                        Colorization.menuBorder) {
                    }

                    roundRect(Size(Constants.SETTINGS_BOX_WIDTH - Constants.SETTINGS_LINE_HEIGHT, Constants.SETTINGS_BOX_HEIGHT - Constants.SETTINGS_LINE_HEIGHT), RectCorners(18), Colorization.menuButton) {
                        position(2, 2)
                    }
                }

                var currentPage = 0
                if(currentPage == 0) {
                    // Colorblind mode toggle
                    uiContainer {
                        size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                        position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y)

                        localizedText({ Strings.colorBlindMode }, Constants.SETTINGS_TEXT_SIZE, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(0, UI.BUTTON_HEIGHT / 2 + 6)
                        }

                        // Divider line
                        roundRect(Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, Constants.SETTINGS_LINE_HEIGHT - 1), RectCorners(2), Colorization.menuBorder) {
                            position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                        }

                        // Button
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH, 0)

                            // Button visual
                            renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { if (colorBlind) Strings.disable else Strings.enable },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                colorBlind = !colorBlind
                            }
                        }
                    }

                    // Friction coefficient switch
                    uiContainer {
                        size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                        position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + Constants.SETTINGS_BUTTON_DIST_Y)

                        localizedText({ Strings.weather }, Constants.SETTINGS_TEXT_SIZE, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(0, UI.BUTTON_HEIGHT / 2 + 6)
                        }

                        // Divider line
                        roundRect(Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, Constants.SETTINGS_LINE_HEIGHT - 1), RectCorners(2), Colorization.menuBorder) {
                            position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                        }

                        var sunButtonVisual = container { }
                        var rainButtonVisual = container { }
                        var snowButtonVisual = container { }

                        fun updateWeatherButtonSelection() {
                            sunButtonVisual.alpha = if (Constants.mu == Constants.WEATHER_SUN) 0.5 else 1.0
                            rainButtonVisual.alpha = if (Constants.mu == Constants.WEATHER_RAIN) 0.5 else 1.0
                            snowButtonVisual.alpha = if (Constants.mu == Constants.WEATHER_SNOW) 0.5 else 1.0
                        }

                        // Sun
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH, 0)

                            // Button visual
                            sunButtonVisual = renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { Strings.weatherSun },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                Constants.mu = Constants.WEATHER_SUN
                                updateWeatherButtonSelection()
                            }
                        }

                        // Rain
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - 2 * Constants.SETTINGS_BUTTON_WIDTH - Constants.SETTINGS_BUTTON_DIST_X, 0)

                            // Button visual
                            rainButtonVisual = renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { Strings.weatherRain },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                Constants.mu = Constants.WEATHER_RAIN
                                updateWeatherButtonSelection()
                            }
                        }

                        // Snow
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - 3 * Constants.SETTINGS_BUTTON_WIDTH - 2 * Constants.SETTINGS_BUTTON_DIST_X, 0)

                            // Button visual
                            snowButtonVisual = renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { Strings.weatherSnow },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                Constants.mu = Constants.WEATHER_SNOW
                                updateWeatherButtonSelection()
                            }
                        }

                        updateWeatherButtonSelection()

                    }

                    // Language switch
                    uiContainer {
                        size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                        position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + 2 * Constants.SETTINGS_BUTTON_DIST_Y)

                        localizedText({ Strings.language }, Constants.SETTINGS_TEXT_SIZE, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(0, UI.BUTTON_HEIGHT / 2 + 6)
                        }

                        // Divider line
                        roundRect(Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, Constants.SETTINGS_LINE_HEIGHT - 1), RectCorners(2), Colorization.menuBorder) {
                            position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                        }

                        var germanButtonVisual = container { }
                        var englishButtonVisual = container { }

                        fun updateLanguageButtonSelection() {
                            germanButtonVisual.alpha = if (Strings.currentLanguage == AppLanguage.GERMAN) 0.5 else 1.0
                            englishButtonVisual.alpha = if (Strings.currentLanguage == AppLanguage.ENGLISH) 0.5 else 1.0
                        }

                        // German
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH, 0)

                            // Button visual
                            germanButtonVisual = renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { Strings.languageGerman },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                Strings.currentLanguage = AppLanguage.GERMAN
                                updateLanguageButtonSelection()
                            }
                        }

                        // English
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - 2 * Constants.SETTINGS_BUTTON_WIDTH - Constants.SETTINGS_BUTTON_DIST_X, 0)

                            // Button visual
                            englishButtonVisual = renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { Strings.languageEnglish },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                Strings.currentLanguage = AppLanguage.ENGLISH
                                updateLanguageButtonSelection()
                            }
                        }
                        updateLanguageButtonSelection()

                    }

                    // Simulation speed clicker
                    uiContainer {
                        size = Size(width - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                        position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + 3 * Constants.SETTINGS_BUTTON_DIST_Y)

                        localizedText({ Strings.simulationSpeed }, Constants.SETTINGS_TEXT_SIZE, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(0, UI.BUTTON_HEIGHT / 2 + 6)
                        }

                        val controlWidth = Constants.SETTINGS_BUTTON_WIDTH
                        val adjustmentButtonWidth = 35.0
                        val speedButtonSpacing = 5.0
                        val valueWidth = controlWidth - 2 * adjustmentButtonWidth - 2 * speedButtonSpacing
                        val controlX = Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH

                        // Decrease button
                        uiContainer {
                            size = Size(adjustmentButtonWidth, UI.BUTTON_HEIGHT)
                            position(controlX, 0)

                            renderButton(
                                adjustmentButtonWidth,
                                textProvider = { "-" },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                if (Constants.SIMULATION_SPEED > Constants.MIN_SIMULATION_SPEED) {
                                    Constants.SIMULATION_SPEED--
                                }
                            }
                        }

                        // Current speed
                        renderButton(
                            valueWidth,
                            textProvider = { "${Constants.SIMULATION_SPEED}x" },
                            alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                        ).position(
                            controlX + adjustmentButtonWidth + speedButtonSpacing,
                            0
                        )

                        // Increase button
                        uiContainer {
                            size = Size(adjustmentButtonWidth, UI.BUTTON_HEIGHT)
                            position(controlX + controlWidth - adjustmentButtonWidth, 0)

                            renderButton(
                                adjustmentButtonWidth,
                                textProvider = { "+" },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                if (Constants.SIMULATION_SPEED < Constants.MAX_SIMULATION_SPEED) {
                                    Constants.SIMULATION_SPEED++
                                }
                            }
                        }
                    }
                } else {
                    // Setting 1
                    uiContainer {
                        size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                        position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y)

                        localizedText({ Strings.colorBlindMode }, Constants.SETTINGS_TEXT_SIZE, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(0, UI.BUTTON_HEIGHT / 2 + 6)
                        }

                        // Divider line
                        roundRect(Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, Constants.SETTINGS_LINE_HEIGHT - 1), RectCorners(2), Colorization.menuBorder) {
                            position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                        }

                        // Button
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH, 0)

                            // Button visual
                            renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { if (colorBlind) Strings.disable else Strings.enable },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                colorBlind = !colorBlind
                            }
                        }
                    }

                    // Setting 2
                    uiContainer {
                        size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                        position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + Constants.SETTINGS_BUTTON_DIST_Y)

                        localizedText({ Strings.weather }, Constants.SETTINGS_TEXT_SIZE, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(0, UI.BUTTON_HEIGHT / 2 + 6)
                        }

                        // Divider line
                        roundRect(Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, Constants.SETTINGS_LINE_HEIGHT - 1), RectCorners(2), Colorization.menuBorder) {
                            position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                        }

                        var sunButtonVisual = container { }
                        var rainButtonVisual = container { }
                        var snowButtonVisual = container { }

                        fun updateWeatherButtonSelection() {
                            sunButtonVisual.alpha = if (Constants.mu == Constants.WEATHER_SUN) 0.5 else 1.0
                            rainButtonVisual.alpha = if (Constants.mu == Constants.WEATHER_RAIN) 0.5 else 1.0
                            snowButtonVisual.alpha = if (Constants.mu == Constants.WEATHER_SNOW) 0.5 else 1.0
                        }

                        // Sun
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH, 0)

                            // Button visual
                            sunButtonVisual = renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { Strings.weatherSun },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                Constants.mu = Constants.WEATHER_SUN
                                updateWeatherButtonSelection()
                            }
                        }

                        // Rain
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - 2 * Constants.SETTINGS_BUTTON_WIDTH - Constants.SETTINGS_BUTTON_DIST_X, 0)

                            // Button visual
                            rainButtonVisual = renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { Strings.weatherRain },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                Constants.mu = Constants.WEATHER_RAIN
                                updateWeatherButtonSelection()
                            }
                        }

                        // Snow
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - 3 * Constants.SETTINGS_BUTTON_WIDTH - 2 * Constants.SETTINGS_BUTTON_DIST_X, 0)

                            // Button visual
                            snowButtonVisual = renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { Strings.weatherSnow },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                Constants.mu = Constants.WEATHER_SNOW
                                updateWeatherButtonSelection()
                            }
                        }

                        updateWeatherButtonSelection()

                    }

                    // Setting 3
                    uiContainer {
                        size = Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                        position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + 2 * Constants.SETTINGS_BUTTON_DIST_Y)

                        localizedText({ Strings.language }, Constants.SETTINGS_TEXT_SIZE, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(0, UI.BUTTON_HEIGHT / 2 + 6)
                        }

                        // Divider line
                        roundRect(Size(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X, Constants.SETTINGS_LINE_HEIGHT - 1), RectCorners(2), Colorization.menuBorder) {
                            position(0, UI.BUTTON_HEIGHT + Constants.SETTINGS_PADDING_Y - Constants.SETTINGS_LINE_HEIGHT / 2)
                        }

                        var germanButtonVisual = container { }
                        var englishButtonVisual = container { }

                        fun updateLanguageButtonSelection() {
                            germanButtonVisual.alpha = if (Strings.currentLanguage == AppLanguage.GERMAN) 0.5 else 1.0
                            englishButtonVisual.alpha = if (Strings.currentLanguage == AppLanguage.ENGLISH) 0.5 else 1.0
                        }

                        // German
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH, 0)

                            // Button visual
                            germanButtonVisual = renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { Strings.languageGerman },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                Strings.currentLanguage = AppLanguage.GERMAN
                                updateLanguageButtonSelection()
                            }
                        }

                        // English
                        uiContainer {
                            size = Size(Constants.SETTINGS_BUTTON_WIDTH, UI.BUTTON_HEIGHT)
                            position(Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - 2 * Constants.SETTINGS_BUTTON_WIDTH - Constants.SETTINGS_BUTTON_DIST_X, 0)

                            // Button visual
                            englishButtonVisual = renderButton(
                                Constants.SETTINGS_BUTTON_WIDTH,
                                textProvider = { Strings.languageEnglish },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            // Button logic
                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                Strings.currentLanguage = AppLanguage.ENGLISH
                                updateLanguageButtonSelection()
                            }
                        }
                        updateLanguageButtonSelection()

                    }

                    // Setting 3

                    uiContainer {
                        size = Size(width - 2 * Constants.SETTINGS_PADDING_X, UI.BUTTON_HEIGHT)
                        position(Constants.SETTINGS_PADDING_X, Constants.SETTINGS_PADDING_Y + 3 * Constants.SETTINGS_BUTTON_DIST_Y)

                        localizedText({ Strings.simulationSpeed }, Constants.SETTINGS_TEXT_SIZE, Colorization.text, alignment = TextAlignment.MIDDLE_LEFT) {
                            position(0, UI.BUTTON_HEIGHT / 2 + 6)
                        }

                        val controlWidth = Constants.SETTINGS_BUTTON_WIDTH
                        val adjustmentButtonWidth = 35.0
                        val speedButtonSpacing = 5.0
                        val valueWidth = controlWidth - 2 * adjustmentButtonWidth - 2 * speedButtonSpacing
                        val controlX = Constants.SETTINGS_BOX_WIDTH - 2 * Constants.SETTINGS_PADDING_X - Constants.SETTINGS_BUTTON_WIDTH

                        // Decrease button
                        uiContainer {
                            size = Size(adjustmentButtonWidth, UI.BUTTON_HEIGHT)
                            position(controlX, 0)

                            renderButton(
                                adjustmentButtonWidth,
                                textProvider = { "-" },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                if (Constants.SIMULATION_SPEED > Constants.MIN_SIMULATION_SPEED) {
                                    Constants.SIMULATION_SPEED--
                                }
                            }
                        }

                        // Current speed
                        renderButton(
                            valueWidth,
                            textProvider = { "${Constants.SIMULATION_SPEED}x" },
                            alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                        ).position(
                            controlX + adjustmentButtonWidth + speedButtonSpacing,
                            0
                        )

                        // Increase button
                        uiContainer {
                            size = Size(adjustmentButtonWidth, UI.BUTTON_HEIGHT)
                            position(controlX + controlWidth - adjustmentButtonWidth, 0)

                            renderButton(
                                adjustmentButtonWidth,
                                textProvider = { "+" },
                                alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                            )

                            uiButton {
                                size = parent!!.size
                                if (UI.HIDE_BUTTONS) {
                                    this.alpha = 0.0
                                }
                            }.clicked {
                                if (Constants.SIMULATION_SPEED < Constants.MAX_SIMULATION_SPEED) {
                                    Constants.SIMULATION_SPEED++
                                }
                            }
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
                renderButton(
                    textProvider = { Strings.backToLevel },
                    alphaVal = if(currentColorMode == ColorMode.DARK) 1.0 else UI.BUTTON_ALPHA
                )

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
