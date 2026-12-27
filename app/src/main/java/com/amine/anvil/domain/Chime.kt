package com.amine.anvil.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

const val CHIME_RATE = 44_100

/** One note. [at] and [length] are in seconds. */
private class Note(val hz: Double, val at: Double, val length: Double, val loud: Double = 1.0)

/** How a note sounds [t] seconds in. */
private typealias Voice = (hz: Double, t: Double) -> Double

private fun wave(hz: Double, t: Double) = sin(2 * PI * hz * t)

private val beep: Voice = { hz, t -> wave(hz, t) }
private val soft: Voice = { hz, t -> (wave(hz, t) + .3 * wave(hz * 2, t)) * exp(-t * 3) }
private val bell: Voice = { hz, t ->
    wave(hz, t) * exp(-t * 2.2) + .6 * wave(hz * 2.76, t) * exp(-t * 4) + .35 * wave(hz * 5.4, t) * exp(-t * 8)
}
private val mallet: Voice = { hz, t -> wave(hz, t) * exp(-t * 7) + .4 * wave(hz * 3.93, t) * exp(-t * 22) }
private val wood: Voice = { hz, t -> (wave(hz, t) + .7 * wave(hz * 1.52, t)) * exp(-t * 38) }
private val square: Voice = { hz, t -> (1..7 step 2).sumOf { wave(hz * it, t) / it } }
private val brass: Voice = { hz, t -> (1..8).sumOf { wave(hz * it, t) / it } }
private val gong: Voice = { hz, t ->
    listOf(1.0, 1.48, 2.09, 2.56, 3.39, 4.17).mapIndexed { n, part -> wave(hz * part, t) * exp(-t * (1.1 + n * .7)) / (1 + n * .35) }.sum()
}
/** The pea inside makes the pitch flutter. */
private val whistle: Voice = { hz, t -> sin(2 * PI * hz * t + 3.2 * wave(38.0, t)) * (.75 + .25 * wave(38.0, t)) }
private val drum: Voice = { hz, t ->
    sin(2 * PI * hz * (t + .05 * (1 - exp(-t * 28)))) * exp(-t * 9) + .5 * wave(hz * 4, t) * exp(-t * 40)
}

private fun row(vararg hz: Double, step: Double, length: Double) = hz.mapIndexed { n, it -> Note(it, n * step, length) }

/** What you can hear in the headphones when rest ends. Made in code, so there are no sound files. */
enum class Chime(val label: String, val feel: String, private val voice: Voice, private val notes: List<Note>) {
    WHISTLE("Whistle", "Coach wants you back", whistle, listOf(Note(2350.0, 0.0, .18), Note(2350.0, .28, .65))),
    SUNRISE("Sunrise", "Soft and slow", soft, row(392.0, 493.9, 587.3, 784.0, step = .26, length = 1.1)),
    BOXING("Boxing bell", "Round starts, three hits", bell, row(932.3, 932.3, 932.3, step = .3, length = 1.3)),
    WATCH("Gym watch", "Fast double beeps", square, List(4) { Note(2093.0, it / 2 * .5 + it % 2 * .13, .08) }),
    GONG("Gong", "One big hit", gong, listOf(Note(146.8, 0.0, 2.4))),
    RISE("Rise", "Three clear beeps going up", beep, row(660.0, 880.0, 1175.0, step = .35, length = .25)),
    MARIMBA("Marimba", "Warm and friendly", mallet, row(523.3, 659.3, 784.0, 1046.5, step = .14, length = .8)),
    GLASS("Glass", "Light and quiet", bell, row(1318.5, 1760.0, 2217.5, step = .22, length = 1.2)),
    DOORBELL("Doorbell", "Ding, dong", bell, row(784.0, 622.3, step = .5, length = 1.3)),
    SONAR("Sonar", "One ping with echoes", soft, List(4) { Note(1244.5, it * .42, .9, listOf(1.0, .5, .25, .12)[it]) }),
    START("Race start", "Three short, one long", beep,
        listOf(Note(587.3, 0.0, .14), Note(587.3, .4, .14), Note(587.3, .8, .14), Note(1174.7, 1.2, .6))),
    KNOCK("Knock", "Wooden and short", wood, row(880.0, 880.0, 1174.7, step = .17, length = .25)),
    ARCADE("Arcade", "Old video game", square, row(523.3, 659.3, 784.0, 1046.5, 1318.5, 1568.0, step = .075, length = .11)),
    LEVEL_UP("Level up", "Short fanfare", brass,
        listOf(Note(523.3, 0.0, .13), Note(523.3, .16, .13), Note(523.3, .32, .13), Note(698.5, .48, .8), Note(880.0, .48, .8), Note(1046.5, .48, .8))),
    DRUMS("Drums", "Deep and heavy", drum, listOf(0.0, .3, .6, .75, .9).map { Note(if (it < .7) 95.0 else 130.0, it, .5) });

    /** Every chime comes out equally loud at its peak. */
    fun samples(): ShortArray {
        val lead = CHIME_RATE * 3 / 10 // Bluetooth swallows the first moments of a new sound.
        val mix = DoubleArray(lead + (notes.maxOf { it.at + it.length } * CHIME_RATE).toInt() + 1)
        notes.forEach { note ->
            val size = (note.length * CHIME_RATE).toInt()
            for (i in 0 until size) {
                // Short ramps at both ends, otherwise it clicks.
                val fade = min(1.0, min(i / (CHIME_RATE * .004), (size - i) / (CHIME_RATE * .02)))
                mix[lead + (note.at * CHIME_RATE).toInt() + i] += voice(note.hz, i.toDouble() / CHIME_RATE) * fade * note.loud
            }
        }
        val peak = mix.maxOf { abs(it) }
        return ShortArray(mix.size) { (mix[it] / peak * 24_000).toInt().toShort() }
    }

    companion object {
        /** Bluetooth start plus sound. The spoken set has to fit behind it. */
        const val MAX_SECONDS = 2.8
        fun from(name: String?) = entries.firstOrNull { it.name == name } ?: WHISTLE
    }
}
