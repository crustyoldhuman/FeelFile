// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.model

import com.crustyoldhuman.feelfile.R
import java.util.Locale

object EmotionCatalog {

    const val MAX_CUSTOM_FEELING_NAME_LENGTH = 15

    private val groupedSections: Map<EmotionCategory, List<List<Emotion>>> = mapOf(
        EmotionCategory.POSITIVE to listOf(
            listOf(
                Emotion("happy", "Happy", R.drawable.emo_pick_smiling_face_with_smiling_eyes, EmotionCategory.POSITIVE),
                Emotion("fulfilled", "Fulfilled", R.drawable.emo_pick_glowing_star, EmotionCategory.POSITIVE),
                Emotion("cozy", "Cozy", R.drawable.emo_pick_hot_beverage, EmotionCategory.POSITIVE),
                Emotion("accomplished", "Accomplished", R.drawable.emo_pick_trophy, EmotionCategory.POSITIVE)
            ),
            listOf(
                Emotion("relieved", "Relieved", R.drawable.emo_pick_relieved_face, EmotionCategory.POSITIVE)
            ),
            listOf(
                Emotion("loving", "Loving", R.drawable.emo_pick_smiling_face_with_hearts, EmotionCategory.POSITIVE),
                Emotion("romantic", "Romantic", R.drawable.emo_pick_heart_with_arrow, EmotionCategory.POSITIVE),
                Emotion("passionate", "Passionate", R.drawable.emo_pick_fire, EmotionCategory.POSITIVE),
                Emotion("attracted", "Attracted", R.drawable.emo_pick_smiling_face_with_heart_eyes, EmotionCategory.POSITIVE),
                Emotion("aroused", "Aroused", R.drawable.emo_pick_hot_face, EmotionCategory.POSITIVE)
            ),
            listOf(
                Emotion("empathetic", "Empathetic", R.drawable.emo_pick_hugging_face, EmotionCategory.POSITIVE),
                Emotion("connected", "Connected", R.drawable.emo_pick_link, EmotionCategory.POSITIVE),
                Emotion("trusting", "Trusting", R.drawable.emo_pick_handshake, EmotionCategory.POSITIVE)
            ),
            listOf(
                Emotion("grateful", "Grateful", R.drawable.emo_pick_folded_hands, EmotionCategory.POSITIVE)
            ),
            listOf(
                Emotion("amazed", "Amazed", R.drawable.emo_pick_star_struck, EmotionCategory.POSITIVE),
                Emotion("impressed", "Impressed", R.drawable.emo_pick_clapping_hands, EmotionCategory.POSITIVE),
                Emotion("uplifted", "Uplifted", R.drawable.emo_pick_sparkles, EmotionCategory.POSITIVE)
            ),
            listOf(
                Emotion("proud", "Proud", R.drawable.emo_pick_sports_medal, EmotionCategory.POSITIVE),
                Emotion("confident", "Confident", R.drawable.emo_pick_smiling_face_with_sunglasses, EmotionCategory.POSITIVE),
                Emotion("brave", "Brave", R.drawable.emo_pick_lion, EmotionCategory.POSITIVE),
                Emotion("determined", "Determined", R.drawable.emo_pick_flexed_biceps, EmotionCategory.POSITIVE)
            ),
            listOf(
                Emotion("excited", "Excited", R.drawable.emo_pick_partying_face, EmotionCategory.POSITIVE),
                Emotion("energetic", "Energetic", R.drawable.emo_pick_high_voltage, EmotionCategory.POSITIVE),
                Emotion("hopeful", "Hopeful", R.drawable.emo_pick_rainbow, EmotionCategory.POSITIVE)
            ),
            listOf(
                Emotion("amused", "Amused", R.drawable.emo_pick_face_with_tears_of_joy, EmotionCategory.POSITIVE),
                Emotion("playful", "Playful", R.drawable.emo_pick_winking_face_with_tongue, EmotionCategory.POSITIVE)
            ),
            listOf(
                Emotion("inspired", "Inspired", R.drawable.emo_pick_light_bulb, EmotionCategory.POSITIVE),
                Emotion("creative", "Creative", R.drawable.emo_pick_artist_palette, EmotionCategory.POSITIVE),
                Emotion("motivated", "Motivated", R.drawable.emo_pick_rocket, EmotionCategory.POSITIVE),
                Emotion("clear_headed", "Clear-headed", R.drawable.emo_pick_brain, EmotionCategory.POSITIVE)
            )
        ),
        EmotionCategory.NEUTRAL to listOf(
            listOf(
                Emotion("surprised", "Surprised", R.drawable.emo_pick_face_with_open_mouth, EmotionCategory.NEUTRAL)
            ),
            listOf(
                Emotion("curious", "Curious", R.drawable.emo_pick_face_with_monocle, EmotionCategory.NEUTRAL),
                Emotion("focused", "Focused", R.drawable.emo_pick_bullseye, EmotionCategory.NEUTRAL),
                Emotion("scattered", "Scattered", R.drawable.emo_pick_face_with_spiral_eyes, EmotionCategory.NEUTRAL)
            ),
            listOf(
                Emotion("anticipating", "Anticipating", R.drawable.emo_pick_hourglass_not_done, EmotionCategory.NEUTRAL)
            ),
            listOf(
                Emotion("nostalgic", "Nostalgic", R.drawable.emo_pick_mantelpiece_clock, EmotionCategory.NEUTRAL),
                Emotion("bittersweet", "Bittersweet", R.drawable.emo_pick_fallen_leaf, EmotionCategory.NEUTRAL),
                Emotion("longing", "Longing", R.drawable.emo_pick_crescent_moon, EmotionCategory.NEUTRAL),
                Emotion("reflective", "Reflective", R.drawable.emo_pick_thinking_face, EmotionCategory.NEUTRAL)
            ),
            listOf(
                Emotion("indifferent", "Indifferent", R.drawable.emo_pick_neutral_face, EmotionCategory.NEUTRAL),
                Emotion("okay", "Okay", R.drawable.emo_pick_ok_hand, EmotionCategory.NEUTRAL),
                Emotion("detached", "Detached", R.drawable.emo_pick_face_without_mouth, EmotionCategory.NEUTRAL)
            ),
            listOf(
                Emotion("balanced", "Balanced", R.drawable.emo_pick_balance_scale, EmotionCategory.NEUTRAL),
                Emotion("accepting", "Accepting", R.drawable.emo_pick_open_hands, EmotionCategory.NEUTRAL),
                Emotion("patient", "Patient", R.drawable.emo_pick_person_in_lotus_position, EmotionCategory.NEUTRAL),
                Emotion("humble", "Humble", R.drawable.emo_pick_person_bowing, EmotionCategory.NEUTRAL)
            ),
            listOf(
                Emotion("uncertain", "Uncertain", R.drawable.emo_pick_person_shrugging, EmotionCategory.NEUTRAL),
                Emotion("cautious", "Cautious", R.drawable.emo_pick_eyes, EmotionCategory.NEUTRAL),
                Emotion("skeptical", "Skeptical", R.drawable.emo_pick_face_with_raised_eyebrow, EmotionCategory.NEUTRAL),
                Emotion("shy", "Shy", R.drawable.emo_pick_see_no_evil_monkey, EmotionCategory.NEUTRAL)
            ),
            listOf(
                Emotion("calm", "Calm", R.drawable.emo_pick_dove, EmotionCategory.NEUTRAL),
                Emotion("content", "Content", R.drawable.emo_pick_slightly_smiling_face, EmotionCategory.NEUTRAL)
            )
        ),
        EmotionCategory.NEGATIVE to listOf(
            listOf(
                Emotion("angry", "Angry", R.drawable.emo_pick_angry_face, EmotionCategory.NEGATIVE),
                Emotion("aggressive", "Aggressive", R.drawable.emo_pick_face_with_symbols_on_mouth, EmotionCategory.NEGATIVE),
                Emotion("hateful", "Hateful", R.drawable.emo_pick_pouting_face, EmotionCategory.NEGATIVE),
                Emotion("vengeful", "Vengeful", R.drawable.emo_pick_smiling_face_with_horns, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("annoyed", "Annoyed", R.drawable.emo_pick_unamused_face, EmotionCategory.NEGATIVE),
                Emotion("frustrated", "Frustrated", R.drawable.emo_pick_face_with_steam_from_nose, EmotionCategory.NEGATIVE),
                Emotion("impatient", "Impatient", R.drawable.emo_pick_anger_symbol, EmotionCategory.NEGATIVE),
                Emotion("resentful", "Resentful", R.drawable.emo_pick_persevering_face, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("sad", "Sad", R.drawable.emo_pick_crying_face, EmotionCategory.NEGATIVE),
                Emotion("grieving", "Grieving", R.drawable.emo_pick_wilted_flower, EmotionCategory.NEGATIVE),
                Emotion("depressed", "Depressed", R.drawable.emo_pick_disappointed_face, EmotionCategory.NEGATIVE),
                Emotion("hopeless", "Hopeless", R.drawable.emo_pick_cloud_with_rain, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("lonely", "Lonely", R.drawable.emo_pick_pensive_face, EmotionCategory.NEGATIVE),
                Emotion("rejected", "Rejected", R.drawable.emo_pick_prohibited, EmotionCategory.NEGATIVE),
                Emotion("homesick", "Homesick", R.drawable.emo_pick_house, EmotionCategory.NEGATIVE),
                Emotion("disconnected", "Disconnected", R.drawable.emo_pick_electric_plug, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("scared", "Scared", R.drawable.emo_pick_fearful_face, EmotionCategory.NEGATIVE),
                Emotion("panicked", "Panicked", R.drawable.emo_pick_face_screaming_in_fear, EmotionCategory.NEGATIVE),
                Emotion("paranoid", "Paranoid", R.drawable.emo_pick_eye, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("anxious", "Anxious", R.drawable.emo_pick_anxious_face_with_sweat, EmotionCategory.NEGATIVE),
                Emotion("stressed", "Stressed", R.drawable.emo_pick_tired_face, EmotionCategory.NEGATIVE),
                Emotion("overwhelmed", "Overwhelmed", R.drawable.emo_pick_exploding_head, EmotionCategory.NEGATIVE),
                Emotion("restless", "Restless", R.drawable.emo_pick_shaking_face, EmotionCategory.NEGATIVE),
                Emotion("concerned", "Concerned", R.drawable.emo_pick_worried_face, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("insecure", "Insecure", R.drawable.emo_pick_flushed_face, EmotionCategory.NEGATIVE),
                Emotion("vulnerable", "Vulnerable", R.drawable.emo_pick_pleading_face, EmotionCategory.NEGATIVE),
                Emotion("helpless", "Helpless", R.drawable.emo_pick_sos_button, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("disgusted", "Disgusted", R.drawable.emo_pick_nauseated_face, EmotionCategory.NEGATIVE),
                Emotion("contemptuous", "Contemptuous", R.drawable.emo_pick_face_with_rolling_eyes, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("ashamed", "Ashamed", R.drawable.emo_pick_confounded_face, EmotionCategory.NEGATIVE),
                Emotion("guilty", "Guilty", R.drawable.emo_pick_downcast_face_with_sweat, EmotionCategory.NEGATIVE),
                Emotion("regretful", "Regretful", R.drawable.emo_pick_sad_but_relieved_face, EmotionCategory.NEGATIVE),
                Emotion("embarrassed", "Embarrassed", R.drawable.emo_pick_flushed_face, EmotionCategory.NEGATIVE),
                Emotion("awkward", "Awkward", R.drawable.emo_pick_grimacing_face, EmotionCategory.NEGATIVE),
                Emotion("foolish", "Foolish", R.drawable.emo_pick_person_facepalming, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("jealous", "Jealous", R.drawable.emo_pick_green_heart, EmotionCategory.NEGATIVE),
                Emotion("possessive", "Possessive", R.drawable.emo_pick_locked, EmotionCategory.NEGATIVE),
                Emotion("spiteful", "Spiteful", R.drawable.emo_pick_right_anger_bubble, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("disappointed", "Disappointed", R.drawable.emo_pick_slightly_frowning_face, EmotionCategory.NEGATIVE),
                Emotion("discouraged", "Discouraged", R.drawable.emo_pick_chart_decreasing, EmotionCategory.NEGATIVE),
                Emotion("hurt", "Hurt", R.drawable.emo_pick_broken_heart, EmotionCategory.NEGATIVE),
                Emotion("offended", "Offended", R.drawable.emo_pick_person_gesturing_no, EmotionCategory.NEGATIVE),
                Emotion("betrayed", "Betrayed", R.drawable.emo_pick_dagger, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("tired", "Tired", R.drawable.emo_pick_sleeping_face, EmotionCategory.NEGATIVE),
                Emotion("numb", "Numb", R.drawable.emo_pick_snowflake, EmotionCategory.NEGATIVE),
                Emotion("apathetic", "Apathetic", R.drawable.emo_pick_neutral_face, EmotionCategory.NEGATIVE),
                Emotion("bored", "Bored", R.drawable.emo_pick_yawning_face, EmotionCategory.NEGATIVE)
            ),
            listOf(
                Emotion("confused", "Confused", R.drawable.emo_pick_confused_face, EmotionCategory.NEGATIVE),
                Emotion("suspicious", "Suspicious", R.drawable.emo_pick_detective, EmotionCategory.NEGATIVE),
                Emotion("cynical", "Cynical", R.drawable.emo_pick_smirking_face, EmotionCategory.NEGATIVE),
                Emotion("conflicted", "Conflicted", R.drawable.emo_pick_shuffle_tracks_button, EmotionCategory.NEGATIVE)
            )
        )
    )

    val allEmotions: List<Emotion> = EmotionCategory.entries.flatMap { category ->
        groupedSections[category].orEmpty().flatten()
    }

    private val alphabeticalSections: Map<EmotionCategory, List<List<Emotion>>> =
        EmotionCategory.entries.associateWith { category ->
            listOf(
                groupedSections[category]
                    .orEmpty()
                    .flatten()
                    .sortedBy { it.label.lowercase(Locale.ROOT) }
            )
        }

    private val customIdSanitizeRegex = Regex("[^a-z0-9]+")

    private val emotionsById: Map<String, Emotion> = allEmotions.associateBy { it.id }

    private val emotionsByNormalizedLabel: Map<String, Emotion> = allEmotions.associateBy {
        normalizeLabel(it.label)
    }

    fun normalizeLabel(label: String): String = label.trim().lowercase(Locale.ROOT)

    fun byId(id: String): Emotion? = emotionsById[id]

    fun byLabel(label: String): Emotion? =
        emotionsByNormalizedLabel[normalizeLabel(label)]

    fun resolveById(id: String, customById: Map<String, Emotion>): Emotion? =
        emotionsById[id] ?: customById[id]

    fun resolveByLabel(label: String, customByNormalizedLabel: Map<String, Emotion>): Emotion? {
        val normalized = normalizeLabel(label)
        return emotionsByNormalizedLabel[normalized] ?: customByNormalizedLabel[normalized]
    }

    fun allEmotionsWith(customEmotions: List<Emotion>): List<Emotion> {
        if (customEmotions.isEmpty()) return allEmotions
        val customByCategory = customEmotions.groupBy { it.category }
        return EmotionCategory.entries.flatMap { category ->
            groupedSections[category].orEmpty().flatten() + customByCategory[category].orEmpty()
        }
    }

    fun sectionsByCategory(
        sortMode: EmotionSortMode,
        customEmotions: List<Emotion> = emptyList()
    ): Map<EmotionCategory, List<List<Emotion>>> {
        if (customEmotions.isEmpty()) {
            return when (sortMode) {
                EmotionSortMode.GROUPED -> groupedSections
                EmotionSortMode.ALPHABETICAL -> alphabeticalSections
            }
        }
        val customByCategory = customEmotions.groupBy { it.category }
        return when (sortMode) {
            EmotionSortMode.GROUPED -> EmotionCategory.entries.associateWith { category ->
                val base = groupedSections[category].orEmpty()
                val custom = customByCategory[category].orEmpty()
                if (custom.isEmpty()) base else base + listOf(custom)
            }
            EmotionSortMode.ALPHABETICAL -> EmotionCategory.entries.associateWith { category ->
                val combined = groupedSections[category].orEmpty().flatten() +
                        customByCategory[category].orEmpty()
                listOf(combined.sortedBy { it.label.lowercase(Locale.ROOT) })
            }
        }
    }

    fun generateCustomEmotionId(label: String, existingIds: Set<String>): String {
        val slug = customIdSanitizeRegex
            .replace(label.trim().lowercase(Locale.ROOT), "_")
            .trim('_')
            .ifBlank { "feeling" }
        val baseId = "custom_$slug"
        if (baseId !in emotionsById && baseId !in existingIds) {
            return baseId
        }
        var suffix = 2
        while (true) {
            val candidate = "${baseId}_$suffix"
            if (candidate !in emotionsById && candidate !in existingIds) {
                return candidate
            }
            suffix++
        }
    }
}