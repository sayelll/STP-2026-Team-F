import korlibs.math.geom.*
import kotlin.test.*

class VehicleMovementTest {


    // checks conversion of real meters to pixels
    @Test
    fun `test scale conversion`() {
        val px = ScaleMapper.toPixels(1.0)
        assertEquals(20.0, px, 0.001)
    }

    // verifies, if spawn method is initializing the vehicle correct
    @Test
    fun `test vehicle spawn initialization`() {
        val controller = VehicleMovementController()
        val path = listOf(Point(0, 0), Point(100, 0))
        val vehicle = controller.spawnVehicle(1, Point(0, 0), path, 2.0)

        assertEquals(1, vehicle.id)
        assertEquals(Point(0, 0), vehicle.currentPoint)
        assertEquals(path, vehicle.path)
    }


    @Test
    fun `test simple linear movement`() {
        val controller = VehicleMovementController()
        val path = listOf(Point(0, 0), Point(100, 0))
        val vehicle = controller.spawnVehicle(1, Point(0, 0), path, 1.0) // 1.0 m/s = 20 px/s

        controller.update(vehicle, 1.0)

        assertEquals(20.0, vehicle.currentPoint.x, 0.001)
        assertEquals(0.0, vehicle.currentPoint.y, 0.001)
    }
}
