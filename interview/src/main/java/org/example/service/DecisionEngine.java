package org.example.service;



import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public final class DecisionEngine {

    // Thresholds per business rules
    static final int DOC_CONF_PASS = 85;
    static final int FACE_CONF_PASS = 85;
    static final double FACE_SIMILARITY_PASS = 85.0;
    static final int ADDRESS_CONF_PASS = 80;
    static final int ADDRESS_PROOF_MAX_AGE_DAYS = 90;

    private final Clock clock;

    public DecisionEngine() {
        this(Clock.systemUTC());
    }

    public DecisionEngine(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public KycDecision decide(List<VerificationResult> results) {
        Objects.requireNonNull(results, "results");

        Map<VerificationType, VerificationResult> latest = latestPerType(results);
        List<String> reasons = new ArrayList<>();

        // Must have sanctions result (critical)
        VerificationResult sanctions = latest.get(VerificationType.SANCTIONS);
        if (sanctions == null) {
            return manual(results, "SANCTIONS check missing (cannot proceed)");
        }
        if (sanctions.getStatus() == VerificationStatus.ERROR) {
            // rule: MUST succeed
            return reject(results, "SANCTIONS service failed (cannot proceed)");
        }
        Integer matchCount = sanctions.getSanctionsMatchCount();
        if (matchCount != null && matchCount > 0) {
            return reject(results, "SANCTIONS HIT: match_count=" + matchCount);
        }
        if (sanctions.getStatus() == VerificationStatus.FAIL || "HIT".equalsIgnoreCase(firstReasonOrNull(sanctions))) {
            // defensive: if vendor encoded HIT weirdly
            return reject(results, "SANCTIONS HIT");
        }

        // Document checks
        VerificationResult doc = latest.get(VerificationType.ID_DOCUMENT);
        if (doc == null) return manual(results, "ID_DOCUMENT result missing");

        LocalDate expiry = doc.getDocumentExpiryDate();
        if (expiry == null) return manual(results, "Document expiry date missing");
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        if (expiry.isBefore(today)) {
            return reject(results, "Document expired: " + expiry);
        }

        // confidence + status
        if (doc.getStatus() == VerificationStatus.FAIL) {
            // expired handled above; other failures -> reject as "critical failures" (rule wording)
            return reject(results, "Document verification FAIL");
        }
        if (doc.getConfidence() <= DOC_CONF_PASS || doc.getStatus() == VerificationStatus.MANUAL_REVIEW) {
            reasons.add("Document low confidence or needs review: confidence=" + doc.getConfidence());
        }

        // Face match checks
        VerificationResult face = latest.get(VerificationType.FACE_MATCH);
        if (face == null) return manual(results, "FACE_MATCH result missing");

        Double sim = face.getSimilarityScore();
        if (sim == null) return manual(results, "Face similarity score missing");

        if (face.getStatus() == VerificationStatus.FAIL) {
            // business rule says low scores -> manual review; FAIL could mean hard failure. We'll treat FAIL as MANUAL_REVIEW unless you want REJECT.
            reasons.add("Face match FAIL");
        }
        if (face.getConfidence() <= FACE_CONF_PASS || sim <= FACE_SIMILARITY_PASS) {
            reasons.add("Face match low scores: confidence=" + face.getConfidence() + ", similarity=" + sim);
        }

        // Address checks
        VerificationResult address = latest.get(VerificationType.ADDRESS);
        if (address == null) return manual(results, "ADDRESS result missing");

        LocalDate proofDate = address.getProofDate();
        if (proofDate == null) return manual(results, "Address proof date missing");

        long ageDays = Duration.between(
                proofDate.atStartOfDay().toInstant(ZoneOffset.UTC),
                Instant.now(clock)
        ).toDays();

        if (ageDays > ADDRESS_PROOF_MAX_AGE_DAYS) {
            // rule: proof must be within last 90 days -> partial failures => manual review (unless you want reject)
            reasons.add("Address proof too old: " + ageDays + " days");
        }

        if (address.getStatus() == VerificationStatus.FAIL) {
            // partial failures -> manual review
            reasons.add("Address verification FAIL");
        }
        if (address.getConfidence() <= ADDRESS_CONF_PASS || address.getStatus() == VerificationStatus.MANUAL_REVIEW) {
            reasons.add("Address low confidence or needs review: confidence=" + address.getConfidence());
        }

        // Final decision logic
        if (!reasons.isEmpty()) {
            return manual(results, reasons);
        }

        // All checks PASS
        boolean allPass = latest.values().stream().allMatch(r -> r.getStatus() == VerificationStatus.PASS);
        if (!allPass) {
            // if something isn't PASS but also not caught -> manual (safe default)
            return manual(results, "Not all checks are PASS");
        }

        return approve(results);
    }

    private static Map<VerificationType, VerificationResult> latestPerType(List<VerificationResult> results) {
        return results.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(
                        VerificationResult::getVerificationType,
                        r -> r,
                        (a, b) -> a.getTimestamp().isAfter(b.getTimestamp()) ? a : b
                ));
    }

    private static String firstReasonOrNull(VerificationResult r) {
        return (r.getReasons() == null || r.getReasons().isEmpty()) ? null : r.getReasons().get(0);
    }

    private KycDecision approve(List<VerificationResult> results) {
        return KycDecision.builder()
                .decision(KycDecisionType.APPROVED)
                .verificationResults(results)
                .timestamp(Instant.now(clock))
                .decisionReasons(List.of("All checks PASS"))
                .build();
    }

    private KycDecision reject(List<VerificationResult> results, String reason) {
        return KycDecision.builder()
                .decision(KycDecisionType.REJECTED)
                .verificationResults(results)
                .timestamp(Instant.now(clock))
                .decisionReasons(List.of(reason))
                .build();
    }

    private KycDecision manual(List<VerificationResult> results, String reason) {
        return manual(results, List.of(reason));
    }

    private KycDecision manual(List<VerificationResult> results, List<String> reasons) {
        return KycDecision.builder()
                .decision(KycDecisionType.MANUAL_REVIEW)
                .verificationResults(results)
                .timestamp(Instant.now(clock))
                .decisionReasons(reasons)
                .build();
    }
}