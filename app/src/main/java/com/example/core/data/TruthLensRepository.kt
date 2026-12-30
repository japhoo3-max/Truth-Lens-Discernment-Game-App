package com.example.core.data

import android.content.Context
import android.content.SharedPreferences
import com.example.core.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TruthLensRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("truth_lens_prefs", Context.MODE_PRIVATE)

    private val _playerProgress = MutableStateFlow(loadProgress())
    val playerProgress: StateFlow<PlayerProgress> = _playerProgress.asStateFlow()

    private fun loadProgress(): PlayerProgress {
        val highestUnlocked = prefs.getInt(KEY_HIGHEST_UNLOCKED, 1)
        val completedSet = prefs.getStringSet(KEY_COMPLETED_LEVELS, emptySet())
            ?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
        val masteredSet = prefs.getStringSet(KEY_MASTERED_LEVELS, emptySet())
            ?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
        val hintsUsed = prefs.getInt(KEY_HINTS_USED, 0)
        val dailyDates = prefs.getStringSet(KEY_DAILY_BEREAN_DATES, emptySet()) ?: emptySet()
        val totalXp = prefs.getInt(KEY_TOTAL_XP, 0)

        // Load level scores
        val scoresMap = mutableMapOf<Int, Int>()
        for (lvl in 1..12) {
            val score = prefs.getInt("${KEY_LEVEL_SCORE_PREFIX}$lvl", -1)
            if (score >= 0) scoresMap[lvl] = score
        }

        // Load skill ratings
        val skillsMap = mutableMapOf<DiscernmentSkill, Int>()
        for (skill in DiscernmentSkill.entries) {
            val rating = prefs.getInt("${KEY_SKILL_RATING_PREFIX}${skill.name}", 20)
            skillsMap[skill] = rating
        }

        return PlayerProgress(
            currentCampaignId = "learn_to_see",
            highestUnlockedLevel = highestUnlocked,
            completedLevelNumbers = completedSet,
            masteredLevelNumbers = masteredSet,
            levelScores = scoresMap,
            skillRatings = skillsMap,
            hintsUsedTotal = hintsUsed,
            dailyBereanCompletedDates = dailyDates,
            totalDiscernmentXP = totalXp
        )
    }

    fun recordLevelCompletion(
        levelNumber: Int,
        scoreEarned: Int,
        skillDeveloped: DiscernmentSkill,
        hintsUsedCount: Int
    ) {
        val current = _playerProgress.value
        val newCompleted = current.completedLevelNumbers + levelNumber
        val isMastered = scoreEarned >= 85
        val newMastered = if (isMastered) current.masteredLevelNumbers + levelNumber else current.masteredLevelNumbers
        val newHighestUnlocked = maxOf(current.highestUnlockedLevel, levelNumber + 1)
        val previousScore = current.levelScores[levelNumber]
        val newScores = current.levelScores + (levelNumber to maxOf(scoreEarned, previousScore ?: 0))
        val currentSkillRating = current.skillRatings[skillDeveloped] ?: 20
        val newSkillRating = minOf(100, currentSkillRating + (scoreEarned / 5))
        val newSkills = current.skillRatings + (skillDeveloped to newSkillRating)
        val newTotalHints = current.hintsUsedTotal + hintsUsedCount
        // Only award XP delta if replaying a completed level to prevent duplicate XP exploit
        val xpGain = if (previousScore == null) scoreEarned else maxOf(0, scoreEarned - previousScore)
        val newXp = current.totalDiscernmentXP + xpGain

        val updated = current.copy(
            highestUnlockedLevel = newHighestUnlocked,
            completedLevelNumbers = newCompleted,
            masteredLevelNumbers = newMastered,
            levelScores = newScores,
            skillRatings = newSkills,
            hintsUsedTotal = newTotalHints,
            totalDiscernmentXP = newXp
        )

        _playerProgress.value = updated

        // Persist
        prefs.edit().apply {
            putInt(KEY_HIGHEST_UNLOCKED, newHighestUnlocked)
            putStringSet(KEY_COMPLETED_LEVELS, newCompleted.map { it.toString() }.toSet())
            putStringSet(KEY_MASTERED_LEVELS, newMastered.map { it.toString() }.toSet())
            putInt(KEY_HINTS_USED, newTotalHints)
            putInt(KEY_TOTAL_XP, newXp)
            putInt("${KEY_LEVEL_SCORE_PREFIX}$levelNumber", newScores[levelNumber] ?: scoreEarned)
            putInt("${KEY_SKILL_RATING_PREFIX}${skillDeveloped.name}", newSkillRating)
            apply()
        }
    }

    fun recordDailyBereanCompleted(dateKey: String, xpEarned: Int) {
        val current = _playerProgress.value
        val newDates = current.dailyBereanCompletedDates + dateKey
        val newXp = current.totalDiscernmentXP + xpEarned
        val updated = current.copy(
            dailyBereanCompletedDates = newDates,
            totalDiscernmentXP = newXp
        )
        _playerProgress.value = updated
        prefs.edit().apply {
            putStringSet(KEY_DAILY_BEREAN_DATES, newDates)
            putInt(KEY_TOTAL_XP, newXp)
            apply()
        }
    }

    fun isFirstRun(): Boolean {
        return prefs.getBoolean(KEY_FIRST_RUN, true)
    }

    fun setFirstRunCompleted() {
        prefs.edit().putBoolean(KEY_FIRST_RUN, false).apply()
    }

    fun saveUserFeedback(levelNumber: Int, feeling: String, optionalNote: String? = null) {
        val count = prefs.getInt("feedback_count", 0) + 1
        prefs.edit().apply {
            putInt("feedback_count", count)
            putString("feedback_${count}_lvl", levelNumber.toString())
            putString("feedback_${count}_feeling", feeling)
            putString("feedback_${count}_note", optionalNote ?: "")
            apply()
        }
    }

    fun saveFlagConcern(levelNumber: Int, concernType: String, description: String) {
        val count = prefs.getInt("flag_count", 0) + 1
        prefs.edit().apply {
            putInt("flag_count", count)
            putString("flag_${count}_lvl", levelNumber.toString())
            putString("flag_${count}_type", concernType)
            putString("flag_${count}_desc", description)
            apply()
        }
    }

    fun saveTransferTestDraft(draft: TransferTestDraft) {
        prefs.edit().apply {
            putString(KEY_TRANSFER_CLAIM, draft.claimInput)
            putStringSet(KEY_TRANSFER_TERMS, draft.selectedKeyTerms)
            putString(KEY_TRANSFER_CUSTOM_TERM, draft.customTermInput)
            putString(KEY_TRANSFER_EVIDENCE, draft.evidenceInput)
            putString(KEY_TRANSFER_CONTEXT, draft.contextInput)
            putString(KEY_TRANSFER_ASSUMPTIONS, draft.assumptionsInput)
            putString(KEY_TRANSFER_STEELMAN, draft.steelmanInput)
            putString(KEY_TRANSFER_COUNTERCASE, draft.countercaseInput)
            putString(KEY_TRANSFER_CONCLUSION, draft.conclusionCategory)
            putString(KEY_TRANSFER_NEXT_STEP, draft.nextStepInput)
            apply()
        }
    }

    fun loadTransferTestDraft(): TransferTestDraft {
        return TransferTestDraft(
            claimInput = prefs.getString(KEY_TRANSFER_CLAIM, "") ?: "",
            selectedKeyTerms = prefs.getStringSet(KEY_TRANSFER_TERMS, emptySet()) ?: emptySet(),
            customTermInput = prefs.getString(KEY_TRANSFER_CUSTOM_TERM, "") ?: "",
            evidenceInput = prefs.getString(KEY_TRANSFER_EVIDENCE, "") ?: "",
            contextInput = prefs.getString(KEY_TRANSFER_CONTEXT, "") ?: "",
            assumptionsInput = prefs.getString(KEY_TRANSFER_ASSUMPTIONS, "") ?: "",
            steelmanInput = prefs.getString(KEY_TRANSFER_STEELMAN, "") ?: "",
            countercaseInput = prefs.getString(KEY_TRANSFER_COUNTERCASE, "") ?: "",
            conclusionCategory = prefs.getString(KEY_TRANSFER_CONCLUSION, "") ?: "",
            nextStepInput = prefs.getString(KEY_TRANSFER_NEXT_STEP, "") ?: ""
        )
    }

    fun clearTransferTestDraft() {
        prefs.edit().apply {
            remove(KEY_TRANSFER_CLAIM)
            remove(KEY_TRANSFER_TERMS)
            remove(KEY_TRANSFER_CUSTOM_TERM)
            remove(KEY_TRANSFER_EVIDENCE)
            remove(KEY_TRANSFER_CONTEXT)
            remove(KEY_TRANSFER_ASSUMPTIONS)
            remove(KEY_TRANSFER_STEELMAN)
            remove(KEY_TRANSFER_COUNTERCASE)
            remove(KEY_TRANSFER_CONCLUSION)
            remove(KEY_TRANSFER_NEXT_STEP)
            apply()
        }
    }

    fun saveLatestDossierJson(jsonString: String) {
        prefs.edit().putString(KEY_LATEST_DOSSIER_JSON, jsonString).apply()
    }

    fun loadLatestDossierJson(): String? {
        return prefs.getString(KEY_LATEST_DOSSIER_JSON, null)
    }

    fun clearLatestDossier() {
        prefs.edit().remove(KEY_LATEST_DOSSIER_JSON).apply()
    }

    fun resetProgress() {
        prefs.edit().clear().apply()
        _playerProgress.value = loadProgress()
    }

    companion object {
        private const val KEY_HIGHEST_UNLOCKED = "highest_unlocked_level"
        private const val KEY_COMPLETED_LEVELS = "completed_levels"
        private const val KEY_MASTERED_LEVELS = "mastered_levels"
        private const val KEY_HINTS_USED = "hints_used"
        private const val KEY_TOTAL_XP = "total_xp"
        private const val KEY_FIRST_RUN = "first_run"
        private const val KEY_DAILY_BEREAN_DATES = "daily_berean_dates"
        private const val KEY_LEVEL_SCORE_PREFIX = "level_score_"
        private const val KEY_SKILL_RATING_PREFIX = "skill_rating_"

        // Level 12 Draft persistence keys
        private const val KEY_TRANSFER_CLAIM = "draft_transfer_claim"
        private const val KEY_TRANSFER_TERMS = "draft_transfer_terms"
        private const val KEY_TRANSFER_CUSTOM_TERM = "draft_transfer_custom_term"
        private const val KEY_TRANSFER_EVIDENCE = "draft_transfer_evidence"
        private const val KEY_TRANSFER_CONTEXT = "draft_transfer_context"
        private const val KEY_TRANSFER_ASSUMPTIONS = "draft_transfer_assumptions"
        private const val KEY_TRANSFER_STEELMAN = "draft_transfer_steelman"
        private const val KEY_TRANSFER_COUNTERCASE = "draft_transfer_countercase"
        private const val KEY_TRANSFER_CONCLUSION = "draft_transfer_conclusion"
        private const val KEY_TRANSFER_NEXT_STEP = "draft_transfer_next_step"

        // Deep Lens Canonical Dossier persistence key
        private const val KEY_LATEST_DOSSIER_JSON = "latest_investigation_dossier_json"
    }
}
