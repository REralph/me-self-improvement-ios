package com.example.a2.vitality

import java.time.YearMonth

// Personal habit rules live in this one file in the private app. The public copy has none: with an empty rotation the Vitality card shows no rotation panel, no habit line gets a rotation note and the
// companion only knows the plain habits in CompanionFeelings.kt.

/** A month-by-month rotation of habits, one entry a month, round and round (empty: no rotation). */
val ROTATION_CYCLE: List<RotationKind> = emptyList()

/** The month the first entry of [ROTATION_CYCLE] fell in. */
val ROTATION_ANCHOR: YearMonth = YearMonth.of(2026, 1)

/** More habits for the companion to show a feeling for. */
val PRIVATE_FEELINGS: List<FeelingRule> = emptyList()

/** Habits the rotation needs the phone to add once (see HabitSeeds.kt). */
val ROTATION_SEEDS: List<RotationSeed> = emptyList()

/** No habit needs a neon colour of its own: each takes its emoji's. */
fun habitNeonOverride(name: String): Int? = null

/** No habit's name makes it a bad one beyond the plain words. */
val PRIVATE_BAD_STARTS: List<String> = emptyList()

/** No habit starts with a break of its own. */
fun defaultBreakDays(name: String): Int = 0
