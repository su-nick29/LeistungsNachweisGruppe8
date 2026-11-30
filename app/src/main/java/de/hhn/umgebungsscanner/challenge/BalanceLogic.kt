package de.hhn.umgebungsscanner.challenge

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private const val FRICTION = 1.5f
/** Zustände der Balance-Challenge. */
sealed interface BalanceState {
    data object Playing : BalanceState
    data class Won(val seconds: Float) : BalanceState
    data object NoSensor : BalanceState
}

/** Momentaufnahme des Spiels. Positionen in dp relativ zur Mitte der Spielfläche. */
data class BalanceSnapshot(
    val x: Float = 0f,
    val y: Float = 0f,
    val inside: Boolean = false,
    val holdTime: Float = 0f,
    val elapsed: Float = 0f,
    val won: Boolean = false,
)

/**
 * Spiellogik der Balance-Challenge, ohne Android-Abhängigkeiten (deshalb per Unit-Test prüfbar).
 *
 * Kette: Gyroskop (ω in rad/s) -> Geschwindigkeit (v += ω · k) -> Wind (v += Zufall)
 *        -> Position (p += v) -> Im Kreis? -> Timer läuft.
 *
 * Achtung: Das Gyroskop misst Drehgeschwindigkeit, nicht Neigung.
 */
class BalanceLogic(
    private val config: ChallengeConfig,
    private val random: Random = Random.Default,
    /** k: Empfindlichkeit. Gern anpassen, bis es sich gut anfühlt. */
    private val sensitivity: Float = 420f,
) {
    private val wind = WindSettings.forLevel(config.windLevel)

    /** Radius der Spielfläche in dp. Wird von der UI gesetzt, sobald die Größe bekannt ist. */
    var arenaRadiusDp: Float = 160f
    var ballRadiusDp: Float = 22f

    private var x = 0f
    private var y = 0f
    private var vx = 0f
    private var vy = 0f
    private var holdTime = 0f
    private var elapsed = 0f
    private var won = false
    private var windTimer = 0f

    init {
        reset()
    }

    /** Startet eine neue Runde. Der Punkt beginnt außerhalb des Ziels, damit man ihn hinsteuern muss. */
    fun reset() {
        val angle = random.nextFloat() * 2f * PI.toFloat()
        val startDistance = (config.targetRadiusDp + arenaRadiusDp) / 2f
        x = cos(angle) * startDistance
        y = sin(angle) * startDistance
        vx = 0f
        vy = 0f
        holdTime = 0f
        elapsed = 0f
        won = false
        windTimer = wind.minIntervalSeconds + random.nextFloat() * (wind.maxIntervalSeconds - wind.minIntervalSeconds)
    }

    /**
     * Neue Messung des Gyroskops.
     *
     * @param omegaX Drehgeschwindigkeit um die x-Achse in rad/s (Kippen nach vorne/hinten)
     * @param omegaY Drehgeschwindigkeit um die y-Achse in rad/s (Kippen nach links/rechts)
     * @param dt Zeit seit der letzten Messung in Sekunden (aus SensorEvent.timestamp)
     */
    fun onRotation(omegaX: Float, omegaY: Float, dt: Float) {
        vx += omegaY * dt * sensitivity
        vy += omegaX * dt * sensitivity
    }

    /**
     * Ein Simulationsschritt, wird einmal pro Frame aufgerufen.
     *
     * @param dtSeconds Zeit seit dem letzten Frame in Sekunden
     */
    fun step(dtSeconds: Float): BalanceSnapshot {

        if (won){
            return snapshot()
        }

        elapsed += dtSeconds
        if (windTimer <= 0){
            val angle = random.nextFloat() * 2f * PI.toFloat() // bestimmt die zufällige Richtung, innerhalb des Kreises, in der der Windstoß geht
            vx += cos(angle) * wind.impulseDpPerSecond  // Bestimmt die jeweilige Richtung und Stärke für x
            vy += sin(angle) * wind.impulseDpPerSecond  // Bestimmt die jewilige Richtung druch sin, und Stärke für y
            windTimer = wind.minIntervalSeconds + random.nextFloat() * (wind.maxIntervalSeconds - wind.minIntervalSeconds)
        }
        windTimer -= dtSeconds

        vx *= 1f - FRICTION * dtSeconds
        vy *= 1f - FRICTION * dtSeconds

        x += vx * dtSeconds
        y += vy * dtSeconds

        val maxAbstand = arenaRadiusDp - ballRadiusDp
        val abstand = hypot(x, y)

        if (abstand > maxAbstand){
            x = x / abstand * maxAbstand
            y = y / abstand * maxAbstand
            vx = 0f
            vy = 0f

        }
        holdTime = if (isInside()) holdTime + dtSeconds else 0f

        if (holdTime >= config.holdSeconds) won = true

        return snapshot()
    }

    private fun isInside(): Boolean = hypot(x, y) < config.targetRadiusDp

    fun snapshot() = BalanceSnapshot(
        x = x,
        y = y,
        inside = isInside(),
        holdTime = holdTime,
        elapsed = elapsed,
        won = won,
    )
}
