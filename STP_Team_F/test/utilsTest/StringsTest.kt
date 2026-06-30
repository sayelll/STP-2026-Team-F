package utilsTest

import utils.AppLanguage
import utils.Strings
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StringsTest {

    private var savedLanguage = Strings.currentLanguage

    @BeforeTest
    fun saveLanguage() {
        savedLanguage = Strings.currentLanguage
    }

    @AfterTest
    fun restoreLanguage() {
        Strings.currentLanguage = savedLanguage
    }

    // ── levelLabel ────────────────────────────────────────────────────────────

    @Test
    fun levelLabelGermanPrefixWithIndexPlusOne() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("Level 1", Strings.levelLabel(0))
        assertEquals("Level 3", Strings.levelLabel(2))
    }

    @Test
    fun levelLabelEnglishPrefixWithIndexPlusOne() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Level 1", Strings.levelLabel(0))
        assertEquals("Level 5", Strings.levelLabel(4))
    }

    // ── levelDescription ──────────────────────────────────────────────────────

    @Test
    fun levelDescriptionGermanReturnsKnownKey() {
        Strings.currentLanguage = AppLanguage.GERMAN
        val desc = Strings.levelDescription(0, "fallback")
        assertTrue(desc.isNotEmpty())
        assertEquals("fallback", Strings.levelDescription(99, "fallback"))
    }

    @Test
    fun levelDescriptionEnglishReturnsKnownKey() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        val desc = Strings.levelDescription(0, "fallback")
        assertTrue(desc.isNotEmpty())
        assertEquals("fallback", Strings.levelDescription(99, "fallback"))
    }

    // ── formatSavedAt ─────────────────────────────────────────────────────────

    @Test
    fun formatSavedAtNullReturnsUnknownSavedDate() {
        assertEquals(Strings.unknownSavedDate, Strings.formatSavedAt(null))
    }

    @Test
    fun formatSavedAtBlankReturnsUnknownSavedDate() {
        assertEquals(Strings.unknownSavedDate, Strings.formatSavedAt(""))
        assertEquals(Strings.unknownSavedDate, Strings.formatSavedAt("   "))
    }

    @Test
    fun formatSavedAtUnparsableReturnsRawValue() {
        val raw = "not-a-date"
        assertEquals(raw, Strings.formatSavedAt(raw))
    }

    @Test
    fun formatSavedAtIsoDateTimeFormatsToLocale() {
        Strings.currentLanguage = AppLanguage.GERMAN
        val result = Strings.formatSavedAt("2024-06-15T14:30:00")
        assertTrue(result.contains("2024"), "Expected year in formatted output: $result")
    }

    @Test
    fun formatSavedAtIsoDateTimeEnglishFormats() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        val result = Strings.formatSavedAt("2024-06-15T14:30:00")
        assertTrue(result.contains("2024"), "Expected year in formatted output: $result")
    }

    // ── booleanLabel ──────────────────────────────────────────────────────────

    @Test
    fun booleanLabelTrueReturnsYesGerman() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals(Strings.yes, Strings.booleanLabel(true))
    }

    @Test
    fun booleanLabelFalseReturnsNoGerman() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals(Strings.no, Strings.booleanLabel(false))
    }

    @Test
    fun booleanLabelTrueReturnsYesEnglish() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Yes", Strings.booleanLabel(true))
    }

    @Test
    fun booleanLabelFalseReturnsNoEnglish() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("No", Strings.booleanLabel(false))
    }

    // ── English string properties ─────────────────────────────────────────────

    @Test
    fun englishStringsReturnEnglishValues() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Connect to the Server?", Strings.establishConnection)
        assertEquals("Connect", Strings.connect)
        assertEquals("Play offline", Strings.playOffline)
        assertEquals("Simulation Successful!", Strings.simulationSuccessful)
        assertEquals("Simulation Failed :(", Strings.simulationFailed)
        assertEquals("Start Simulation", Strings.startSimulation)
        assertEquals("Save", Strings.save)
        assertEquals("Back to Simulation", Strings.backToSimulation)
        assertEquals("Dark Mode", Strings.darkMode)
    }

    @Test
    fun englishServerConnectionStrings() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Connection lost", Strings.serverConnectionLostTitle)
        assertEquals("Reconnect", Strings.serverConnectionReconnect)
        assertEquals("New connection", Strings.serverConnectionNewConnection)
        assertEquals("Continue offline", Strings.serverConnectionContinueOffline)
        assertEquals("Reconnect failed.", Strings.serverConnectionReconnectFailed)
        assertEquals("New connection failed.", Strings.serverConnectionNewConnectionFailed)
    }

    @Test
    fun englishRoadViewStrings() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Static Detection", Strings.startStaticDetection)
        assertEquals("Camera Detection", Strings.startCameraDetection)
        assertEquals("Source is not connected to the road", Strings.roadViewUnconnectedSource)
        assertEquals("Sink is not connected to the road", Strings.roadViewUnconnectedSink)
        assertEquals("Road is open", Strings.roadViewOpenRoad)
        assertEquals("Source is positioned incorrectly", Strings.roadViewInvalidSourcePosition)
        assertEquals("Sink is positioned incorrectly", Strings.roadViewInvalidSinkPosition)
    }

    @Test
    fun englishSourceConfigStrings() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Acceleration", Strings.sourceConfigAcceleration)
        assertEquals("Maximum speed", Strings.sourceConfigMaxSpeed)
        assertEquals("Starting speed", Strings.sourceConfigStartSpeed)
        assertEquals("Spawn interval", Strings.sourceConfigSpawnInterval)
        assertEquals("sec.", Strings.sourceConfigSecondsUnit)
    }

    @Test
    fun englishSettingsStrings() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Colorblind mode", Strings.colorBlindMode)
        assertEquals("Weather", Strings.weather)
        assertEquals("Sun", Strings.weatherSun)
        assertEquals("Rain", Strings.weatherRain)
        assertEquals("Snow", Strings.weatherSnow)
        assertEquals("Simulation speed", Strings.simulationSpeed)
        assertEquals("Camera-Detection", Strings.cameraDetectionSpeed)
        assertEquals("ChArUco calibration", Strings.charucoCalibration)
        assertEquals("Connection setup", Strings.connectionSetup)
        assertEquals("Table is already occupied", Strings.tableOccupiedError)
        assertEquals("Close", Strings.close)
        assertEquals("Enable", Strings.enable)
        assertEquals("Disable", Strings.disable)
    }

    @Test
    fun englishNavigationStrings() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Back to Level", Strings.backToLevel)
        assertEquals("To Saved Levels", Strings.backToSavedLevels)
        assertEquals("Back to Overview", Strings.backToOverview)
        assertEquals("Previous Page", Strings.previousPage)
        assertEquals("Next Page", Strings.nextPage)
        assertEquals("Saved Levels", Strings.savedLevels)
    }

    @Test
    fun englishResultStrings() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Vehicles spawned:", Strings.vehiclesSpawned)
        assertEquals("Total vehicles:", Strings.totalVehicles)
        assertEquals("Arrived vehicles:", Strings.arrivedVehicles)
        assertEquals("Avg. speed:", Strings.averageSpeed)
        assertEquals("Simulation duration:", Strings.simulationDuration)
        assertEquals("seconds", Strings.seconds)
        assertEquals("Congestion:", Strings.congestion)
        assertEquals("Deadlock:", Strings.deadlock)
        assertEquals("Error:", Strings.error)
        assertEquals("Source blocked", Strings.sourceBlocked)
        assertEquals("Unknown error", Strings.unknownError)
    }

    @Test
    fun englishLevelSavedStrings() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertTrue(Strings.savedLevelNotificationRow1.isNotEmpty())
        assertTrue(Strings.savedLevelNotificationRow2.isNotEmpty())
        assertTrue(Strings.savedLevelNotificationRow3.isNotEmpty())
        assertEquals("Unknown save date", Strings.unknownSavedDate)
    }

    @Test
    fun englishCharucoCalibrationStrings() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Calibrate", Strings.openCharucoCalibration)
        assertEquals("Capture frame", Strings.runCharucoCalibration)
        assertEquals("Calibration saved", Strings.charucoCalibrationReady)
        assertEquals("Calibration failed", Strings.charucoCalibrationFailed)
    }

    // ── Previously-untested English properties ────────────────────────────────

    @Test
    fun englishMiscStringsAreNonEmpty() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertTrue(Strings.serverConnectionLostMessage.isNotEmpty())
        assertTrue(Strings.roadDetectionRunning.isNotEmpty())
        assertTrue(Strings.noRoadNetworkLoaded.isNotEmpty())
        assertTrue(Strings.unreachableEndpoints.isNotEmpty())
        assertTrue(Strings.simulationAlreadyRunning.isNotEmpty())
    }

    // ── German string variants ────────────────────────────────────────────────

    @Test
    fun germanStringsReturnGermanValues() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("Verbindung zum Server aufbauen?", Strings.establishConnection)
        assertEquals("Verbinden", Strings.connect)
        assertEquals("Offline spielen", Strings.playOffline)
        assertEquals("Starte Simulation", Strings.startSimulation)
        assertEquals("Speichern", Strings.save)
        assertEquals("Zurück zur Simulation", Strings.backToSimulation)
        assertEquals("Dunkler Modus", Strings.darkMode)
    }

    @Test
    fun germanServerConnectionStrings() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("Verbindung verloren", Strings.serverConnectionLostTitle)
        assertTrue(Strings.serverConnectionLostMessage.isNotEmpty())
        assertEquals("Erneut verbinden", Strings.serverConnectionReconnect)
        assertEquals("Neue Verbindung", Strings.serverConnectionNewConnection)
        assertEquals("Offline fortfahren", Strings.serverConnectionContinueOffline)
        assertEquals("Erneutes Verbinden fehlgeschlagen.", Strings.serverConnectionReconnectFailed)
        assertEquals("Neue Verbindung fehlgeschlagen.", Strings.serverConnectionNewConnectionFailed)
    }

    @Test
    fun germanRoadViewStrings() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertTrue(Strings.roadDetectionRunning.isNotEmpty())
        assertTrue(Strings.noRoadNetworkLoaded.isNotEmpty())
        assertTrue(Strings.unreachableEndpoints.isNotEmpty())
        assertTrue(Strings.simulationAlreadyRunning.isNotEmpty())
        assertEquals("Quelle ist nicht mit der Straße verbunden", Strings.roadViewUnconnectedSource)
        assertEquals("Senke ist nicht mit der Straße verbunden", Strings.roadViewUnconnectedSink)
        assertEquals("Straße ist offen", Strings.roadViewOpenRoad)
    }

    @Test
    fun germanResultStrings() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("Simulation Erfolgreich!", Strings.simulationSuccessful)
        assertEquals("Simulation Fehlgeschlagen :(", Strings.simulationFailed)
        assertTrue(Strings.deadlockExplanation.isNotEmpty())
        assertEquals("Ja", Strings.yes)
        assertEquals("Nein", Strings.no)
        assertEquals("Fehler:", Strings.error)
        assertEquals("Quelle blockiert", Strings.sourceBlocked)
        assertEquals("Unbekannter Fehler", Strings.unknownError)
    }

    @Test
    fun germanSettingsStrings() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("Farbenblind Modus", Strings.colorBlindMode)
        assertEquals("Wetterlage", Strings.weather)
        assertEquals("Sonne", Strings.weatherSun)
        assertEquals("Regen", Strings.weatherRain)
        assertEquals("Schnee", Strings.weatherSnow)
        assertEquals("Simulationsgeschwindigkeit", Strings.simulationSpeed)
        assertEquals("Kamera Erfassung", Strings.cameraDetectionSpeed)
        assertEquals("ChArUco Kalibrierung", Strings.charucoCalibration)
        assertEquals("Verbindungsaufbau", Strings.connectionSetup)
        assertEquals("Tisch ist bereits besetzt", Strings.tableOccupiedError)
        assertEquals("Schließen", Strings.close)
        assertEquals("Anschalten", Strings.enable)
        assertEquals("Ausschalten", Strings.disable)
    }

    @Test
    fun germanNavigationStrings() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("Zurück zum Level", Strings.backToLevel)
        assertEquals("Gespeicherte Level", Strings.backToSavedLevels)
        assertEquals("Zur Übersicht", Strings.backToOverview)
        assertEquals("Vorherige Seite", Strings.previousPage)
        assertEquals("Nächste Seite", Strings.nextPage)
        assertEquals("Gespeicherte Level", Strings.savedLevels)
    }

    @Test
    fun germanSourceConfigStrings() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("Beschleunigung", Strings.sourceConfigAcceleration)
        assertEquals("Höchstgeschwindigkeit", Strings.sourceConfigMaxSpeed)
        assertEquals("Startgeschwindigkeit", Strings.sourceConfigStartSpeed)
        assertEquals("Zeitlicher Abstand", Strings.sourceConfigSpawnInterval)
        assertEquals("sek.", Strings.sourceConfigSecondsUnit)
    }

    @Test
    fun germanLevelSavedStrings() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertTrue(Strings.savedLevelNotificationRow1.isNotEmpty())
        assertTrue(Strings.savedLevelNotificationRow2.isNotEmpty())
        assertTrue(Strings.savedLevelNotificationRow3.isNotEmpty())
        assertEquals("Unbekanntes Speicherdatum", Strings.unknownSavedDate)
    }

    @Test
    fun germanCharucoCalibrationStrings() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("Kalibrieren", Strings.openCharucoCalibration)
        assertEquals("Rahmen erfassen", Strings.runCharucoCalibration)
        assertEquals("Kalibrierung gespeichert", Strings.charucoCalibrationReady)
        assertEquals("Kalibrierung fehlgeschlagen", Strings.charucoCalibrationFailed)
    }
}
