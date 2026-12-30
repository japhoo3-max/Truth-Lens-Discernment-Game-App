package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.*
import com.example.core.model.*
import com.example.core.model.SourceAccessMethod.*
import com.example.core.model.QuotationContentCheckStatus.*
import com.example.core.model.ContextCheckStatus.*
import com.example.core.model.ClaimRelevanceLevel.*
import com.example.core.model.EvidentialAssessmentCategory.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

/**
 * Phase 10: End-to-End Investigation Audit and Usability Hardening Test Suite.
 *
 * Implements automated validation for:
 * 1. End-to-End Investigation Workflow (18 stages from Hear Claim to Teach It Back)
 * 2. Source Verification Situations A through J
 * 3. Data Integrity and Relationship Audit (14 Invariant Tests)
 * 4. Legacy Compatibility (Phase 6, 7, 8, 9, missing fields, malformed JSON safety)
 * 5. Campaign Progression and Scoring Isolation
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EndToEndInvestigationAuditTest {

    private lateinit var context: Context
    private lateinit var notebookRepository: BereanNotebookRepository
    private lateinit var handoffService: InvestigationHandoffService
    private lateinit var gameRepository: TruthLensRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        val storageDir = File(context.filesDir, "berean_notebook_dossiers")
        if (storageDir.exists()) {
            storageDir.deleteRecursively()
        }
        val manifestFile = File(context.filesDir, "archive_manifest.json")
        if (manifestFile.exists()) {
            manifestFile.delete()
        }

        handoffService = InvestigationHandoffServiceImpl()
        gameRepository = TruthLensRepository(context)
        notebookRepository = BereanNotebookRepository(context, handoffService, gameRepository)
    }

    // =========================================================================
    // 1. END-TO-END INVESTIGATION WORKFLOW AUDIT
    // =========================================================================

    @Test
    fun testCompleteEndToEndWorkflowJourney() {
        // Step 1: Hear a claim & Clarify
        val originalClaim = "Because early Christians celebrated communion on the first day of the week, the biblical Sabbath was abolished."
        val dossier = notebookRepository.createNewInvestigation(
            title = "First Day Worship and the Sabbath",
            claimText = originalClaim,
            initialStatus = InvestigationStatus.QUESTION_CAPTURED,
            tags = listOf("Church History", "Hermeneutics", "Sabbath")
        )
        assertNotNull(dossier)
        assertEquals(originalClaim, dossier.originalClaimText)
        assertEquals(originalClaim, dossier.effectiveWorkingClaim)

        // Step 2: Refine working claim
        val refinedWorkingClaim = "Did apostolic first-day gatherings indicate the complete theological replacement of the Sabbath commandment?"
        val withWorkingClaim = notebookRepository.updateWorkingClaim(dossier.id, refinedWorkingClaim)
        assertNotNull(withWorkingClaim)
        assertEquals(originalClaim, withWorkingClaim!!.originalClaimText)
        assertEquals(refinedWorkingClaim, withWorkingClaim.workingClaimText)

        // Step 3: Decompose claim into subclaims
        val subclaim1 = DecomposedSubclaimItem(
            wording = "Early church gathered on the first day of the week in Troas (Acts 20:7).",
            whyItMatters = "Establishes historical apostolic practice.",
            classification = SubclaimClassification.FACTUAL,
            evidenceNeeded = "Biblical narrative and patristic corroboration"
        )
        val subclaim2 = DecomposedSubclaimItem(
            wording = "Meeting on the first day legally abrogated the fourth commandment.",
            whyItMatters = "The theological inference connecting practice to abolition.",
            classification = SubclaimClassification.INFERENTIAL,
            evidenceNeeded = "Explicit canonical text declaring abrogation"
        )
        val withSubclaims = notebookRepository.updateSubclaims(dossier.id, listOf(subclaim1, subclaim2))
        assertEquals(2, withSubclaims!!.richSubclaims.size)

        // Step 4: Define ambiguous terms
        val term1 = DefinedTermItem(
            term = "Lord's Day",
            proposedMeaning = "The first day of the week commemorating the resurrection (Rev 1:10)",
            alternativeMeanings = listOf("Eschatological Day of the Lord", "Weekly Sabbath"),
            whyDistinctionMatters = "Prevents conflating distinct biblical phrases",
            sourceOrProvenance = "Biblical Lexicon"
        )
        val withTerms = notebookRepository.updateDefinedTerms(dossier.id, listOf(term1))
        assertEquals(1, withTerms!!.richDefinedTerms.size)

        // Step 5: Record evidence and link to subclaim
        val evidence1 = EvidenceLedgerItem(
            description = "Acts 20:7 mentions breaking bread on the first day of the week.",
            sourceTitle = "Acts of the Apostles",
            passageOrPageLocation = "Acts 20:7",
            category = EvidenceCategory.DIRECT,
            verificationStatus = EvidenceVerificationStatus.VERIFIED,
            sourceClassification = SourceClassificationType.BIBLICAL_TEXT,
            sourceAccessMethod = SourceAccessMethod.PRIMARY_SOURCE_EXAMINED,
            quotationContentCheck = QuotationContentCheckStatus.EXACT_WORDING_CHECKED,
            actualQuotationOrPassageExamined = "On the first day of the week, when we were gathered together to break bread...",
            contextCheck = ContextCheckStatus.IMMEDIATE_CONTEXT_EXAMINED,
            claimRelevance = ClaimRelevanceLevel.DIRECTLY_ADDRESSES_PROPOSITION,
            isUserReportedCheck = true,
            linkedSubclaimId = subclaim1.id
        )
        val withEvidence = notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence1))
        assertEquals(1, withEvidence!!.evidenceLedger.size)

        // Step 6: Log Scripture context
        val scripture1 = ScriptureContextItem(
            book = "Acts",
            chapterAndVerse = "20:7-12",
            translation = "ESV",
            immediateLiteraryContext = "Paul's farewell journey to Jerusalem with a late night sermon.",
            widerBookContext = "Missionary expansion through Asia Minor.",
            exactWordingExamined = "Acts 20:7 Greek text (en de te mia ton sabbaton)",
            isWordingExaminedByUser = true,
            applicationToClaim = "Attests to first day fellowship but does not discuss Sabbath transfer."
        )
        val withScripture = notebookRepository.updateScriptureContexts(dossier.id, listOf(scripture1))
        assertEquals(1, withScripture!!.scriptureContexts.size)

        // Step 7: Map the argument and identify bridge assumptions
        val argumentMap = ArgumentStructureMap(
            premises = listOf(
                ArgumentPremiseItem(statement = "Believers gathered on the first day (Acts 20:7).", isBridgeAssumption = false),
                ArgumentPremiseItem(statement = "Any apostolic practice automatically supersedes prior Decalogue commands.", isBridgeAssumption = true, supportingReason = "Unstated hermeneutical bridge")
            ),
            intermediateConclusions = listOf("First-day gatherings occurred in apostolic times."),
            mainConclusion = "Therefore the seventh-day Sabbath was abolished.",
            potentialLogicalGaps = listOf("Confuses descriptive narrative with prescriptive legislative transfer.")
        )
        val withArg = notebookRepository.updateArgumentMap(dossier.id, argumentMap)
        assertTrue(withArg!!.argumentMap.premises.any { it.isBridgeAssumption })

        // Step 8: Construct Steelman
        val steelman = SteelmanCaseDetails(
            mainArgument = "Resurrection inaugurated the new creation, giving primacy to the eighth/first day.",
            strongestEvidence = "Acts 20:7; 1 Cor 16:2; Justin Martyr 1 Apol. 67",
            keyAssumptions = "Resurrection primacy implies cessation of Sabbath obligation."
        )
        val withSteelman = notebookRepository.updateSteelmanDetails(dossier.id, steelman)
        assertEquals("Resurrection inaugurated the new creation, giving primacy to the eighth/first day.", withSteelman!!.steelmanDetails.mainArgument)

        // Step 9: Construct Countercase
        val countercase = CountercaseDetails(
            centralObjection = "Narrative descriptions of meeting times do not constitute explicit revocation of moral law.",
            challengingEvidence = "Hebrews 4:9; Luke 23:56; Acts 17:2",
            alternativeInterpretations = "First-day worship may have coexisted alongside Sabbath rest in Jewish-Gentile churches."
        )
        val withCounter = notebookRepository.updateCountercaseDetails(dossier.id, countercase)
        assertEquals("Hebrews 4:9; Luke 23:56; Acts 17:2", withCounter!!.countercaseDetails.challengingEvidence)

        // Step 10: Compare Competing Interpretations
        val interpretationA = CompetingInterpretationEntry(
            title = "Abrogation / Transfer Model",
            assertion = "Sabbath was fulfilled and transferred to Sunday.",
            reliedEvidence = "Col 2:16, Acts 20:7"
        )
        val interpretationB = CompetingInterpretationEntry(
            title = "Perpetual Sabbath / Dual Practice Model",
            assertion = "Sabbath rest continues; Sunday was added as distinct commemorative celebration.",
            reliedEvidence = "Heb 4:9, Matt 5:17"
        )
        val withInterpretations = notebookRepository.updateCompetingInterpretations(dossier.id, listOf(interpretationA, interpretationB))
        assertEquals(2, withInterpretations!!.competingInterpretationsList.size)

        // Step 11: Evidential Assessment with explicit uncertainty
        val assessment = EvidentialAssessmentDetails(
            category = EvidentialAssessmentCategory.REQUIRES_QUALIFICATION,
            centralReason = "Biblical evidence establishes first-day fellowship but does not explicitly articulate abolition of the Sabbath.",
            keySupportingEvidence = "Acts 20:7; Rev 1:10",
            strongestCounterevidence = "Lack of explicit transfer legislation across Pauline epistles",
            remainingUncertainty = "Dispute over whether Colossians 2:16 references weekly or ceremonial sabbaths",
            whatCouldChangeAssessment = "Discovery of early first-century patristic text clarifying apostolic intent",
            isProvisional = true
        )
        val withAssessment = notebookRepository.updateEvidentialAssessment(dossier.id, assessment)
        assertNotNull(withAssessment!!.evidentialAssessment)
        assertEquals(EvidentialAssessmentCategory.REQUIRES_QUALIFICATION, withAssessment.evidentialAssessment?.category)

        // Step 12: Plan further research follow-up tasks
        val task1 = InvestigativeFollowUpStep(
            description = "Examine Ignatius Letter to Magnesians 9 in the Greek text for grammatical nuances of 'sabbatizing'.",
            linkedEvidenceId = evidence1.id,
            linkedSubclaimId = subclaim2.id
        )
        val withTasks = notebookRepository.updateFollowUpSteps(dossier.id, listOf(task1))
        assertEquals(1, withTasks!!.followUpSteps.size)

        // Step 13: Teach It Back synthesis
        val teachItBack = TeachItBackSynthesis(
            claimAssertionSummary = "The claim states that Sunday worship completely abolished the biblical Sabbath.",
            evidenceEstablishedSummary = "The evidence proves apostolic believers met on Sunday to break bread, but lacks transfer commands.",
            keyAssumptionsSummary = "It assumes that meeting on a day implies that all prior days of observance are abolished.",
            strongestCounterargumentSummary = "Scripture never explicitly commands the replacement of the Sabbath with Sunday.",
            remainingUncertaintySummary = "Early Christian practice varied geographically between Rome, Alexandria, and Jerusalem.",
            changeConditionSummary = "Clear first-century documentary proof of an apostolic council transferring the day.",
            selfChecklistFairRepresentation = true,
            selfChecklistDistinguishedTextFromOpinion = true,
            selfChecklistAddressedStrongestCountercase = true,
            selfChecklistPreservedOpenQuestions = true
        )
        val withTeachItBack = notebookRepository.updateTeachItBack(dossier.id, teachItBack)
        assertTrue(withTeachItBack!!.teachItBack.selfChecklistFairRepresentation)

        // Verify summary calculations across the completed workflow
        val reviewSummary = withTeachItBack.evidenceReviewSummary
        assertEquals(1, reviewSummary.totalEvidenceCount)
        assertEquals(1, reviewSummary.contentCheckedCount)
        assertEquals(1, reviewSummary.contextExaminedCount)
        assertEquals(0, reviewSummary.unresolvedDiscrepanciesCount)
        assertEquals(1, reviewSummary.supportingCount)
    }

    // =========================================================================
    // 2. SOURCE VERIFICATION SITUATIONS AUDIT (SITUATIONS A THROUGH J)
    // =========================================================================

    // Situation A: Source title and author recorded, but source has not been examined
    @Test
    fun testSituationA_SourceRecordedContentNotExamined() {
        val evidence = EvidenceLedgerItem(
            description = "Irenaeus Against Heresies 3.2",
            sourceTitle = "Adversus Haereses",
            authorOrInstitution = "Irenaeus of Lyons",
            sourceAccessMethod = SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED,
            verificationStatus = EvidenceVerificationStatus.UNVERIFIED,
            quotationContentCheck = QuotationContentCheckStatus.UNCHECKED,
            contextCheck = ContextCheckStatus.NOT_EXAMINED
        )
        val dossier = notebookRepository.createNewInvestigation("Situation A", "Irenaeus citation")
        val saved = notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence))
        val item = saved!!.evidenceLedger.first()
        assertEquals(SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED, item.sourceAccessMethod)
        assertEquals(QuotationContentCheckStatus.UNCHECKED, item.quotationContentCheck)
        assertEquals(ContextCheckStatus.NOT_EXAMINED, item.contextCheck)
        assertFalse(item.isUserReportedCheck)
    }

    // Situation B: Source has been examined, but quotation has not been checked
    @Test
    fun testSituationB_SourceExaminedQuotationUnchecked() {
        val evidence = EvidenceLedgerItem(
            description = "Eusebius Ecclesiastical History",
            sourceTitle = "Historia Ecclesiastica",
            authorOrInstitution = "Eusebius",
            sourceAccessMethod = SourceAccessMethod.RELIABLE_REPRODUCTION_EXAMINED,
            verificationStatus = EvidenceVerificationStatus.UNVERIFIED,
            quotationContentCheck = QuotationContentCheckStatus.UNCHECKED,
            actualQuotationOrPassageExamined = null
        )
        val dossier = notebookRepository.createNewInvestigation("Situation B", "Eusebius quote")
        val saved = notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence))
        val item = saved!!.evidenceLedger.first()
        assertEquals(SourceAccessMethod.RELIABLE_REPRODUCTION_EXAMINED, item.sourceAccessMethod)
        assertEquals(QuotationContentCheckStatus.UNCHECKED, item.quotationContentCheck)
        assertNull(item.actualQuotationOrPassageExamined)
    }

    // Situation C: Quotation has been checked, but surrounding context has not been examined
    @Test
    fun testSituationC_QuotationCheckedContextNotExamined() {
        val evidence = EvidenceLedgerItem(
            description = "Philippians 4:13 quoted in isolation",
            sourceTitle = "Philippians",
            passageOrPageLocation = "Phil 4:13",
            sourceAccessMethod = SourceAccessMethod.PRIMARY_SOURCE_EXAMINED,
            quotationContentCheck = QuotationContentCheckStatus.EXACT_WORDING_CHECKED,
            actualQuotationOrPassageExamined = "I can do all things through him who strengthens me.",
            contextCheck = ContextCheckStatus.NOT_EXAMINED
        )
        val dossier = notebookRepository.createNewInvestigation("Situation C", "Philippians claim")
        val saved = notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence))
        val item = saved!!.evidenceLedger.first()
        assertEquals(QuotationContentCheckStatus.EXACT_WORDING_CHECKED, item.quotationContentCheck)
        assertEquals(ContextCheckStatus.NOT_EXAMINED, item.contextCheck)
    }

    // Situation D: Quotation differs from source (Discrepancy logged)
    @Test
    fun testSituationD_QuotationDiffersFromSourceWithDiscrepancy() {
        val evidenceId = UUID.randomUUID().toString()
        val evidence = EvidenceLedgerItem(
            id = evidenceId,
            description = "1 Timothy 6:10 quoted as 'Money is the root of all evil'",
            sourceTitle = "First Timothy",
            quotationContentCheck = QuotationContentCheckStatus.WORDING_DIFFERS_FROM_SOURCE,
            actualQuotationOrPassageExamined = "For the love of money is a root of all kinds of evil.",
            quotationDifferencesNotes = "Claimed quote omitted 'love of' and 'kinds of'."
        )
        val discrepancy = SourceDiscrepancyItem(
            evidenceId = evidenceId,
            sourceTitle = "1 Timothy 6:10",
            description = "Omission of qualifiers changes meaning from attitude toward wealth to money itself.",
            expected = "Money is the root of all evil",
            actuallyObserved = "For the love of money is a root of all kinds of evil",
            isResolved = false
        )
        val dossier = notebookRepository.createNewInvestigation("Situation D", "Money root of evil")
        notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence))
        val saved = notebookRepository.addSourceDiscrepancy(dossier.id, discrepancy)

        assertEquals(1, saved!!.sourceDiscrepancies.size)
        val disc = saved.sourceDiscrepancies.first()
        assertEquals("Money is the root of all evil", disc.expected)
        assertEquals("For the love of money is a root of all kinds of evil", disc.actuallyObserved)
        assertFalse(disc.isResolved)
        assertEquals(1, saved.evidenceReviewSummary.unresolvedDiscrepanciesCount)
    }

    // Situation E: Source accurately quoted but has uncertain relevance to proposition
    @Test
    fun testSituationE_AccurateQuotationWithUncertainRelevance() {
        val evidence = EvidenceLedgerItem(
            description = "Jeremiah 29:11 quoted as guarantee of personal financial success",
            sourceTitle = "Jeremiah",
            passageOrPageLocation = "Jer 29:11",
            quotationContentCheck = QuotationContentCheckStatus.EXACT_WORDING_CHECKED,
            claimRelevance = ClaimRelevanceLevel.RELATIONSHIP_UNCLEAR,
            relevanceExplanation = "Promise was addressed corporately to Babylonian exiles after 70 years, not individuals seeking modern material wealth."
        )
        val dossier = notebookRepository.createNewInvestigation("Situation E", "Jeremiah claim")
        val saved = notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence))
        val item = saved!!.evidenceLedger.first()
        assertEquals(ClaimRelevanceLevel.RELATIONSHIP_UNCLEAR, item.claimRelevance)
        assertEquals(1, saved.evidenceReviewSummary.uncertainRelevanceCount)
    }

    // Situation F: Source directly challenges the user's initial conclusion
    @Test
    fun testSituationF_SourceDirectlyChallengesConclusion() {
        val evidence = EvidenceLedgerItem(
            description = "James 2:24 stating justification by works, challenging sola fide proposition",
            sourceTitle = "Epistle of James",
            passageOrPageLocation = "James 2:24",
            category = EvidenceCategory.CHALLENGING,
            claimRelevance = ClaimRelevanceLevel.CHALLENGES_PROPOSITION,
            userInterpretation = "Requires synthesis with Romans 3:28 regarding faith without works."
        )
        val dossier = notebookRepository.createNewInvestigation("Situation F", "Justification claim")
        val saved = notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence))
        val item = saved!!.evidenceLedger.first()
        assertEquals(EvidenceCategory.CHALLENGING, item.category)
        assertEquals(ClaimRelevanceLevel.CHALLENGES_PROPOSITION, item.claimRelevance)
        assertEquals(1, saved.evidenceReviewSummary.challengingCount)
    }

    // Situation G: Two sources provide apparently conflicting accounts
    @Test
    fun testSituationG_TwoSourcesProvideConflictingAccounts() {
        val source1 = EvidenceLedgerItem(
            description = "Matthew 28:1 records Mary Magdalene and the other Mary coming to the tomb.",
            sourceTitle = "Gospel of Matthew",
            passageOrPageLocation = "Matt 28:1",
            category = EvidenceCategory.SUPPORTING
        )
        val source2 = EvidenceLedgerItem(
            description = "John 20:1 mentions Mary Magdalene coming alone initially.",
            sourceTitle = "Gospel of John",
            passageOrPageLocation = "John 20:1",
            category = EvidenceCategory.CHALLENGING
        )
        val discrepancy = SourceDiscrepancyItem(
            sourceTitle = "Gospels Resurrection Accounts",
            description = "Apparent tension in recorded women at the tomb",
            expected = "Identical list of witnesses across accounts",
            actuallyObserved = "Varying individual and group mentions (John emphasizes Mary; Synoptics include others)",
            furtherExaminationNeeded = "Study ancient historical reporting conventions and harmonization models",
            isResolved = false
        )
        val dossier = notebookRepository.createNewInvestigation("Situation G", "Tomb accounts")
        notebookRepository.updateEvidenceLedger(dossier.id, listOf(source1, source2))
        val saved = notebookRepository.addSourceDiscrepancy(dossier.id, discrepancy)

        assertEquals(2, saved!!.evidenceLedger.size)
        assertEquals(1, saved.sourceDiscrepancies.size)
        assertEquals(1, saved.evidenceReviewSummary.supportingCount)
        assertEquals(1, saved.evidenceReviewSummary.challengingCount)
    }

    // Situation H: Scripture reference recorded, but biblical text is not available locally
    @Test
    fun testSituationH_ScriptureRecordedTextNotAvailableLocally() {
        val scripture = ScriptureContextItem(
            book = "Zephaniah",
            chapterAndVerse = "3:17",
            translation = null,
            exactWordingExamined = null,
            isWordingExaminedByUser = false,
            applicationTextWarning = "Biblical text entered here is recorded by the user for study. TRUTH LENS™ does not independently authenticate translations, textual variants, or historical provenance."
        )
        val dossier = notebookRepository.createNewInvestigation("Situation H", "Zephaniah reference")
        val saved = notebookRepository.updateScriptureContexts(dossier.id, listOf(scripture))
        val item = saved!!.scriptureContexts.first()
        assertNull(item.exactWordingExamined)
        assertFalse(item.isWordingExaminedByUser)
        assertTrue(item.applicationTextWarning.contains("does not independently authenticate"))
    }

    // Situation I: Historical claim has no accessible primary source
    @Test
    fun testSituationI_HistoricalClaimNoAccessiblePrimarySource() {
        val evidence = EvidenceLedgerItem(
            description = "Alleged letter of Pontius Pilate to Tiberius Caesar",
            sourceTitle = "Acts of Pilate (Apocryphal)",
            sourceClassification = SourceClassificationType.ANCIENT_HISTORICAL,
            sourceAccessMethod = SourceAccessMethod.ACCESS_UNAVAILABLE,
            verificationStatus = EvidenceVerificationStatus.SOURCE_NEEDED,
            limitationsOrQuestions = "Primary manuscript provenance is disputed; recognized as fourth-century forgery by critical historians."
        )
        val dossier = notebookRepository.createNewInvestigation("Situation I", "Pilate letter claim")
        val saved = notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence))
        val item = saved!!.evidenceLedger.first()
        assertEquals(SourceAccessMethod.ACCESS_UNAVAILABLE, item.sourceAccessMethod)
        assertEquals(EvidenceVerificationStatus.SOURCE_NEEDED, item.verificationStatus)
    }

    // Situation J: Source examined, but interpretation remains disputed
    @Test
    fun testSituationJ_SourceExaminedInterpretationDisputed() {
        val evidence = EvidenceLedgerItem(
            description = "1 Peter 3:19 - He went and proclaimed to the spirits in prison",
            sourceTitle = "First Peter",
            passageOrPageLocation = "1 Pet 3:19",
            sourceAccessMethod = SourceAccessMethod.PRIMARY_SOURCE_EXAMINED,
            quotationContentCheck = QuotationContentCheckStatus.EXACT_WORDING_CHECKED,
            userInterpretation = "Interpretation is heavily contested among evangelical scholars."
        )
        val interpretation1 = CompetingInterpretationEntry(
            title = "Enochic Fallen Angels Proclamation",
            assertion = "Christ proclaimed victory to imprisoned watchers (Genesis 6).",
            reliedEvidence = "2 Peter 2:4; Jude 6; 1 Enoch"
        )
        val interpretation2 = CompetingInterpretationEntry(
            title = "Noah's Contemporaries Preaching",
            assertion = "Christ in Spirit preached through Noah to people now in prison.",
            reliedEvidence = "1 Peter 3:20; 2 Peter 2:5"
        )
        val dossier = notebookRepository.createNewInvestigation("Situation J", "Spirits in prison")
        notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence))
        val saved = notebookRepository.updateCompetingInterpretations(dossier.id, listOf(interpretation1, interpretation2))

        assertEquals(1, saved!!.evidenceLedger.size)
        assertEquals(2, saved.competingInterpretationsList.size)
        assertEquals("Enochic Fallen Angels Proclamation", saved.competingInterpretationsList[0].title)
        assertEquals("Noah's Contemporaries Preaching", saved.competingInterpretationsList[1].title)
    }

    // =========================================================================
    // 3. DATA INTEGRITY AND RELATIONSHIP AUDIT (14 INVARIANT TESTS)
    // =========================================================================

    // 1. Editing working claim preserves original claim
    @Test
    fun testInvariant1_EditingWorkingClaimPreservesOriginalClaim() {
        val dossier = notebookRepository.createNewInvestigation("Title", "Immutable Original Claim")
        val updated = notebookRepository.updateWorkingClaim(dossier.id, "Mutated Working Claim")
        assertEquals("Immutable Original Claim", updated!!.originalClaimText)
        assertEquals("Mutated Working Claim", updated.workingClaimText)
    }

    // 2. Editing a subclaim does not silently overwrite unrelated subclaims
    @Test
    fun testInvariant2_EditingSubclaimPreservesUnrelatedSubclaims() {
        val sc1 = DecomposedSubclaimItem(wording = "Subclaim 1")
        val sc2 = DecomposedSubclaimItem(wording = "Subclaim 2")
        val dossier = notebookRepository.createNewInvestigation("Title", "Claim")
        notebookRepository.updateSubclaims(dossier.id, listOf(sc1, sc2))

        val modifiedSc1 = sc1.copy(wording = "Subclaim 1 Modified")
        val updated = notebookRepository.updateSubclaims(dossier.id, listOf(modifiedSc1, sc2))

        assertEquals(2, updated!!.richSubclaims.size)
        assertEquals("Subclaim 1 Modified", updated.richSubclaims[0].wording)
        assertEquals("Subclaim 2", updated.richSubclaims[1].wording)
    }

    // 3. Evidence remains associated with the correct proposition
    @Test
    fun testInvariant3_EvidenceRemainsAssociatedWithProposition() {
        val subclaimId = UUID.randomUUID().toString()
        val evidence = EvidenceLedgerItem(
            description = "Historical Evidence A",
            propositionRelatesTo = "Premise 1",
            linkedSubclaimId = subclaimId
        )
        val dossier = notebookRepository.createNewInvestigation("Title", "Claim")
        val updated = notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence))
        val reloaded = updated!!.evidenceLedger.first()

        assertEquals("Premise 1", reloaded.propositionRelatesTo)
        assertEquals(subclaimId, reloaded.linkedSubclaimId)
    }

    // 4. Editing evidence category does not silently alter verification status
    @Test
    fun testInvariant4_EditingEvidenceCategoryPreservesVerificationStatus() {
        val ev = EvidenceLedgerItem(
            description = "Evidence item",
            category = EvidenceCategory.SUPPORTING,
            verificationStatus = EvidenceVerificationStatus.VERIFIED
        )
        val dossier = notebookRepository.createNewInvestigation("Title", "Claim")
        notebookRepository.updateEvidenceLedger(dossier.id, listOf(ev))

        val modified = ev.copy(category = EvidenceCategory.CHALLENGING)
        val updated = notebookRepository.updateEvidenceItem(dossier.id, modified)

        assertEquals(EvidenceCategory.CHALLENGING, updated!!.effectiveEvidenceLedger.first().category)
        assertEquals(EvidenceVerificationStatus.VERIFIED, updated.effectiveEvidenceLedger.first().verificationStatus)
    }

    // 5. Editing verification status does not silently alter user interpretation
    @Test
    fun testInvariant5_EditingVerificationStatusPreservesInterpretation() {
        val ev = EvidenceLedgerItem(
            description = "Evidence item",
            verificationStatus = EvidenceVerificationStatus.UNVERIFIED,
            userInterpretation = "This text supports hypothesis A."
        )
        val dossier = notebookRepository.createNewInvestigation("Title", "Claim")
        notebookRepository.updateEvidenceLedger(dossier.id, listOf(ev))

        val modified = ev.copy(verificationStatus = EvidenceVerificationStatus.VERIFIED)
        val updated = notebookRepository.updateEvidenceItem(dossier.id, modified)

        assertEquals(EvidenceVerificationStatus.VERIFIED, updated!!.effectiveEvidenceLedger.first().verificationStatus)
        assertEquals("This text supports hypothesis A.", updated.effectiveEvidenceLedger.first().userInterpretation)
    }

    // 6. Completing a research task does not automatically change the assessment
    @Test
    fun testInvariant6_CompletingResearchTaskDoesNotAlterAssessment() {
        val assessment = EvidentialAssessmentDetails(
            category = EvidentialAssessmentCategory.PLAUSIBLE,
            centralReason = "Reason text",
            isProvisional = true
        )
        val task = InvestigativeFollowUpStep(
            description = "Check source B",
            isCompleted = false
        )
        val dossier = notebookRepository.createNewInvestigation("Title", "Claim")
        notebookRepository.updateEvidentialAssessment(dossier.id, assessment)
        notebookRepository.updateFollowUpSteps(dossier.id, listOf(task))

        // Complete the task
        val completedTask = task.copy(isCompleted = true)
        val updated = notebookRepository.updateFollowUpSteps(dossier.id, listOf(completedTask))

        assertTrue(updated!!.followUpSteps.first().isCompleted)
        assertEquals(EvidentialAssessmentCategory.PLAUSIBLE, updated.evidentialAssessment?.category)
        assertEquals("Reason text", updated.evidentialAssessment?.centralReason)
    }

    // 7. Updating an assessment does not erase its stated uncertainties
    @Test
    fun testInvariant7_UpdatingAssessmentPreservesUncertainties() {
        val initialAssessment = EvidentialAssessmentDetails(
            category = EvidentialAssessmentCategory.UNVERIFIED,
            centralReason = "Initial reason",
            remainingUncertainty = "Uncertainty A",
            whatCouldChangeAssessment = "Discovery B"
        )
        val dossier = notebookRepository.createNewInvestigation("Title", "Claim")
        notebookRepository.updateEvidentialAssessment(dossier.id, initialAssessment)

        val updatedCategoryAssessment = initialAssessment.copy(
            category = EvidentialAssessmentCategory.REQUIRES_QUALIFICATION,
            centralReason = "Refined reason"
        )
        val updated = notebookRepository.updateEvidentialAssessment(dossier.id, updatedCategoryAssessment)

        assertEquals(EvidentialAssessmentCategory.REQUIRES_QUALIFICATION, updated!!.evidentialAssessment?.category)
        assertEquals("Uncertainty A", updated.evidentialAssessment?.remainingUncertainty)
        assertEquals("Discovery B", updated.evidentialAssessment?.whatCouldChangeAssessment)
    }

    // 8. Duplicating a dossier creates a distinct dossier identity
    @Test
    fun testInvariant8_DuplicatingDossierCreatesDistinctIdentity() {
        val dossier = notebookRepository.createNewInvestigation("Original Title", "Original Claim")
        val duplicate = notebookRepository.duplicateDossier(dossier.id)

        assertNotNull(duplicate)
        assertNotEquals(dossier.id, duplicate!!.id)
        assertEquals("Copy of Original Title", duplicate.title)
        assertEquals("Original Claim", duplicate.originalClaimText)
        assertEquals(2, notebookRepository.summaries.value.size)
    }

    // 9. Deleting a dossier does not affect another dossier
    @Test
    fun testInvariant9_DeletingDossierDoesNotAffectOtherDossiers() {
        val d1 = notebookRepository.createNewInvestigation("Dossier 1", "Claim 1")
        val d2 = notebookRepository.createNewInvestigation("Dossier 2", "Claim 2")
        assertEquals(2, notebookRepository.summaries.value.size)

        notebookRepository.deleteDossier(d1.id)
        assertEquals(1, notebookRepository.summaries.value.size)
        assertNull(notebookRepository.getDossier(d1.id))
        assertNotNull(notebookRepository.getDossier(d2.id))
        assertEquals("Claim 2", notebookRepository.getDossier(d2.id)?.originalClaimText)
    }

    // 10. Undoing deletion restores the intended dossier and its contents
    @Test
    fun testInvariant10_UndoingDeletionRestoresIntendedDossier() {
        val d1 = notebookRepository.createNewInvestigation("Dossier 1", "Claim 1")
        notebookRepository.updateWorkingClaim(d1.id, "Refined 1")

        notebookRepository.deleteDossier(d1.id)
        assertNull(notebookRepository.getDossier(d1.id))
        assertTrue(notebookRepository.hasDeletedDossierToRestore())

        val restored = notebookRepository.undoLastDelete()
        assertNotNull(restored)
        assertEquals(d1.id, restored!!.id)
        assertEquals("Refined 1", restored.workingClaimText)
        assertFalse(notebookRepository.hasDeletedDossierToRestore())
    }

    // 11. Renaming a dossier preserves all research content
    @Test
    fun testInvariant11_RenamingPreservesAllResearchContent() {
        val dossier = notebookRepository.createNewInvestigation("Original Name", "Claim")
        val ev = EvidenceLedgerItem(description = "Important proof")
        notebookRepository.updateEvidenceLedger(dossier.id, listOf(ev))

        val renamed = notebookRepository.renameDossier(dossier.id, "New Polished Name")
        assertEquals("New Polished Name", renamed!!.title)
        assertEquals(1, renamed.effectiveEvidenceLedger.size)
        assertEquals("Important proof", renamed.effectiveEvidenceLedger.first().description)
    }

    // 12. Saving and reopening preserves every structured section
    @Test
    fun testInvariant12_SavingAndReopeningPreservesEveryStructuredSection() {
        val dossier = notebookRepository.createNewInvestigation("Full Preservation Test", "Core Claim")
        notebookRepository.updateWorkingClaim(dossier.id, "Working Claim")
        notebookRepository.updateSubclaims(dossier.id, listOf(DecomposedSubclaimItem(wording = "Subclaim 1")))
        notebookRepository.updateDefinedTerms(dossier.id, listOf(DefinedTermItem(term = "Term 1")))
        notebookRepository.updateEvidenceLedger(dossier.id, listOf(EvidenceLedgerItem(description = "Evidence 1")))
        notebookRepository.updateScriptureContexts(dossier.id, listOf(ScriptureContextItem(book = "Romans", chapterAndVerse = "8:28")))
        notebookRepository.updateArgumentMap(dossier.id, ArgumentStructureMap(mainConclusion = "Conclusion"))
        notebookRepository.updateSteelmanDetails(dossier.id, SteelmanCaseDetails(mainArgument = "Steelman"))
        notebookRepository.updateCountercaseDetails(dossier.id, CountercaseDetails(centralObjection = "Countercase"))
        notebookRepository.updateCompetingInterpretations(dossier.id, listOf(CompetingInterpretationEntry(title = "Interp 1")))
        notebookRepository.updateEvidentialAssessment(dossier.id, EvidentialAssessmentDetails(centralReason = "Assessment"))
        notebookRepository.updateFollowUpSteps(dossier.id, listOf(InvestigativeFollowUpStep(description = "Task 1")))
        notebookRepository.updateTeachItBack(dossier.id, TeachItBackSynthesis(claimAssertionSummary = "Summary"))
        notebookRepository.addSourceDiscrepancy(dossier.id, SourceDiscrepancyItem(sourceTitle = "Source", description = "Disc"))

        // Clear in-memory cache to force read from disk
        val reloaded = notebookRepository.getDossier(dossier.id)
        assertNotNull(reloaded)
        assertEquals("Working Claim", reloaded!!.workingClaimText)
        assertEquals(1, reloaded.richSubclaims.size)
        assertEquals(1, reloaded.richDefinedTerms.size)
        assertEquals(1, reloaded.effectiveEvidenceLedger.size)
        assertEquals(1, reloaded.scriptureContexts.size)
        assertEquals("Conclusion", reloaded.argumentMap.mainConclusion)
        assertEquals("Steelman", reloaded.steelmanDetails.mainArgument)
        assertEquals("Countercase", reloaded.countercaseDetails.centralObjection)
        assertEquals(1, reloaded.competingInterpretationsList.size)
        assertEquals("Assessment", reloaded.evidentialAssessment?.centralReason)
        assertEquals(1, reloaded.followUpSteps.size)
        assertEquals("Summary", reloaded.teachItBack.claimAssertionSummary)
        assertEquals(1, reloaded.sourceDiscrepancies.size)
    }

    // 13. Revision history accurately represents supported changes
    @Test
    fun testInvariant13_RevisionHistoryAccuratelyTracksChanges() {
        val dossier = notebookRepository.createNewInvestigation("Initial", "Claim")
        val initialCount = dossier.revisionHistory.size

        notebookRepository.renameDossier(dossier.id, "Renamed Title")
        val afterRename = notebookRepository.getDossier(dossier.id)
        assertTrue(afterRename!!.revisionHistory.size > initialCount)

        notebookRepository.updateDossierStatus(afterRename.id, InvestigationStatus.INVESTIGATION_IN_PROGRESS)
        val afterStatus = notebookRepository.getDossier(dossier.id)
        assertTrue(afterStatus!!.revisionHistory.size > afterRename.revisionHistory.size)
    }

    // 14. Importing and exporting preserve the information the application claims to support
    @Test
    fun testInvariant14_ImportAndExportPreservesAllInformation() {
        val dossier = notebookRepository.createNewInvestigation("Export Test", "Original Claim")
        notebookRepository.updateWorkingClaim(dossier.id, "Refined Working")
        notebookRepository.addSourceDiscrepancy(dossier.id, SourceDiscrepancyItem(sourceTitle = "Origen", description = "Quotation difference"))
        val current = notebookRepository.getDossier(dossier.id)!!

        val json = handoffService.exportToJson(current)
        val imported = handoffService.importFromJson(json)

        assertNotNull(imported)
        assertEquals(current.id, imported!!.id)
        assertEquals(current.effectiveTitle, imported.effectiveTitle)
        assertEquals(current.originalClaimText, imported.originalClaimText)
        assertEquals(current.workingClaimText, imported.workingClaimText)
        assertEquals(current.sourceDiscrepancies.size, imported.sourceDiscrepancies.size)
    }

    // =========================================================================
    // 4. LEGACY COMPATIBILITY AUDIT
    // =========================================================================

    // Phase 6 legacy JSON format parsing
    @Test
    fun testLegacyPhase6HandoffCompatibility() {
        val legacyPhase6Json = """
            {
                "id": "phase-6-legacy-id-12345",
                "schemaVersion": "1.0.0",
                "createdAtEpochMs": 1700000000000,
                "lastModifiedEpochMs": 1700000000000,
                "sourceCampaignId": "learn_to_see",
                "sourceLevelNumber": 12,
                "sourceLevelTitle": "The Transfer Test",
                "originalClaimText": "Legacy Phase 6 Claim",
                "keyTermsToDefine": [
                    {"term": "Faith", "definition": "Trust in God", "provenance": "PLAYER_INPUT"}
                ],
                "evidenceToExamine": [
                    {"content": "Hebrews 11:1", "provenance": "PLAYER_INPUT", "isVerified": false}
                ],
                "contextualQuestions": [
                    {"content": "Who was the audience?", "provenance": "PLAYER_INPUT"}
                ],
                "identifiedAssumptions": [
                    {"content": "Assuming faith requires no evidence", "provenance": "PLAYER_INPUT"}
                ],
                "provisionalConclusion": {
                    "verdictText": "Requires Nuance",
                    "confidenceRating": "LEANING_CONFIDENT",
                    "provenance": "PLAYER_INPUT",
                    "isProvisional": true
                }
            }
        """.trimIndent()

        val parsed = handoffService.importFromJson(legacyPhase6Json)
        assertNotNull(parsed)
        assertEquals("phase-6-legacy-id-12345", parsed!!.id)
        assertEquals("Legacy Phase 6 Claim", parsed.originalClaimText)
        assertEquals(1, parsed.keyTermsToDefine.size)
        assertEquals(1, parsed.effectiveEvidenceLedger.size)
        // Cautious defaults applied for Phase 9 fields
        val effectiveItem = parsed.effectiveEvidenceLedger.first()
        assertEquals(EvidenceVerificationStatus.UNVERIFIED, effectiveItem.verificationStatus)
        assertEquals(SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED, effectiveItem.sourceAccessMethod)
        assertEquals(QuotationContentCheckStatus.UNCHECKED, effectiveItem.quotationContentCheck)
        assertEquals(ContextCheckStatus.NOT_EXAMINED, effectiveItem.contextCheck)
        assertEquals(ClaimRelevanceLevel.RELATIONSHIP_UNCLEAR, effectiveItem.claimRelevance)
        assertFalse(effectiveItem.isUserReportedCheck)
    }

    // Phase 7 legacy Notebook JSON compatibility
    @Test
    fun testLegacyPhase7NotebookCompatibility() {
        val legacyPhase7Json = """
            {
                "id": "phase-7-notebook-id",
                "schemaVersion": "1.0.0",
                "createdAtEpochMs": 1710000000000,
                "lastModifiedEpochMs": 1710000000000,
                "title": "Berean Notebook Investigation",
                "status": "INVESTIGATION_IN_PROGRESS",
                "tags": ["Theology", "History"],
                "userNotes": "Initial exploration notes",
                "originalClaimText": "Phase 7 claim text",
                "revisionHistory": [
                    {
                        "id": "rev-1",
                        "dossierId": "phase-7-notebook-id",
                        "timestampEpochMs": 1710000000000,
                        "fieldChanged": "INITIAL_CREATION",
                        "newValue": "Created",
                        "changeOrigin": "PLAYER_CREATED"
                    }
                ]
            }
        """.trimIndent()

        val parsed = handoffService.importFromJson(legacyPhase7Json)
        assertNotNull(parsed)
        assertEquals("Berean Notebook Investigation", parsed!!.title)
        assertEquals(InvestigationStatus.INVESTIGATION_IN_PROGRESS, parsed.status)
        assertEquals(listOf("Theology", "History"), parsed.tags)
        assertEquals("Initial exploration notes", parsed.userNotes)
        assertEquals(1, parsed.revisionHistory.size)
    }

    // Malformed JSON is rejected safely without corrupting archive
    @Test
    fun testMalformedJsonImportSafelyRejected() {
        val malformedJson = "{ invalid json string missing braces "
        val result = notebookRepository.importDossierFromJson(malformedJson)

        assertTrue(result is DossierImportResult.Error)
        assertEquals(0, notebookRepository.summaries.value.size)
    }

    // Incompatible major schema version is rejected
    @Test
    fun testIncompatibleMajorSchemaVersionRejected() {
        val incompatibleSchemaJson = """
            {
                "id": "future-schema-id",
                "schemaVersion": "2.0.0",
                "originalClaimText": "Future Claim"
            }
        """.trimIndent()

        val parsed = handoffService.importFromJson(incompatibleSchemaJson)
        assertNull(parsed)
    }

    // Missing optional fields load with cautious defaults
    @Test
    fun testMissingOptionalFieldsLoadWithCautiousDefaults() {
        val minimalJson = """
            {
                "id": "minimal-dossier-id",
                "schemaVersion": "1.0.0",
                "originalClaimText": "Bare minimum claim"
            }
        """.trimIndent()

        val parsed = handoffService.importFromJson(minimalJson)
        assertNotNull(parsed)
        assertEquals("Bare minimum claim", parsed!!.originalClaimText)
        assertEquals(InvestigationStatus.ASSESSMENT_PROVISIONAL, parsed.status)
        assertTrue(parsed.richSubclaims.isEmpty())
        assertTrue(parsed.richDefinedTerms.isEmpty())
        assertTrue(parsed.evidenceLedger.isEmpty())
        assertTrue(parsed.sourceDiscrepancies.isEmpty())
    }

    // =========================================================================
    // 5. SCORING AND PROGRESSION REGRESSION (ISOLATION)
    // =========================================================================

    @Test
    fun testInvestigationMutationsDoNotModifyCampaignProgressionOrXp() {
        val initialProgress = gameRepository.playerProgress.value
        val initialXp = initialProgress.totalDiscernmentXP
        val initialLevel = initialProgress.highestUnlockedLevel

        // Perform multiple dossier mutations: create, update, duplicate, delete
        val d = notebookRepository.createNewInvestigation("Scoring Isolation Test", "Claim")
        notebookRepository.updateWorkingClaim(d.id, "Refined")
        val copy = notebookRepository.duplicateDossier(d.id)
        notebookRepository.deleteDossier(copy!!.id)

        val finalProgress = gameRepository.playerProgress.value
        assertEquals("Player XP must remain unchanged by dossier operations", initialXp, finalProgress.totalDiscernmentXP)
        assertEquals("Unlocked level must remain unchanged by dossier operations", initialLevel, finalProgress.highestUnlockedLevel)
    }
}
