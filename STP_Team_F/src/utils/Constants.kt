package utils

import korlibs.image.color.Colors
import service.LevelJsonStore
import org.bytedeco.opencv.opencv_core.Scalar

object Constants {

    // routing penalties and deadlock detection
    const val OCCUPIED_EDGE_WEIGHT = 9999.0
    const val DEADLOCK_THRESHOLD_SECONDS = 5.0
    const val MIN_PROGRESS_PER_SECOND = 0.5

    // Default VehicleType values
        // Car
    const val DEFAULT_CAR_LENGTH = 4.0
    const val DEFAULT_CAR_MAX_SPEED = 130.0
    const val DEFAULT_CAR_MAX_ACCELERATION = 15.0
    const val DEFAULT_CAR_STARTING_SPEED = 70.0
    const val DEFAULT_CAR_FREQUENCY = 1.0

        // Bike
    const val DEFAULT_BIKE_LENGTH = 2.0
    const val DEFAULT_BIKE_MAX_SPEED = 110.0
    const val DEFAULT_BIKE_MAX_ACCELERATION = 30.0
    const val DEFAULT_BIKE_STARTING_SPEED = 80.0
    const val DEFAULT_BIKE_FREQUENCY = 1.0

        // Truck
    const val DEFAULT_TRUCK_LENGTH = 8.0
    const val DEFAULT_TRUCK_MAX_SPEED = 80.0
    const val DEFAULT_TRUCK_MAX_ACCELERATION = 8.0
    const val DEFAULT_TRUCK_STARTING_SPEED = 50.0
    const val DEFAULT_TRUCK_FREQUENCY = 1.0


    // vehicle following distances and tolerances
    const val MIN_FOLLOWING_DISTANCE_IN_METERS = 2.0
    const val POSITION_TOLERANCE_IN_METERS = 0.01

    // intersection approach and queuing distances
    const val INTERSECTION_APPROACH_DISTANCE_IN_METERS = 8.0
    const val INTERSECTION_STOP_DISTANCE_IN_METERS = 7.5
    const val INTERSECTION_EXIT_DISTANCE_IN_METERS = 4.0
    const val INTERSECTION_BRAKING_BUFFER_IN_METERS = 20.0

    // debug option
    const val DEBUG_SIMULATION = false

    // simulation timing
    const val MIN_SIMULATION_SPEED = 1
    const val MAX_SIMULATION_SPEED = 10
    var SIMULATION_SPEED = MIN_SIMULATION_SPEED
    const val SIMULATION_STEP_SECONDS = 1.0 / 60.0

    // braking deceleration and physics
    const val GRAVITY = 9.81
    const val CAR_BRAKING_DECELERATION = 9.0
    const val MOTORCYCLE_BRAKING_DECELERATION = 8.0
    const val TRUCK_BRAKING_DECELERATION = 6.5

    // Bundled playable levels are read from packaged resources; saved levels live in the user's home directory.
    val playableLevels: LevelJsonStore = LevelJsonStore.bundled("levels/playableLevels.json")
    var savedLevels: LevelJsonStore = LevelJsonStore.userDataStore()

    // default image used when no road-detection input is supplied
    const val ROAD_DETECTION_DEFAULT_IMAGE_PATH = "resources/roadExamples/road_with_curves.png"

    // Index of the camera OpenCV should open. 0 usually selects the default webcam;
    // with multiple connected cameras, 1, 2, ... can select another camera.
    const val ROAD_DETECTION_CAMERA_INDEX = 0

    // Number of initial camera frames to discard after opening the camera.
    // This stabilizes exposure, autofocus and white balance before detection.
    const val ROAD_DETECTION_CAMERA_WARMUP_FRAMES = 0

    const val ROAD_DETECTION_CAMERA_WIDTH = 640.0
    const val ROAD_DETECTION_CAMERA_HEIGHT = 480.0

    // real table size in centimeters; used to convert detected pixels into graph coordinates
    const val ROAD_DETECTION_TABLE_WIDTH_CM = 90.0
    const val ROAD_DETECTION_TABLE_HEIGHT_CM = 50.0

    // table extraction thresholds; ratios are relative to the source image size
    const val ROAD_DETECTION_MIN_TABLE_PART_AREA_RATIO = 0.01
    const val ROAD_DETECTION_TABLE_PADDING_RATIO = 0.01
    const val ROAD_DETECTION_TABLE_BLUR_KERNEL_SIZE = 5
    const val ROAD_DETECTION_TABLE_THRESHOLD = 170.0
    const val ROAD_DETECTION_BINARY_MAX_VALUE = 255.0
    const val ROAD_DETECTION_TABLE_CLOSE_KERNEL_SIZE = 3

    // debug drawing sizes for OpenCV visualization images
    const val ROAD_DETECTION_DEBUG_LINE_THICKNESS = 3
    const val ROAD_DETECTION_DEBUG_LINE_TYPE = 8

    // HSV color ranges for extracting road masks by elevation level
    val ROAD_DETECTION_RED_HSV_LOW_RANGE = Scalar(0.0, 80.0, 80.0, 0.0)
    val ROAD_DETECTION_RED_HSV_LOW_RANGE_MAX = Scalar(10.0, 255.0, 255.0, 0.0)
    val ROAD_DETECTION_RED_HSV_HIGH_RANGE = Scalar(170.0, 80.0, 80.0, 0.0)
    val ROAD_DETECTION_RED_HSV_HIGH_RANGE_MAX = Scalar(180.0, 255.0, 255.0, 0.0)
    val ROAD_DETECTION_GREEN_HSV_RANGE = Scalar(35.0, 70.0, 70.0, 0.0)
    val ROAD_DETECTION_GREEN_HSV_RANGE_MAX = Scalar(85.0, 255.0, 255.0, 0.0)
    val ROAD_DETECTION_BLUE_HSV_RANGE = Scalar(95.0, 100.0, 80.0, 0.0)
    val ROAD_DETECTION_BLUE_HSV_RANGE_MAX = Scalar(125.0, 255.0, 255.0, 0.0)

    // mask cleanup settings; values scale with the selected resolution factor where needed
    const val ROAD_DETECTION_BLUE_ELEVATION = 2
    const val ROAD_DETECTION_BLUE_NOISE_KERNEL_SIZE = 3
    const val ROAD_DETECTION_MASK_CLOSE_BASE_KERNEL_SIZE = 11
    const val ROAD_DETECTION_MIN_COMPONENT_AREA_DEFAULT = 40.0
    const val ROAD_DETECTION_MIN_COMPONENT_AREA_BLUE = 80.0

    // contour and simplification thresholds in pixels/centimeters
    const val ROAD_DETECTION_MIN_CONTOUR_ROWS = 20
    const val ROAD_DETECTION_LOOP_APPROX_EPSILON = 5.0
    const val ROAD_DETECTION_SEGMENT_SIMPLIFICATION_EPSILON_CM = 0.05
    const val ROAD_DETECTION_GRAPH_POINT_MERGE_TOLERANCE_CM = 1.0

    // gap bridging between broken same-level road segments
    const val ROAD_DETECTION_MAX_GAP_DISTANCE_CM = 3.0
    const val ROAD_DETECTION_MAX_FORWARD_ANGLE_DEGREES = 60.0
    const val ROAD_DETECTION_MAX_DIRECTION_MISMATCH_DEGREES = 45.0

    // transition bridging between neighboring elevation levels
    const val ROAD_DETECTION_MAX_ELEVATION_TRANSITION_DISTANCE_CM = 3.0
    const val ROAD_DETECTION_MAX_ELEVATION_TRANSITION_FORWARD_ANGLE_DEGREES = 75.0
    const val ROAD_DETECTION_MAX_ELEVATION_TRANSITION_DIRECTION_MISMATCH_DEGREES = 90.0

    // current road-detection resolution multiplier
    const val ROAD_DETECTION_RESOLUTION_FACTOR = 1.0

    // road rendering sizes in screen pixels
    const val ROAD_RENDERER_STROKE_WIDTH = 7.0
    const val ROAD_RENDERER_ENDPOINT_LENGTH = 40.0
    const val ROAD_RENDERER_NEAREST_ROAD_SEARCH_RADIUS = 30.0
    const val ROAD_RENDERER_ENDPOINT_TRIM = 4.0
    const val ROAD_RENDERER_GRAPH_PADDING = 10.0

    // road colors for normal and colorblind display modes
    val ROAD_RENDERER_LEVEL_ZERO_ROAD_COLOR = Colors.BLACK
    val ROAD_RENDERER_LEVEL_ONE_ROAD_COLOR = Colors["#2e6b4f"]
    val ROAD_RENDERER_LEVEL_TWO_ROAD_COLOR = Colors["#2e5f8f"]
    val ROAD_RENDERER_COLORBLIND_LEVEL_ZERO_ROAD_COLOR = Colors["#202020"]
    val ROAD_RENDERER_COLORBLIND_LEVEL_ONE_ROAD_COLOR = Colors["#666666"]
    val ROAD_RENDERER_COLORBLIND_LEVEL_TWO_ROAD_COLOR = Colors["#b0b0b0"]

    // RoadView layout and simulation constants
    const val ROAD_VIEW_EDGE_DISTANCE = 30.0
    const val ROAD_VIEW_EXTENDER_WIDTH = 70.0
    const val ROAD_VIEW_BUTTON_DISTANCE = 80
    const val ROAD_VIEW_SETTINGS_ICON_INSET = 30
    const val ROAD_VIEW_ENDPOINT_ALIGNMENT_SCREEN_DISTANCE = 20.0
    const val ROAD_VIEW_ENDPOINT_ALIGNMENT_MAX_ANGLE_DEGREES = 45.0
    const val ROAD_VIEW_SIMULATION_PIXELS_PER_METER = 6.79
    const val SIMULATION_GRAPH_UNITS_PER_METER = 0.4

    // SourceConfig layout constants
    const val SOURCE_UI_WINDOW_WIDTH = 700.0
    const val SOURCE_UI_WINDOW_HEIGHT = 180.0
    const val SOURCE_UI_WINDOW_MIN_DIST = 35.0
    const val SOURCE_UI_TEXT_SIZE = 25.0
    const val SOURCE_UI_COLOR_BUTTON_OUTER_RADIUS = 15.0
    const val SOURCE_UI_COLOR_BUTTON_INNER_RADIUS = 13.0
    const val SOURCE_UI_COLOR_BUTTON_DISTANCE = SOURCE_UI_COLOR_BUTTON_OUTER_RADIUS * 2 + 20
    const val SOURCE_UI_COLOR_BUTTON_PADDING = SOURCE_UI_COLOR_BUTTON_DISTANCE / 4
    const val SOURCE_UI_VERTICAL_BAR_X = 210.0
    const val SOURCE_UI_VERTICAL_BAR_PADDING = 10.0
    const val SOURCE_UI_VERTICAL_BAR_WIDTH = 3.0
    const val SOURCE_UI_COUNTER_X = 80.0
    const val SOURCE_UI_BUTTON_DIST_X = 50.0
    const val SOURCE_UI_BUTTON_ALPHA = 0.8
    const val SOURCE_UI_WINDOW_ALPHA = 0.4
    const val SOURCE_UI_VEHICLE_BUTTON_MINUS_X = 115.0
    const val SOURCE_UI_VEHICLE_BUTTON_PLUS_X = SOURCE_UI_VEHICLE_BUTTON_MINUS_X + SOURCE_UI_BUTTON_DIST_X
    const val SOURCE_UI_PARAMETER_START_X = SOURCE_UI_VERTICAL_BAR_X + 20.0
    const val SOURCE_UI_PARAMETER_Y_PADDING = 34.0
    const val SOURCE_UI_PARAMETER_BUTTON_Y_PADDING = 18.0
    const val SOURCE_UI_PARAMETER_Y_DIST = 40.0
    const val SOURCE_UI_PARAMETER_TEXT_LENGTH = 380.0


    // Settings layout constants
    const val SETTINGS_BOX_WIDTH = 700.0
    const val SETTINGS_BOX_HEIGHT = 500.0
    const val SETTINGS_PADDING_X = 50.0
    const val SETTINGS_PADDING_Y = 25.0
    const val SETTINGS_TEXT_SIZE = 26.0
    const val SETTINGS_LINE_HEIGHT = 4.0
    const val SETTINGS_BUTTON_WIDTH = UI.BUTTON_WIDTH / 2
    const val SETTINGS_BUTTON_DIST = 15.0

    // Friction coefficient named mu to stay consistent with mechanics
    const val WEATHER_SUN = 1.0
    const val WEATHER_RAIN = 0.5
    const val WEATHER_SNOW = 0.2
    var mu = WEATHER_SUN
    var detectionInterval = 5.0
}
