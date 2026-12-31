package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CrashImpact
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.NORMAL_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarValues
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Controls
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerChaser
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RoadCurves
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RoadSurface
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.carOf

/** FINISH: the first over the line wins. LAST_DRIVER: whoever drives the longest. FREE: just driving, without end, ranking or damage. */
enum class RacerMode { FINISH, LAST_DRIVER, FREE }

/** Which car somebody drives, numbers into the lists of the app. */
@Serializable
data class CarLook(val model: Int = 0, val paint: Int = 0)

fun CarLook.toLiveLook() = LiveLook(model = model, paint = paint)

fun LiveLook.toCarLook() = CarLook(model = model, paint = paint)

/** What is kept until the next race: the last car, and for each model the paint that somebody picked for it. */
@Serializable
data class ChosenCars(val model: Int = 0, val paint: Int = 0, val paints: Map<Int, Int> = emptyMap())

/** Where the car somebody drove last is kept. */
object LastCarSlot : GameSaveSlot {
    // Part of the stored key: never change it once shipped
    override val saveKey: String = "racer_car"
    override val daily: Boolean = false
}

const val LAST_CAR_VERSION = 1

/**
 * How the race looks on this device. [chosen] by the player, null: the device finds it out by itself. [recommended]: what it managed so far,
 * null before the first race. [isProposalDeclined]: the player doesn't want to be asked again.
 * [isFromInside]: seen through the eyes of the driver.
 */
@Serializable
data class RacerPicture(val chosen: PictureQuality? = null, val recommended: PictureQuality? = null, val isProposalDeclined: Boolean = false, val isFromInside: Boolean = false)

object RacerPictureSlot : GameSaveSlot {
    // Part of the stored key: never change it once shipped
    override val saveKey: String = "racer_picture"
    override val daily: Boolean = false
}

const val RACER_PICTURE_VERSION = 1

/** As many as there can be drivers. */
const val CAR_PAINTS = 9

/** Which lamps blink. */
enum class BlinkerSide { OFF, LEFT, RIGHT, HAZARD }

/** A traffic jam ahead, meters from the start. */
data class TrafficJam(val from: Double, val to: Double, val isOncoming: Boolean)

/** What the server knows of one driver. All times are the server's, 0: not now. */
data class DriverStatus(
    val userId: String,
    val look: CarLook = CarLook(),
    /** In the points of the own car, full is [CarValues.health]. At 0 the race is over. */
    val health: Int = carOf(look.model).health,
    val blinker: BlinkerSide = BlinkerSide.OFF,
    val boostUntil: Long = 0,
    val protectedUntil: Long = 0,
    val outAt: Long? = null,
    /** By the line that chases the last ones, not by a crash. */
    val isCaught: Boolean = false,
    /** The vehicle of the traffic the destroyed car has become. */
    val wreckId: Int? = null,
    val finishedAt: Long? = null,
    /** Among those who are over the line. */
    val finishPlace: Int? = null,
) {
    val isDriving: Boolean get() = outAt == null && finishedAt == null
}

/** Where a car was at [at], on the server's clock, and what its driver did. [airHeight]: how high above the road or the land it was, in meters, null: not told. */
data class CarReport(val at: Long, val state: CarState, val controls: Controls = Controls(), val airHeight: Double? = null)

/** What the server told about the race. All times are the server's. */
sealed interface RacerEvent {
    /** [id] of the vehicle or of the obstacle, null at the rail. */
    data class Hit(val userId: String, val at: Long, val kind: HitKind, val id: Int?, val strength: Double, val isOut: Boolean) : RacerEvent

    /** Meters per second to add to both cars. [isOut]: the end for the one who was rammed. */
    data class Ram(
        val fromId: String,
        val toId: String,
        val at: Long,
        val sideways: Double,
        val forward: Double,
        val ownSideways: Double,
        val ownForward: Double,
        /** How fast the rammed car starts to turn, positive to the right. 0: it is only pushed. */
        val turning: Double,
        /** It counts in the result, else the cars only touch. */
        val isReal: Boolean,
        val isOut: Boolean,
    ) : RacerEvent

    /** [isOn] false: the button was let go. */
    data class LightHorn(val userId: String, val isOn: Boolean) : RacerEvent

    data class Boost(val userId: String) : RacerEvent

    data class Finished(val userId: String, val at: Long, val place: Int) : RacerEvent

    /** By the line that chases the last ones, that is the end for them. */
    data class Caught(val userId: String, val at: Long) : RacerEvent

    /** Somebody has joined the running free ride. */
    data class Joined(val userId: String) : RacerEvent

    /** Their car is gone. */
    data class Left(val userId: String) : RacerEvent

    /** Off a shortcut. With the new [epoch] of that driver they go on from [report], standing on the road. [isOut]: they don't. */
    data class Fell(val userId: String, val epoch: Int, val report: CarReport, val isOut: Boolean) : RacerEvent

    /** The own car is where the server says, reports with an older [epoch] don't count. */
    data class Corrected(val epoch: Int, val report: CarReport, val protectedUntil: Long? = null) : RacerEvent

    /** The whole state came anew: this phone was away. */
    data object Renewed : RacerEvent
}

/** What stays the same for seconds: enough for everything around the picture of the race. */
data class RacerOverview(
    val startsAt: Long = 0,
    val mode: RacerMode = RacerMode.FINISH,
    /** Meters from the start, null without a line. */
    val finish: Double? = null,
    /** For each direction. */
    val lanes: Int = NORMAL_LANES,
    val impact: CrashImpact = CrashImpact.HARD,
    /** The number that all bends and hills come from. */
    val road: Long = 0,
    val curves: RoadCurves = RoadCurves.NONE,
    /** Whether there is a handbrake to drift with. */
    val hasDrift: Boolean = false,
    /** False: nobody but the drivers is on the road. */
    val hasTraffic: Boolean = true,
    /** Only in [RacerMode.LAST_DRIVER]: whoever this line reaches is out. */
    val chaser: RacerChaser? = null,
    /** Then the race is over for everybody. Null: not known yet. */
    val endsAt: Long? = null,
    /** Empty only when the user came back into a lobby whose match is already over. */
    val drivers: List<DriverStatus> = emptyList(),
    /** Set when the match is over. */
    val end: RacerEnd? = null,
    /** False: the land beside the road is open. */
    val hasRails: Boolean = true,
    /** What the road is made of. */
    val surface: RoadSurface = RoadSurface.ASPHALT,
) {
    /** By user id. Two cars with the same paint would be hard to tell apart, so the later one gets the next free paint. People come before computer players, they chose theirs. */
    val looks: Map<String, CarLook> by lazy {
        val taken = HashSet<Int>()
        drivers.sortedBy { computerNumberOf(it.userId) != null }.associate { driver ->
            val wishes = (0 until CAR_PAINTS).map { (driver.look.paint + it).mod(CAR_PAINTS) }
            val paint = wishes.firstOrNull(taken::add) ?: wishes.first()
            driver.userId to driver.look.copy(paint = paint)
        }
    }

    fun statusOf(userId: String): DriverStatus? = drivers.find { it.userId == userId }
}

/** Brennerautobahn: everybody races on the same road through the traffic and rams the others out of the way. */
data class RacerMatch(
    val overview: RacerOverview = RacerOverview(),
    /** The last one of every driver by user id, only seldom for the own car. */
    val reports: Map<String, CarReport> = emptyMap(),
    /** By their ids, also those everybody has passed. */
    val vehicles: Map<Int, Vehicle> = emptyMap(),
    /** The ids of all hay that somebody has driven into. */
    val burstHay: Set<Int> = emptySet(),
    /** All the server told of, on both sides. */
    val jams: List<TrafficJam> = emptyList(),
    /** Goes up with everything the server changed about the own car. */
    val epoch: Int = 0,
    /** By user id, of the last report the server took. */
    val lastNumbers: Map<String, Int> = emptyMap(),
    val events: RecentEvents<RacerEvent> = RecentEvents(),
) : LiveMatch

/** [millis] null: not over the line. */
data class RacerStanding(
    val userId: String,
    val place: Int,
    val metres: Int,
    val millis: Long?,
    val rams: Int,
    val closePasses: Int,
    val isOut: Boolean,
)

data class RacerEnd(val winnerIds: List<String>, val standings: List<RacerStanding>)
