package com.crustyoldhuman.feelfile.model

import com.crustyoldhuman.feelfile.R

object EmotionCatalog {

    val allEmotions: List<Emotion> = listOf(
        // Positive
        Emotion("happy", "Happy", R.drawable.emo_happy, EmotionCategory.POSITIVE),
        Emotion("fulfilled", "Fulfilled", R.drawable.emo_fulfilled, EmotionCategory.POSITIVE),
        Emotion("cozy", "Cozy", R.drawable.emo_cozy, EmotionCategory.POSITIVE),
        Emotion("accomplished", "Accomplished", R.drawable.emo_accomplished, EmotionCategory.POSITIVE),

        Emotion("relieved", "Relieved", R.drawable.emo_relieved, EmotionCategory.POSITIVE),

        Emotion("loving", "Loving", R.drawable.emo_loving, EmotionCategory.POSITIVE),
        Emotion("romantic", "Romantic", R.drawable.emo_romantic, EmotionCategory.POSITIVE),
        Emotion("passionate", "Passionate", R.drawable.emo_passionate, EmotionCategory.POSITIVE),
        Emotion("attracted", "Attracted", R.drawable.emo_attracted, EmotionCategory.POSITIVE),
        Emotion("aroused", "Aroused", R.drawable.emo_aroused, EmotionCategory.POSITIVE),

        Emotion("empathetic", "Empathetic", R.drawable.emo_empathetic, EmotionCategory.POSITIVE),
        Emotion("connected", "Connected", R.drawable.emo_connected, EmotionCategory.POSITIVE),
        Emotion("trusting", "Trusting", R.drawable.emo_trusting, EmotionCategory.POSITIVE),

        Emotion("grateful", "Grateful", R.drawable.emo_grateful, EmotionCategory.POSITIVE),
        Emotion("humble", "Humble", R.drawable.emo_humble, EmotionCategory.POSITIVE),

        Emotion("amazed", "Amazed", R.drawable.emo_amazed, EmotionCategory.POSITIVE),
        Emotion("impressed", "Impressed", R.drawable.emo_impressed, EmotionCategory.POSITIVE),
        Emotion("uplifted", "Uplifted", R.drawable.emo_uplifted, EmotionCategory.POSITIVE),

        Emotion("proud", "Proud", R.drawable.emo_proud, EmotionCategory.POSITIVE),
        Emotion("confident", "Confident", R.drawable.emo_confident, EmotionCategory.POSITIVE),
        Emotion("brave", "Brave", R.drawable.emo_brave, EmotionCategory.POSITIVE),
        Emotion("determined", "Determined", R.drawable.emo_determined, EmotionCategory.POSITIVE),

        Emotion("excited", "Excited", R.drawable.emo_excited, EmotionCategory.POSITIVE),
        Emotion("energetic", "Energetic", R.drawable.emo_energetic, EmotionCategory.POSITIVE),
        Emotion("hopeful", "Hopeful", R.drawable.emo_hopeful, EmotionCategory.POSITIVE),

        Emotion("amused", "Amused", R.drawable.emo_amused, EmotionCategory.POSITIVE),
        Emotion("playful", "Playful", R.drawable.emo_playful, EmotionCategory.POSITIVE),

        Emotion("inspired", "Inspired", R.drawable.emo_inspired, EmotionCategory.POSITIVE),
        Emotion("motivated", "Motivated", R.drawable.emo_motivated, EmotionCategory.POSITIVE),
        Emotion("clear_headed", "Clear-headed", R.drawable.emo_clear_headed, EmotionCategory.POSITIVE),

        // Neutral
        Emotion("surprised", "Surprised", R.drawable.emo_surprised, EmotionCategory.NEUTRAL),

        Emotion("curious", "Curious", R.drawable.emo_curious, EmotionCategory.NEUTRAL),
        Emotion("focused", "Focused", R.drawable.emo_focused, EmotionCategory.NEUTRAL),

        Emotion("anticipating", "Anticipating", R.drawable.emo_anticipating, EmotionCategory.NEUTRAL),

        Emotion("nostalgic", "Nostalgic", R.drawable.emo_nostalgic, EmotionCategory.NEUTRAL),
        Emotion("bittersweet", "Bittersweet", R.drawable.emo_bittersweet, EmotionCategory.NEUTRAL),
        Emotion("longing", "Longing", R.drawable.emo_longing, EmotionCategory.NEUTRAL),
        Emotion("reflective", "Reflective", R.drawable.emo_reflective, EmotionCategory.NEUTRAL),

        Emotion("indifferent", "Indifferent", R.drawable.emo_indifferent, EmotionCategory.NEUTRAL),
        Emotion("okay", "Okay", R.drawable.emo_okay, EmotionCategory.NEUTRAL),
        Emotion("detached", "Detached", R.drawable.emo_detached, EmotionCategory.NEUTRAL),

        Emotion("balanced", "Balanced", R.drawable.emo_balanced, EmotionCategory.NEUTRAL),
        Emotion("accepting", "Accepting", R.drawable.emo_accepting, EmotionCategory.NEUTRAL),
        Emotion("patient", "Patient", R.drawable.emo_patient, EmotionCategory.NEUTRAL),

        Emotion("uncertain", "Uncertain", R.drawable.emo_uncertain, EmotionCategory.NEUTRAL),
        Emotion("cautious", "Cautious", R.drawable.emo_cautious, EmotionCategory.NEUTRAL),
        Emotion("skeptical", "Skeptical", R.drawable.emo_skeptical, EmotionCategory.NEUTRAL),
        Emotion("shy", "Shy", R.drawable.emo_shy, EmotionCategory.NEUTRAL),

        Emotion("calm", "Calm", R.drawable.emo_calm, EmotionCategory.NEUTRAL),
        Emotion("content", "Content", R.drawable.emo_content, EmotionCategory.NEUTRAL),

        // Negative
        Emotion("angry", "Angry", R.drawable.emo_angry, EmotionCategory.NEGATIVE),
        Emotion("aggressive", "Aggressive", R.drawable.emo_aggressive, EmotionCategory.NEGATIVE),
        Emotion("hateful", "Hateful", R.drawable.emo_hateful, EmotionCategory.NEGATIVE),
        Emotion("vengeful", "Vengeful", R.drawable.emo_vengeful, EmotionCategory.NEGATIVE),

        Emotion("annoyed", "Annoyed", R.drawable.emo_annoyed, EmotionCategory.NEGATIVE),
        Emotion("frustrated", "Frustrated", R.drawable.emo_frustrated, EmotionCategory.NEGATIVE),
        Emotion("impatient", "Impatient", R.drawable.emo_impatient, EmotionCategory.NEGATIVE),
        Emotion("resentful", "Resentful", R.drawable.emo_resentful, EmotionCategory.NEGATIVE),

        Emotion("sad", "Sad", R.drawable.emo_sad, EmotionCategory.NEGATIVE),
        Emotion("grieving", "Grieving", R.drawable.emo_grieving, EmotionCategory.NEGATIVE),
        Emotion("depressed", "Depressed", R.drawable.emo_depressed, EmotionCategory.NEGATIVE),
        Emotion("hopeless", "Hopeless", R.drawable.emo_hopeless, EmotionCategory.NEGATIVE),

        Emotion("lonely", "Lonely", R.drawable.emo_lonely, EmotionCategory.NEGATIVE),
        Emotion("rejected", "Rejected", R.drawable.emo_rejected, EmotionCategory.NEGATIVE),
        Emotion("homesick", "Homesick", R.drawable.emo_homesick, EmotionCategory.NEGATIVE),
        Emotion("disconnected", "Disconnected", R.drawable.emo_disconnected, EmotionCategory.NEGATIVE),

        Emotion("scared", "Scared", R.drawable.emo_scared, EmotionCategory.NEGATIVE),
        Emotion("panicked", "Panicked", R.drawable.emo_panicked, EmotionCategory.NEGATIVE),
        Emotion("paranoid", "Paranoid", R.drawable.emo_paranoid, EmotionCategory.NEGATIVE),

        Emotion("anxious", "Anxious", R.drawable.emo_anxious, EmotionCategory.NEGATIVE),
        Emotion("stressed", "Stressed", R.drawable.emo_stressed, EmotionCategory.NEGATIVE),
        Emotion("overwhelmed", "Overwhelmed", R.drawable.emo_overwhelmed, EmotionCategory.NEGATIVE),
        Emotion("restless", "Restless", R.drawable.emo_restless, EmotionCategory.NEGATIVE),

        Emotion("insecure", "Insecure", R.drawable.emo_insecure, EmotionCategory.NEGATIVE),
        Emotion("vulnerable", "Vulnerable", R.drawable.emo_vulnerable, EmotionCategory.NEGATIVE),
        Emotion("helpless", "Helpless", R.drawable.emo_helpless, EmotionCategory.NEGATIVE),

        Emotion("disgusted", "Disgusted", R.drawable.emo_disgusted, EmotionCategory.NEGATIVE),
        Emotion("contemptuous", "Contemptuous", R.drawable.emo_contemptuous, EmotionCategory.NEGATIVE),

        Emotion("ashamed", "Ashamed", R.drawable.emo_ashamed, EmotionCategory.NEGATIVE),
        Emotion("guilty", "Guilty", R.drawable.emo_guilty, EmotionCategory.NEGATIVE),
        Emotion("regretful", "Regretful", R.drawable.emo_regretful, EmotionCategory.NEGATIVE),
        Emotion("embarrassed", "Embarrassed", R.drawable.emo_embarrassed, EmotionCategory.NEGATIVE),
        Emotion("awkward", "Awkward", R.drawable.emo_awkward, EmotionCategory.NEGATIVE),
        Emotion("foolish", "Foolish", R.drawable.emo_foolish, EmotionCategory.NEGATIVE),

        Emotion("jealous", "Jealous", R.drawable.emo_jealous, EmotionCategory.NEGATIVE),
        Emotion("possessive", "Possessive", R.drawable.emo_possessive, EmotionCategory.NEGATIVE),
        Emotion("spiteful", "Spiteful", R.drawable.emo_spiteful, EmotionCategory.NEGATIVE),

        Emotion("disappointed", "Disappointed", R.drawable.emo_disappointed, EmotionCategory.NEGATIVE),
        Emotion("discouraged", "Discouraged", R.drawable.emo_discouraged, EmotionCategory.NEGATIVE),
        Emotion("hurt", "Hurt", R.drawable.emo_hurt, EmotionCategory.NEGATIVE),
        Emotion("offended", "Offended", R.drawable.emo_offended, EmotionCategory.NEGATIVE),
        Emotion("betrayed", "Betrayed", R.drawable.emo_betrayed, EmotionCategory.NEGATIVE),

        Emotion("tired", "Tired", R.drawable.emo_tired, EmotionCategory.NEGATIVE),
        Emotion("numb", "Numb", R.drawable.emo_numb, EmotionCategory.NEGATIVE),
        Emotion("apathetic", "Apathetic", R.drawable.emo_apathetic, EmotionCategory.NEGATIVE),
        Emotion("bored", "Bored", R.drawable.emo_bored, EmotionCategory.NEGATIVE),

        Emotion("confused", "Confused", R.drawable.emo_confused, EmotionCategory.NEGATIVE),
        Emotion("suspicious", "Suspicious", R.drawable.emo_suspicious, EmotionCategory.NEGATIVE),
        Emotion("cynical", "Cynical", R.drawable.emo_cynical, EmotionCategory.NEGATIVE),
        Emotion("conflicted", "Conflicted", R.drawable.emo_conflicted, EmotionCategory.NEGATIVE)
    )

    private val emotionsById: Map<String, Emotion> = allEmotions.associateBy { it.id }

    fun byId(id: String): Emotion? = emotionsById[id]

    fun groupedByCategory(): Map<EmotionCategory, List<Emotion>> {
        return EmotionCategory.entries.associateWith { category ->
            allEmotions.filter { it.category == category }
        }
    }
}