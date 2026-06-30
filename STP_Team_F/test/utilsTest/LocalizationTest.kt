package utilsTest

import utils.AppLanguage
import utils.Strings
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class LocalizationTest {

    private var savedLanguage = Strings.currentLanguage

    @BeforeTest
    fun saveLanguage() {
        savedLanguage = Strings.currentLanguage
    }

    @AfterTest
    fun restoreLanguage() {
        Strings.currentLanguage = savedLanguage
    }

    // ── Language switching ────────────────────────────────────────────────────

    @Test
    fun germanStringsAreLoadedByDefault() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("Verbinden", Strings.connect)
        assertEquals("Offline spielen", Strings.playOffline)
    }

    @Test
    fun englishStringsAreLoadedWhenSwitched() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Connect", Strings.connect)
        assertEquals("Play offline", Strings.playOffline)
    }

    @Test
    fun switchingLanguageChangesAllStrings() {
        Strings.currentLanguage = AppLanguage.GERMAN
        val germanYes = Strings.yes

        Strings.currentLanguage = AppLanguage.ENGLISH
        val englishYes = Strings.yes

        assertNotEquals(germanYes, englishYes)
        assertEquals("Ja", germanYes)
        assertEquals("Yes", englishYes)
    }

    // ── booleanLabel ─────────────────────────────────────────────────────────

    @Test
    fun booleanLabelTrueReturnsYes() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Yes", Strings.booleanLabel(true))
    }

    @Test
    fun booleanLabelFalseReturnsNo() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("No", Strings.booleanLabel(false))
    }

    @Test
    fun booleanLabelHonorsLanguage() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("Ja", Strings.booleanLabel(true))
        assertEquals("Nein", Strings.booleanLabel(false))
    }

    // ── levelLabel ───────────────────────────────────────────────────────────

    @Test
    fun levelLabelGermanPrefix() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("Level 1", Strings.levelLabel(0))
        assertEquals("Level 5", Strings.levelLabel(4))
    }

    @Test
    fun levelLabelEnglishPrefix() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        assertEquals("Level 1", Strings.levelLabel(0))
        assertEquals("Level 10", Strings.levelLabel(9))
    }

    // ── levelDescription ─────────────────────────────────────────────────────

    @Test
    fun levelDescriptionReturnsKnownDescriptionInGerman() {
        Strings.currentLanguage = AppLanguage.GERMAN
        val desc = Strings.levelDescription(0, "fallback")
        assertNotEquals("fallback", desc)
        assertTrue(desc.isNotBlank())
    }

    @Test
    fun levelDescriptionReturnsFallbackForUnknownId() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals("my-fallback", Strings.levelDescription(999, "my-fallback"))
    }

    @Test
    fun levelDescriptionEnglishLocale() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        val desc = Strings.levelDescription(0, "fallback")
        assertTrue(desc.contains("game") || desc.contains("learn") || desc.lowercase().contains("familiar"))
    }

    // ── formatSavedAt ────────────────────────────────────────────────────────

    @Test
    fun formatSavedAtWithNullReturnsUnknown() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals(Strings.unknownSavedDate, Strings.formatSavedAt(null))
    }

    @Test
    fun formatSavedAtWithBlankReturnsUnknown() {
        Strings.currentLanguage = AppLanguage.GERMAN
        assertEquals(Strings.unknownSavedDate, Strings.formatSavedAt(""))
        assertEquals(Strings.unknownSavedDate, Strings.formatSavedAt("   "))
    }

    @Test
    fun formatSavedAtWithIsoDateTimeGerman() {
        Strings.currentLanguage = AppLanguage.GERMAN
        val result = Strings.formatSavedAt("2024-01-15T10:30:00")
        assertTrue(result.contains("15.01.2024"), "Expected German date format in: $result")
        assertTrue(result.contains("10:30"), "Expected time in: $result")
    }

    @Test
    fun formatSavedAtWithIsoDateTimeEnglish() {
        Strings.currentLanguage = AppLanguage.ENGLISH
        val result = Strings.formatSavedAt("2024-06-20T14:45:00")
        assertTrue(result.contains("06/20/2024"), "Expected English date format in: $result")
        assertTrue(result.contains("14:45"), "Expected time in: $result")
    }

    @Test
    fun formatSavedAtWithUnparsableValueReturnsRaw() {
        Strings.currentLanguage = AppLanguage.GERMAN
        val raw = "not-a-real-date"
        assertEquals(raw, Strings.formatSavedAt(raw))
    }

    // ── String property spot-checks ───────────────────────────────────────────

    @Test
    fun weatherStringsAreDifferentBetweenLanguages() {
        Strings.currentLanguage = AppLanguage.GERMAN
        val germanSun = Strings.weatherSun
        Strings.currentLanguage = AppLanguage.ENGLISH
        val englishSun = Strings.weatherSun
        assertNotEquals(germanSun, englishSun)
    }

    @Test
    fun navigationStringsExistInBothLanguages() {
        for (lang in AppLanguage.entries) {
            Strings.currentLanguage = lang
            assertTrue(Strings.backToOverview.isNotBlank())
            assertTrue(Strings.savedLevels.isNotBlank())
            assertTrue(Strings.save.isNotBlank())
        }
    }
}
