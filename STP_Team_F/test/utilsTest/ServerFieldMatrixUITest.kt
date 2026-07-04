package utilsTest

import korlibs.image.color.Colors
import kotlinx.serialization.json.JsonElement
import service.server.FieldCoordinate
import service.server.ServerField
import utils.serverFieldMatrixCellColor
import kotlin.test.Test
import kotlin.test.assertEquals

class ServerFieldMatrixUITest {
    private fun field(
        id: String,
        active: Boolean = false
    ) = ServerField(
        fieldId = id,
        active = active,
        coordinate = FieldCoordinate(0, 0),
        parentWorldId = "world-1",
        fieldQuellen = emptyList<JsonElement>(),
        fieldTransitions = emptyList()
    )

    @Test
    fun connectedFieldIsYellowEvenWhenServerMarksItActive() {
        assertEquals(
            Colors.YELLOW,
            serverFieldMatrixCellColor(
                field = field("field-0-0", active = true),
                selectedFieldId = null,
                connectedFieldId = "field-0-0"
            )
        )
    }

    @Test
    fun localSelectionIsGreenAndForeignActiveFieldIsRed() {
        assertEquals(
            Colors.GREEN,
            serverFieldMatrixCellColor(
                field = field("field-0-1"),
                selectedFieldId = "field-0-1",
                connectedFieldId = "field-0-0"
            )
        )
        assertEquals(
            Colors.RED,
            serverFieldMatrixCellColor(
                field = field("field-1-0", active = true),
                selectedFieldId = "field-0-1",
                connectedFieldId = "field-0-0"
            )
        )
    }
}
