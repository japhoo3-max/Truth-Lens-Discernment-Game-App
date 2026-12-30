package com.example.core.model

enum class DiscernmentSkill(
    val title: String,
    val description: String
) {
    CLAIM_CLARITY("Claim Clarity", "Isolating the exact proposition being argued"),
    DEFINITION("Definition & Terms", "Clarifying ambiguous or loaded terminology"),
    CONTEXT("Contextual Reading", "Examining surrounding textual and historical context"),
    EVIDENCE("Evidence Evaluation", "Distinguishing assertions from documented facts"),
    ASSUMPTION_DETECTION("Assumption Detection", "Finding the unstated bridges in arguments"),
    ARGUMENT_ANALYSIS("Argument Analysis", "Deconstructing premises and logical flow"),
    STEELMAN("Steelman Fairness", "Representing the strongest reasonable opposing case"),
    COUNTERCASE("Countercase", "Addressing actual points rather than caricatures"),
    CONFIDENCE_CALIBRATION("Confidence Calibration", "Aligning subjective certainty with actual evidence"),
    INDEPENDENCE("Independent Reasoning", "Testing claims without relying on authority appeals")
}

enum class ProgressionTier(
    val title: String,
    val levelThreshold: Int,
    val description: String
) {
    HEARER("Hearer", 0, "Learning to pause and listen to the exact words spoken."),
    OBSERVER("Observer", 1, "Beginning to distinguish claims from opinions and observations."),
    EXAMINER("Examiner", 3, "Peeling composite assertions and identifying missing definitions."),
    TESTER("Tester", 6, "Cross-examining evidence, context, and historical grounding."),
    DISCERNER("Discerner", 9, "Constructing steelman arguments and detecting subtle assumptions."),
    TEACHER("Teacher", 11, "Navigating countercases and calibrated confidence with clarity."),
    BEREAN("Berean", 12, "Independently examining all claims with diligence, wisdom, and humility.")
}

enum class StatementClassification(
    val label: String,
    val description: String
) {
    CLAIM("Claim", "A statement asserting a fact or truth that can be tested with evidence"),
    OPINION("Opinion", "A personal preference, taste, or subjective value judgment"),
    OBSERVATION("Observation", "A direct description of an observable event, quote, or documented text"),
    QUESTION("Question", "An inquiry or probe; does not make an assertion of truth"),
    INFERENCE("Inference", "A conclusion deduced from facts or premises, but not stated explicitly"),
    UNKNOWN("Unknown / Unverified", "Requires further information before it can be classified")
}

enum class ConfidenceLevel(
    val score: Int,
    val label: String
) {
    VERY_UNCERTAIN(1, "Very uncertain"),
    SOMEWHAT_UNCERTAIN(2, "Somewhat uncertain"),
    MODERATELY_CONFIDENT(3, "Moderately confident"),
    VERY_CONFIDENT(4, "Very confident"),
    NEARLY_CERTAIN(5, "Nearly certain")
}

enum class IDontKnowReason(
    val label: String,
    val explanation: String
) {
    INSUFFICIENT_EVIDENCE("Insufficient Evidence", "There is not enough verifiable data to draw a conclusion."),
    COMPETING_INTERPRETATIONS("Competing Interpretations", "Multiple reasonable textual interpretations exist."),
    UNCLEAR_DEFINITIONS("Unclear Definitions", "Key terminology is ambiguous or shifting."),
    INCOMPLETE_CONTEXT("Incomplete Context", "Vital historical, canonical, or situational context is missing."),
    UNVERIFIED_SOURCE("Source Cannot Be Verified", "The attributed quote or document cannot be confirmed."),
    HISTORICAL_UNCERTAINTY("Historical Uncertainty", "Historical consensus remains divided or undocumented.")
}
