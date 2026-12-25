package com.example.data

import java.security.MessageDigest
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Generates non-predictable rotating 24-hour Crash multipliers across 96 x 15-minute slots,
 * repeating daily with distinct intra-slot entropy so outcomes cannot be trivially tracked.
 * Honors admin manual overrides when configured in AppConfig.
 */
object CrashEngine {

    private val maskedHandles = listOf(
        "Ali", "Ham", "Zai", "Usm", "Bil", "Far", "Sad", "Kam", "Reh", "Sha",
        "Ade", "Waq", "Dan", "Imr", "Has", "Fai", "Sal", "Nae", "Juna", "Yas"
    )

    fun current24HourSlot(): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return (minuteOfDay / 15).coerceIn(0, 95)
    }

    fun nextCrashPoint(
        roundNumber: Long,
        patternMode: String,
        commissionPercent: Double,
        manualTarget: Double
    ): Pair<Double, String> {
        if (manualTarget >= 1.01) {
            return manualTarget.coerceIn(1.01, 500.0) to "manual"
        }

        val slot = current24HourSlot()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val daySeed = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
        val hash = sha256Unit("$daySeed|$slot|$roundNumber|$patternMode|RCH24")

        // House edge derived from commission setting (floor 1%)
        val edge = (commissionPercent / 100.0).coerceIn(0.01, 0.35)

        val rawMultiplier = when (patternMode) {
            "low_risk" -> {
                when {
                    hash < 0.08 + edge * 0.5 -> 1.05 + (hash * 2.1)
                    hash < 0.72 -> 1.25 + ((hash - 0.12) * 3.8)
                    hash < 0.94 -> 2.8 + ((hash - 0.72) * 14.0)
                    else -> 6.0 + ((hash - 0.94) * 40.0)
                }
            }
            "high_volatility" -> {
                when {
                    hash < 0.22 + edge * 0.7 -> 1.00 + (hash * 0.65)
                    hash < 0.68 -> 1.35 + ((hash - 0.25) * 4.5)
                    hash < 0.90 -> 3.5 + ((hash - 0.68) * 32.0)
                    else -> 12.0 + ((hash - 0.90) * 180.0)
                }
            }
            else -> { // balanced
                val u = max(0.002, min(0.9999, hash))
                // Classic crash distribution with slight 24h slot wave modulation
                val slotWave = 0.90 + ((slot % 7) * 0.03)
                val base = ((1.0 - edge) / (1.0 - u)) * slotWave
                if (u < 0.07 + edge * 0.35) 1.02 + u * 2.2 else base
            }
        }

        val clamped = rawMultiplier.coerceIn(1.01, 120.0)
        val rounded = kotlin.math.round(clamped * 100.0) / 100.0
        return rounded to "auto"
    }

    fun initialHistory(): List<Double> {
        val baseSlot = current24HourSlot().toLong()
        return (1L..14L).map { idx ->
            nextCrashPoint(
                roundNumber = (baseSlot * 10) + idx,
                patternMode = "balanced",
                commissionPercent = 4.0,
                manualTarget = 0.0
            ).first
        }.reversed()
    }

    fun generateLiveLobbyFeed(roundSeed: Long, count: Int = 9): List<LiveFeedItem> {
        val rng = Random(roundSeed * 7919L + 13L)
        return (0 until count).map { i ->
            val handle = maskedHandles[rng.nextInt(maskedHandles.size)]
            val digits = rng.nextInt(10, 99)
            val stakeOptions = listOf(100.0, 200.0, 350.0, 500.0, 1000.0, 1500.0, 2500.0, 5000.0)
            LiveFeedItem(
                id = "feed_${roundSeed}_$i",
                maskedName = "$handle***$digits",
                betAmount = stakeOptions[rng.nextInt(stakeOptions.size)]
            )
        }
    }

    private fun sha256Unit(input: String): Double {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        var value = 0L
        for (i in 0 until 6) {
            value = (value shl 8) or (bytes[i].toLong() and 0xFFL)
        }
        return value.toDouble() / ((1L shl 48).toDouble())
    }
}
