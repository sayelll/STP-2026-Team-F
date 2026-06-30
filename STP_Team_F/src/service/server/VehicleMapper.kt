package service.server

import org.json.JSONArray
import org.json.JSONObject
import model.Vehicle
import kotlinx.serialization.Serializable
import service.server.VehicleMapper.toNetwork

@Serializable
data class VehicleProperties(
    val name: String,
    val currentSpeed: Double,
    val color: String
)

data class WsMessage(
    val type: String,
    val fieldId: String? = null,
    val transitionNodeId: String? = null,
    val fromFieldId: String? = null,
    val toFieldId: String? = null,
    val level: Int? = null,
    val vehicleProperties: Map<String, Any>? = null,
    val sourceNodeId: String? = null,
    val message: String? = null
)

fun FieldCoordinate.toServer(fieldWidth: Int, fieldHeight: Int): Map<String, Int> {
    val px = (x * fieldWidth).toInt()
    val py = ((1.0 - y) * fieldHeight).toInt()

    return mapOf(
        "x" to px,
        "y" to py
    )
}

private fun rgbaToColor(r: Int, g: Int, b: Int, a: Int): String {

    return when {
        r > 200 && g < 50 && b < 50 -> "red"
        g > 200 && r < 50 && b < 50 -> "green"
        b > 200 && r < 50 && g < 50 -> "blue"
        r > 200 && g > 200 -> "yellow"

        else -> throw IllegalArgumentException("Unknown RGBA color ($r,$g,$b,$a)")
    }
}

private fun colorToRgba(color: String): IntArray {

    return when (color) {
        "red" -> intArrayOf(255, 0, 0, 255)
        "green" -> intArrayOf(0, 255, 0, 255)
        "blue" -> intArrayOf(0, 0, 255, 255)
        "yellow" -> intArrayOf(255, 255, 0, 255)
        else -> intArrayOf(0, 0, 0, 0)
    }
}
object VehicleMapper {

    fun Vehicle.toNetwork(): Map<String, Any> {
        return mapOf(
            "currentSpeed" to getCurrentSpeed(),
            "color" to colorToRgba(getColor()),
            "vehicleType" to mapOf(
                "name" to getType().getName()
            )
        )
    }


}
/**
 * Parses a JSON object into a VehicleJSON instance.
 *
 * Input:
 * - json: JSONObject containing vehicle data
 *   Required fields:
 *   - "color": JSONArray [r, g, b, a] representing RGBA values
 *   - "vehicleType": String ("car", "motorcycle", "truck")
 *   - "currentSpeed": Double representing the vehicle's current speed
 *
 * Output:
 * - VehicleJSON instance constructed from the parsed JSON data
 */
object WsActions{
    fun vehicleDeparture(
        transitionNodeId: String,
        fromFieldId: String,
        toFieldId: String,
        vehicle: Vehicle
    ): WsMessage =
        WsMessage(
            type = "VEHICLE_DEPARTURE",
            transitionNodeId = transitionNodeId,
            fromFieldId = fromFieldId,
            toFieldId = toFieldId,
            level = 0,
            vehicleProperties = vehicle.toNetwork()
        )
}
