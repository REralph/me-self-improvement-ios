package com.example.a2.vitality

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// The companion on the Vitality card as a MINI ANIMATED CHARACTER (2026-12-01). The pose library itself is not in the public repository (without it the card shows the drawn avatar); each pose is saved as a short
// looping clip — the POSES — on a sprite sheet. A LOOK is a clip dressed for a feeling (colour drained, tinted blue or red, tipped over, with a bead of sweat, zzz, steam ...), and each SITUATION the card can be in
// (one of the six moods, asleep, a gym day, angry from bad habits, the score just went up or down) lists the looks it plays, one after the other. All of it is data (manifest.json beside the sheets), so a pose can be
// swapped or a feeling added without touching the code; this file is the plain Kotlin that reads it and works out which frame of which clip is on show at a moment. The drawing is in PoseAvatar.kt. The file is the
// same on the phone and the desktop apart from the package line; a test compares them.

/** How a clip repeats: round and round, forwards and then backwards (no jump at the end), or once through. */
enum class PoseLoop { LOOP, PINGPONG, ONCE }

/** One saved animation: [frames] pictures of [sheet] (left to right, top to bottom), [fps] a second; [still] is the picture that stands for it. */
@Serializable
data class PoseClip(
    val id: String,
    val label: String,
    val sheet: String,
    val frames: Int,
    val fps: Float = 10f,
    val still: Int = 0,
    val loop: PoseLoop = PoseLoop.LOOP,
    val from: String = "",
)

/**
 * One feeling: a clip with how it is dressed. [saturation] 1 is the colours as they are, 0 grey; [tint] (a "#RRGGBB") is mixed in by [tintAmount]; [brightness], [alpha]; [tilt] tips him over (84 lies him down);
 * [sway] rocks him side to side and [bob] up and down; [shiver] makes him tremble; [speed] plays the clip faster or slower; [overlays] are the little extras drawn with him (zzz, sweat, dizzy, hearts, steam).
 * [motion] names the slow way he moves while he holds it (see [motionAt]) — the poses themselves are nearly still pictures, so this is what brings them to life.
 */
@Serializable
data class PoseLook(
    val id: String,
    val label: String,
    val clip: String,
    val saturation: Float = 1f,
    val tint: String = "#FFFFFF",
    val tintAmount: Float = 0f,
    val brightness: Float = 1f,
    val alpha: Float = 1f,
    val tilt: Float = 0f,
    val sway: Float = 0f,
    val bob: Float = 0f,
    val shiver: Boolean = false,
    val speed: Float = 1f,
    val overlays: List<String> = emptyList(),
    val motion: String = "",
)

/** The whole saved library: the size of one picture and the sheets' columns, the clips, the looks, and which looks each situation plays. */
@Serializable
data class PoseManifest(
    val frame: Int,
    val cols: Int,
    val clips: List<PoseClip>,
    val looks: List<PoseLook>,
    val situations: Map<String, List<String>>,
)

private val poseJson = Json { ignoreUnknownKeys = true }

/** The library as saved in manifest.json, or null when the text is not one. */
fun parsePoseManifest(text: String): PoseManifest? = runCatching { poseJson.decodeFromString<PoseManifest>(text) }.getOrNull()

fun PoseManifest.clip(id: String): PoseClip? = clips.firstOrNull { it.id == id }

fun PoseManifest.look(id: String): PoseLook? = looks.firstOrNull { it.id == id }

/** The looks a situation plays, in order (the ones whose clip is not saved are left out). */
fun PoseManifest.playlist(situation: String): List<PoseLook> = situations[situation].orEmpty().mapNotNull { look(it) }.filter { clip(it.clip) != null }

/** From this many bad habits (in the last week) he is angry whatever his mood. */
const val ANGRY_DAMAGE = 3

/** The situation the companion is in when nothing has just happened: asleep (nothing recorded yet), charged by the gym, angry about the bad habits, or the mood he is in. */
fun poseSituation(band: VitalityBand?, charged: Boolean, damage: Int): String = when {
    band == null -> "ASLEEP"
    charged -> "GYM"
    damage >= ANGRY_DAMAGE -> "ANGRY"
    else -> band.name
}

/** The pose of his small portraits, and of the card when no word is being said: standing easy. */
const val STEADY_CLIP = "calm"

/** How much of his colour and brightness each mood leaves him (saturation to brightness): a little greyer and dimmer the lower it is. */
private fun moodLight(band: VitalityBand?): Pair<Float, Float> = when (band) {
    null -> 0.55f to 0.82f
    VitalityBand.RADIANT, VitalityBand.STRONG, VitalityBand.STEADY -> 1f to 1f
    VitalityBand.RUN_DOWN -> 0.82f to 0.96f
    VitalityBand.DRAINED -> 0.66f to 0.92f
    VitalityBand.OUT_COLD -> 0.52f to 0.86f
}

/** One picture of him acting [lookId], [timeMs] into it (null: its still picture), no more colourful than his mood allows, with the Zs while he is asleep. */
private fun PoseManifest.actFrame(lookId: String, band: VitalityBand?, timeMs: Long?): PoseFrame? {
    val look = look(lookId) ?: return null
    val clip = clip(look.clip) ?: return null
    val (saturation, brightness) = moodLight(band)
    val worn = look.copy(
        id = look.id + "-" + (band?.name ?: "ASLEEP"),
        saturation = min(look.saturation, saturation),
        brightness = min(look.brightness, brightness),
        overlays = if (band == null && "zzz" !in look.overlays) look.overlays + "zzz" else look.overlays,
    )
    val index = if (timeMs == null) clip.still.coerceIn(0, max(clip.frames - 1, 0)) else clip.indexAt((max(timeMs, 0L) / worn.stepMs(clip)).toLong())
    return PoseFrame(worn, clip, index)
}

/**
 * Him acting out the word being said (2026-12-09: "it should be representing that emotion"): the look [lookId], [timeMs] since he took it (null: standing still), and while it is still coming in, the one before it
 * ([beforeId], held where it had got to, [beforeMs]) under it, [blend] (0 to 1) saying how far in the new one is. Null when that look or its clip is not saved.
 */
fun PoseManifest.actShot(lookId: String, band: VitalityBand?, timeMs: Long?, beforeId: String? = null, beforeMs: Long = 0L, blend: Float = 1f): PoseShot? {
    val now = actFrame(lookId, band, timeMs) ?: return null
    val last = if (blend < 1f) beforeId?.let { actFrame(it, band, beforeMs) } else null
    return if (last == null) PoseShot(now) else PoseShot(now, last, blend.coerceIn(0f, 1f))
}

/**
 * Him standing easy: [STEADY_CLIP] at [timeMs] — nothing but its own small movements — a little greyer and dimmer the lower his mood, and with the Zs when he is asleep. Null when that clip is not saved.
 */
fun PoseManifest.steadyShot(band: VitalityBand?, timeMs: Long): PoseShot? {
    val clip = clip(STEADY_CLIP) ?: return null
    val (saturation, brightness) = moodLight(band)
    val look = PoseLook(
        id = "steady-" + (band?.name ?: "ASLEEP"),
        label = clip.label,
        clip = clip.id,
        saturation = saturation,
        brightness = brightness,
        overlays = if (band == null) listOf("zzz") else emptyList(),
    )
    return PoseShot(PoseFrame(look, clip, clip.indexAt((timeMs / look.stepMs(clip)).toLong())))
}

/** How dark the rain cloud over him is for [damage] bad habits: 0 none, up to 4 (a storm). */
fun cloudLevel(damage: Int): Int = damage.coerceIn(0, 4)

/** A "#RRGGBB" as 0xFFRRGGBB (white when it is not one). */
fun hexRgb(text: String): Int = runCatching { 0xFF000000.toInt() or text.removePrefix("#").toInt(16) }.getOrDefault(0xFFFFFFFF.toInt())

/** One picture on show: frame [index] of [clip], dressed as [look]. */
data class PoseFrame(val look: PoseLook, val clip: PoseClip, val index: Int)

/** What is on show at one moment: [now], and — while the next look is fading in over the last one — [before] with how far in [now] has got ([blend], 0 to 1). */
data class PoseShot(val now: PoseFrame, val before: PoseFrame? = null, val blend: Float = 1f)

/** How many steps of the clip one run of it takes: a LOOP or ONCE is all its pictures; a PINGPONG goes there and back (the end pictures only once). */
fun PoseClip.stepsPerRun(): Int = when (loop) {
    PoseLoop.PINGPONG -> max(2 * (frames - 1), 1)
    else -> max(frames, 1)
}

/** The picture of the clip on step [step] (counted from the start; 10 a second at the usual speed). */
fun PoseClip.indexAt(step: Long): Int {
    val n = max(frames, 1)
    return when (loop) {
        PoseLoop.LOOP -> (step % n).toInt()
        PoseLoop.ONCE -> min(max(step, 0L), n - 1L).toInt()
        PoseLoop.PINGPONG -> {
            val period = max(2 * (n - 1), 1)
            val k = (step % period).toInt()
            if (k < n) k else period - k
        }
    }
}

/** How long a look plays each time, per picture, in milliseconds. */
fun PoseLook.stepMs(clip: PoseClip): Float = 1000f / (clip.fps * speed).coerceAtLeast(0.5f)

/** How long the next pose takes to come in over the last one on the card, when what he feels changes: slowly. */
const val ACT_FADE_MS = 700L

/** How his picture is moved at one moment: down by [dy] (a fraction of its square; negative is up), stretched by [sx] across and [sy] upwards from its foot, and tipped by [angle] degrees about the foot. */
data class PoseMotion(val dy: Float = 0f, val sx: Float = 1f, val sy: Float = 1f, val angle: Float = 0f)

/** The ways he moves, each one saying how he feels (2026-12-14: "maybe he moves slowly in an animation way that represents the way that the words are saying"), with how long one round takes in milliseconds. */
val POSE_MOTIONS: Map<String, Long> = mapOf(
    "float" to 4200L, "proud" to 6000L, "breathe" to 5000L, "sigh" to 7500L, "droop" to 9000L, "sleep" to 6000L,
    "sway" to 5500L, "stretch" to 8000L, "ponder" to 7000L, "pump" to 3600L, "huff" to 3200L,
)

private fun smooth(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

/** Up over the first [rise] of a round, held until [fall], then back down: nothing at either end. */
private fun held(p: Float, rise: Float, fall: Float): Float = smooth(p / rise) * smooth((1f - p) / (1f - fall))

/** Where [motion] has him [timeMs] in. Every one starts from rest, so a still picture is never moved; a name that is not one of [POSE_MOTIONS] does not move him. */
fun motionAt(motion: String, timeMs: Long): PoseMotion {
    val period = POSE_MOTIONS[motion] ?: return PoseMotion()
    val p = (max(timeMs, 0L) % period).toFloat() / period
    val wave = sin(2f * PI.toFloat() * p) // one way, then the other
    val swell = (1f - cos(2f * PI.toFloat() * p)) / 2f // from nothing up to all of it and back
    val move = when (motion) {
        // Light and bright: rises and settles, drifting a little from side to side.
        "float" -> PoseMotion(dy = -0.035f * swell, sy = 1f + 0.010f * swell, angle = 1.6f * wave)
        // Stands taller, chest out, and holds it.
        "proud" -> held(p, 0.35f, 0.65f).let { PoseMotion(sx = 1f + 0.022f * it, sy = 1f + 0.030f * it) }
        // Easy breaths.
        "breathe" -> PoseMotion(sx = 1f + 0.008f * swell, sy = 1f + 0.022f * swell)
        // A breath in, then a long sigh out with the head tipping, and back.
        "sigh" -> {
            val breathIn = if (p < 0.2f) sin(PI.toFloat() * p / 0.2f) else 0f
            val out = if (p < 0.2f) 0f else held((p - 0.2f) / 0.8f, 0.4f, 0.6f)
            PoseMotion(dy = 0.006f * out, sy = 1f + 0.012f * breathIn - 0.030f * out, angle = 3f * out)
        }
        // Sinks slowly and stays down a while.
        "droop" -> held(p, 0.4f, 0.75f).let { PoseMotion(dy = 0.012f * it, sy = 1f - 0.042f * it, angle = -3.5f * it) }
        // Slow breathing while the head nods off, then catches itself.
        "sleep" -> {
            val nod = if (p < 0.75f) smooth(p / 0.75f) else smooth((1f - p) / 0.25f)
            PoseMotion(sy = 1f + 0.016f * swell, angle = 4.5f * nod)
        }
        // Loose: a slow rock.
        "sway" -> PoseMotion(angle = 3.2f * wave)
        // A long lean one way, then the other.
        "stretch" -> PoseMotion(sy = 1f + 0.020f * wave * wave, angle = 4.5f * wave)
        // Tipping one way and the other while he thinks.
        "ponder" -> PoseMotion(dy = -0.006f * swell, angle = 2.4f * wave)
        // A flex, pushed out and let go.
        "pump" -> (swell * swell).let { PoseMotion(dy = -0.006f * it, sx = 1f + 0.030f * it, sy = 1f + 0.035f * it) }
        // Heavy angry breaths.
        "huff" -> PoseMotion(sx = 1f + 0.015f * swell, sy = 1f + 0.025f * swell)
        else -> PoseMotion()
    }
    return PoseMotion(move.dy + 0f, move.sx, move.sy, move.angle + 0f) // no minus noughts: at rest is exactly at rest
}

/** Each look plays this many runs of its clip before the next one begins. */
const val POSE_RUNS_PER_LOOK = 2

/** How long the next look takes to fade in over the last one. */
const val POSE_FADE_MS = 240L

private fun PoseManifest.durationMs(look: PoseLook, clip: PoseClip): Long = max(1L, (clip.stepsPerRun() * POSE_RUNS_PER_LOOK * look.stepMs(clip)).toLong())

/** Still, the picture to show when nothing moves: the first look of the situation, at its still frame. Null when the situation has no looks saved. */
fun PoseManifest.stillShot(situation: String): PoseShot? {
    val look = playlist(situation).firstOrNull() ?: return null
    val clip = clip(look.clip) ?: return null
    return PoseShot(PoseFrame(look, clip, clip.still.coerceIn(0, max(clip.frames - 1, 0))))
}

/** What the situation shows [timeMs] milliseconds in: its looks one after the other, each for [POSE_RUNS_PER_LOOK] runs of its clip, round and round, with a short fade between them. Null when it has no looks. */
fun PoseManifest.shotAt(situation: String, timeMs: Long): PoseShot? {
    val parts = playlist(situation).map { it to clip(it.clip)!! }
    if (parts.isEmpty()) return null
    val durations = parts.map { (look, clip) -> durationMs(look, clip) }
    val cycle = durations.sum()
    var t = ((timeMs % cycle) + cycle) % cycle
    var i = 0
    while (t >= durations[i]) {
        t -= durations[i]
        i++
    }
    val (look, clip) = parts[i]
    val now = PoseFrame(look, clip, clip.indexAt((t / look.stepMs(clip)).toLong()))
    if (parts.size > 1 && t < POSE_FADE_MS) {
        val (pLook, pClip) = parts[(i - 1 + parts.size) % parts.size]
        val last = PoseFrame(pLook, pClip, pClip.indexAt((durations[(i - 1 + parts.size) % parts.size] / pLook.stepMs(pClip)).toLong() - 1))
        return PoseShot(now, last, t.toFloat() / POSE_FADE_MS)
    }
    return PoseShot(now)
}

/** An event's clip played through as [progress] goes from 0 to 1 (the jump when the score goes up, the "oops" when it goes down). Null when the situation has no looks. */
fun PoseManifest.progressShot(situation: String, progress: Float): PoseShot? {
    val look = playlist(situation).firstOrNull() ?: return null
    val clip = clip(look.clip) ?: return null
    val index = (progress.coerceIn(0f, 1f) * (clip.frames - 1)).roundToInt().coerceIn(0, max(clip.frames - 1, 0))
    return PoseShot(PoseFrame(look, clip, index))
}
