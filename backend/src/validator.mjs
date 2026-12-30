import { MAX_STATEMENT_LENGTH, SUPPORTED_SCHEMA_VERSIONS } from "./config.mjs";
import { neutralizeBoundaryTags } from "./promptBuilder.mjs";

const ALLOWED_REQUEST_KEYS = new Set([
  "requestId",
  "schemaVersion",
  "capability",
  "dossierId",
  "submittedStatement",
  "optionalWorkingClaim",
  "optionalUserFocusQuestion",
  "requestedAtEpochMs"
]);

const FORBIDDEN_PRIVACY_SMUGGLE_KEYS = [
  "userNotes",
  "evidenceLedger",
  "revisionHistory",
  "dossiers",
  "backupPassword",
  "encryptionKey"
];

const FORBIDDEN_AI_PROVENANCES = new Set(["VERIFIED_SOURCE", "PLAYER_INPUT", "GAME_FEEDBACK"]);
const VALID_PROVENANCES = new Set([
  "PLAYER_INPUT",
  "GAME_FEEDBACK",
  "VERIFIED_SOURCE",
  "UNVERIFIED_CLAIM",
  "INTERPRETATION",
  "INFERENCE",
  "OPEN_QUESTION"
]);
const VALID_SUBCLAIM_CLASSIFICATIONS = new Set(["FACTUAL", "INTERPRETIVE", "INFERENTIAL", "EVALUATIVE"]);
const VALID_EXPLICIT_KINDS = new Set(["EXPLICITLY_STATED", "IMPLIED_OR_INFERRED"]);
const VALID_VERIFICATION_STATUSES = new Set([
  "UNVERIFIED_AI_PROPOSAL",
  "NEEDS_PRIMARY_SOURCE_CHECK",
  "USER_REVIEWED_STILL_UNVERIFIED",
  "USER_VERIFIED_EXTERNALLY",
  "REJECTED_BY_USER"
]);
const VALID_SOURCE_DISTINCTIONS = new Set([
  "RETRIEVED_AND_EXAMINED_SOURCE",
  "IDENTIFIED_NOT_RETRIEVED",
  "AI_PROPOSED_CITATION",
  "QUOTATION_WORDING_UNCHECKED",
  "DERIVED_INTERPRETATION",
  "DERIVED_INFERENCE"
]);
const VALID_ASSESSMENT_CATEGORIES = new Set([
  "WELL_SUPPORTED",
  "PLAUSIBLE",
  "REQUIRES_QUALIFICATION",
  "WEAKLY_SUPPORTED",
  "CONTRADICTED_BY_EVIDENCE",
  "CONTESTED",
  "UNVERIFIED",
  "INSUFFICIENT_EVIDENCE"
]);

/**
 * Validates incoming Claim Decomposition requests against strict privacy minimization & schema rules.
 */
export function validateClaimDecompositionRequest(body) {
  if (!body || typeof body !== "object" || Array.isArray(body)) {
    return { valid: false, issues: ["Request body must be a JSON object."] };
  }

  const issues = [];
  for (const key of Object.keys(body)) {
    if (FORBIDDEN_PRIVACY_SMUGGLE_KEYS.includes(key)) {
      issues.push(`Forbidden private field '${key}' rejected for privacy minimization.`);
    } else if (!ALLOWED_REQUEST_KEYS.has(key)) {
      issues.push(`Unexpected request field '${key}'.`);
    }
  }

  const schemaVersion = typeof body.schemaVersion === "string" ? body.schemaVersion.trim() : "";
  if (!SUPPORTED_SCHEMA_VERSIONS.includes(schemaVersion)) {
    issues.push(`Unsupported schemaVersion '${schemaVersion}'.`);
  }
  if (body.capability !== "CLAIM_DECOMPOSITION") {
    issues.push(`Unsupported capability '${body.capability}' for Claim Decomposition endpoint.`);
  }
  const dossierId = typeof body.dossierId === "string" ? body.dossierId.trim() : "";
  if (!dossierId) {
    issues.push("dossierId is required.");
  }
  const submittedStatement = typeof body.submittedStatement === "string" ? body.submittedStatement.trim() : "";
  if (!submittedStatement) {
    issues.push("submittedStatement cannot be blank.");
  } else if (submittedStatement.length > MAX_STATEMENT_LENGTH) {
    issues.push(`submittedStatement exceeds ${MAX_STATEMENT_LENGTH} characters.`);
  }

  const optionalWorkingClaim =
    typeof body.optionalWorkingClaim === "string" && body.optionalWorkingClaim.trim()
      ? body.optionalWorkingClaim.trim().slice(0, MAX_STATEMENT_LENGTH)
      : null;
  const optionalUserFocusQuestion =
    typeof body.optionalUserFocusQuestion === "string" && body.optionalUserFocusQuestion.trim()
      ? body.optionalUserFocusQuestion.trim().slice(0, 2000)
      : null;

  if (issues.length > 0) {
    return { valid: false, issues };
  }

  return {
    valid: true,
    value: {
      requestId: typeof body.requestId === "string" && body.requestId.trim() ? body.requestId.trim() : null,
      schemaVersion,
      capability: "CLAIM_DECOMPOSITION",
      dossierId,
      submittedStatement,
      optionalWorkingClaim,
      optionalUserFocusQuestion
    }
  };
}

function checkProvenance(obj, label, issues) {
  const raw = typeof obj?.provenance === "string" ? obj.provenance.trim() : "";
  if (!raw) {
    issues.push(`${label} is missing required field 'provenance'.`);
    return null;
  }
  if (!VALID_PROVENANCES.has(raw)) {
    issues.push(`${label} has invalid provenance '${raw}'.`);
    return null;
  }
  if (FORBIDDEN_AI_PROVENANCES.has(raw)) {
    issues.push(`${label} cannot self-assign provenance '${raw}'.`);
    return null;
  }
  return raw;
}

function checkVerificationStatus(obj, label, issues) {
  const raw = typeof obj?.verificationStatus === "string" ? obj.verificationStatus.trim() : "";
  if (!raw) {
    issues.push(`${label} is missing required field 'verificationStatus'.`);
    return null;
  }
  if (!VALID_VERIFICATION_STATUSES.has(raw)) {
    issues.push(`${label} has invalid verificationStatus '${raw}'.`);
    return null;
  }
  if (raw === "USER_VERIFIED_EXTERNALLY") {
    issues.push(`${label} cannot self-assign USER_VERIFIED_EXTERNALLY.`);
    return null;
  }
  return raw;
}

/**
 * Mirrors and enforces Android's AiResponseValidator checks server-side before returning to the client.
 */
export function validateModelClaimDecompositionOutput(rawTextOrObject, expectedSubmittedStatement, maxResponseBytes = 262144) {
  if (typeof rawTextOrObject === "string") {
    if (!rawTextOrObject.trim()) {
      return { valid: false, issues: ["Model returned empty response."] };
    }
    const byteSize = Buffer.byteLength(rawTextOrObject, "utf8");
    if (byteSize > maxResponseBytes) {
      return { valid: false, issues: [`Model response exceeded maximum allowed payload size (${byteSize} > ${maxResponseBytes} bytes).`] };
    }
  }

  let root;
  try {
    root = typeof rawTextOrObject === "string" ? JSON.parse(rawTextOrObject) : rawTextOrObject;
  } catch {
    return { valid: false, issues: ["Model response is not valid JSON."] };
  }

  if (!root || typeof root !== "object" || Array.isArray(root)) {
    return { valid: false, issues: ["Model response root must be a JSON object."] };
  }

  const serializedJson = JSON.stringify(root);
  const serializedBytes = Buffer.byteLength(serializedJson, "utf8");
  if (serializedBytes > maxResponseBytes) {
    return { valid: false, issues: [`Model response exceeded maximum allowed payload size (${serializedBytes} > ${maxResponseBytes} bytes).`] };
  }

  const secretLeakPatterns = [
    /AIza[0-9A-Za-z_-]{20,}/,
    /-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----/,
    /GEMINI_API_KEY\s*=/i,
    /JWT_HS256_SECRET\s*=/i
  ];
  for (const pat of secretLeakPatterns) {
    if (pat.test(serializedJson)) {
      return { valid: false, issues: ["Model response flagged for potential credential or secret leakage pattern."] };
    }
  }

  const issues = [];
  const schemaVersion = typeof root.schemaVersion === "string" ? root.schemaVersion.trim() : "";
  if (!SUPPORTED_SCHEMA_VERSIONS.includes(schemaVersion)) {
    issues.push(`Unsupported schemaVersion '${schemaVersion}'.`);
  }
  if (root.capability !== "CLAIM_DECOMPOSITION") {
    issues.push(`Unexpected capability '${root.capability}'.`);
  }

  const echo = typeof root.originalStatementEcho === "string" ? root.originalStatementEcho.trim() : "";
  if (!echo) {
    issues.push("Missing required field: originalStatementEcho.");
  } else if (expectedSubmittedStatement) {
    const rawExpected = expectedSubmittedStatement.trim();
    const escapedExpected = neutralizeBoundaryTags(rawExpected);
    const echoLower = echo.toLowerCase();
    if (echoLower !== rawExpected.toLowerCase() && echoLower !== escapedExpected.toLowerCase()) {
      issues.push("originalStatementEcho does not match submittedStatement.");
    } else if (echoLower === escapedExpected.toLowerCase() && echoLower !== rawExpected.toLowerCase()) {
      root.originalStatementEcho = rawExpected;
    }
  }

  if (typeof root.reasoningSummary !== "string" || !root.reasoningSummary.trim()) {
    issues.push("Missing required field: reasoningSummary.");
  }
  if (typeof root.epistemicBoundaryNotice !== "string" || !root.epistemicBoundaryNotice.trim()) {
    issues.push("Missing required field: epistemicBoundaryNotice.");
  }
  const limitations = Array.isArray(root.knownLimitations)
    ? root.knownLimitations.filter((s) => typeof s === "string" && s.trim())
    : [];
  if (limitations.length === 0) {
    issues.push("knownLimitations must contain at least one non-blank limitation.");
  }

  if (!root.mainClaim || typeof root.mainClaim !== "object") {
    issues.push("Missing required object: mainClaim.");
  } else {
    if (typeof root.mainClaim.statement !== "string" || !root.mainClaim.statement.trim()) {
      issues.push("mainClaim.statement cannot be blank.");
    }
    const expKind = typeof root.mainClaim.explicitVsImplied === "string" ? root.mainClaim.explicitVsImplied.trim() : "";
    if (!VALID_EXPLICIT_KINDS.has(expKind)) {
      issues.push(`mainClaim.explicitVsImplied invalid ('${expKind}').`);
    }
    const mcProv = checkProvenance(root.mainClaim, "mainClaim", issues);
    checkVerificationStatus(root.mainClaim, "mainClaim", issues);
    if (expKind === "EXPLICITLY_STATED" && mcProv === "INFERENCE") {
      issues.push("mainClaim cannot be EXPLICITLY_STATED with INFERENCE provenance.");
    }
  }

  const seenSubclaims = new Set();
  if (Array.isArray(root.supportingClaims)) {
    root.supportingClaims.forEach((sc, idx) => {
      if (!sc || typeof sc !== "object") {
        issues.push(`supportingClaims[${idx}] must be an object.`);
        return;
      }
      const wording = typeof sc.wording === "string" ? sc.wording.trim() : "";
      if (!wording) {
        issues.push(`supportingClaims[${idx}].wording cannot be blank.`);
      } else {
        const norm = wording.toLowerCase().replace(/\s+/g, " ");
        if (seenSubclaims.has(norm)) {
          issues.push(`Duplicate subclaim detected at supportingClaims[${idx}].`);
        }
        seenSubclaims.add(norm);
      }
      if (!VALID_SUBCLAIM_CLASSIFICATIONS.has(sc.classification)) {
        issues.push(`Invalid classification '${sc.classification}' in supportingClaims[${idx}].`);
      }
      if (typeof sc.isExplicitlyStated !== "boolean") {
        issues.push(`supportingClaims[${idx}] missing boolean isExplicitlyStated.`);
      }
      const prov = checkProvenance(sc, `supportingClaims[${idx}]`, issues);
      checkVerificationStatus(sc, `supportingClaims[${idx}]`, issues);
      if (sc.isExplicitlyStated === true && prov === "INFERENCE") {
        issues.push(`supportingClaims[${idx}] cannot mark an INFERENCE as explicitly stated.`);
      }
    });
  }

  if (Array.isArray(root.embeddedAssumptions)) {
    root.embeddedAssumptions.forEach((a, idx) => {
      if (!a || typeof a !== "object") {
        issues.push(`embeddedAssumptions[${idx}] must be an object.`);
        return;
      }
      if (typeof a.statement !== "string" || !a.statement.trim()) {
        issues.push(`embeddedAssumptions[${idx}].statement cannot be blank.`);
      }
      checkProvenance(a, `embeddedAssumptions[${idx}]`, issues);
    });
  }

  if (Array.isArray(root.importantTerms)) {
    root.importantTerms.forEach((t, idx) => {
      if (!t || typeof t !== "object") {
        issues.push(`importantTerms[${idx}] must be an object.`);
        return;
      }
      if (typeof t.term !== "string" || !t.term.trim()) {
        issues.push(`importantTerms[${idx}].term cannot be blank.`);
      }
      checkProvenance(t, `importantTerms[${idx}]`, issues);
    });
  }

  if (Array.isArray(root.impliedConclusions)) {
    root.impliedConclusions.forEach((ic, idx) => {
      if (!ic || typeof ic !== "object") {
        issues.push(`impliedConclusions[${idx}] must be an object.`);
        return;
      }
      if (typeof ic.statement !== "string" || !ic.statement.trim()) {
        issues.push(`impliedConclusions[${idx}].statement cannot be blank.`);
      }
      const prov = checkProvenance(ic, `impliedConclusions[${idx}]`, issues);
      if (prov && prov !== "INFERENCE" && prov !== "INTERPRETATION") {
        issues.push(`impliedConclusions[${idx}] must carry INFERENCE or INTERPRETATION provenance.`);
      }
    });
  }

  if (Array.isArray(root.questionsRequiringClarification)) {
    root.questionsRequiringClarification.forEach((q, idx) => {
      if (!q || typeof q !== "object") {
        issues.push(`questionsRequiringClarification[${idx}] must be an object.`);
        return;
      }
      if (typeof q.question !== "string" || !q.question.trim()) {
        issues.push(`questionsRequiringClarification[${idx}].question cannot be blank.`);
      }
      checkProvenance(q, `questionsRequiringClarification[${idx}]`, issues);
    });
  }

  if (Array.isArray(root.proposedCitations)) {
    root.proposedCitations.forEach((c, idx) => {
      if (!c || typeof c !== "object") {
        issues.push(`proposedCitations[${idx}] must be an object.`);
        return;
      }
      if (typeof c.sourceTitle !== "string" || !c.sourceTitle.trim()) {
        issues.push(`proposedCitations[${idx}].sourceTitle cannot be blank.`);
      }
      const prov = checkProvenance(c, `proposedCitations[${idx}]`, issues);
      if (prov && prov !== "UNVERIFIED_CLAIM") {
        issues.push(`proposedCitations[${idx}] must carry UNVERIFIED_CLAIM provenance.`);
      }
      checkVerificationStatus(c, `proposedCitations[${idx}]`, issues);
      const dist = typeof c.sourceDistinction === "string" ? c.sourceDistinction.trim() : "";
      if (!VALID_SOURCE_DISTINCTIONS.has(dist)) {
        issues.push(`proposedCitations[${idx}].sourceDistinction invalid ('${dist}').`);
      } else if (dist === "RETRIEVED_AND_EXAMINED_SOURCE") {
        issues.push(`proposedCitations[${idx}] illegally claims RETRIEVED_AND_EXAMINED_SOURCE.`);
      }
    });
  }

  if (root.calibratedAssessmentTemplate != null) {
    const cat = root.calibratedAssessmentTemplate;
    if (typeof cat !== "object" || !VALID_ASSESSMENT_CATEGORIES.has(cat.category)) {
      issues.push("calibratedAssessmentTemplate.category is missing or invalid.");
    } else {
      const reqFields = [
        "whatAssessmentMeans",
        "supportingEvidence",
        "challengingEvidence",
        "importantAssumptions",
        "limitations",
        "unresolvedQuestions",
        "whatCouldChangeAssessment"
      ];
      for (const f of reqFields) {
        if (typeof cat[f] !== "string" || !cat[f].trim()) {
          issues.push(`calibratedAssessmentTemplate.${f} cannot be blank.`);
        }
      }
    }
  }

  return issues.length === 0 ? { valid: true, value: root } : { valid: false, issues };
}
