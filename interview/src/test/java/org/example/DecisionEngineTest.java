package org.example;


import org.example.service.*;
import org.junit.jupiter.api.Test;

import java.time.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DecisionEngineTest {

    private static final Instant T0 = Instant.parse("2026-01-08T10:30:00Z");

    private static VerificationResult docPass(LocalDate expiry, int conf) {
        return VerificationResult.builder()
                .verificationType(VerificationType.ID_DOCUMENT)
                .status(VerificationStatus.PASS)
                .confidence(conf)
                .documentExpiryDate(expiry)
                .timestamp(T0.plusSeconds(1))
                .build();
    }

    private static VerificationResult facePass(int conf, double sim) {
        return VerificationResult.builder()
                .verificationType(VerificationType.FACE_MATCH)
                .status(VerificationStatus.PASS)
                .confidence(conf)
                .similarityScore(sim)
                .timestamp(T0.plusSeconds(2))
                .build();
    }

    private static VerificationResult addrPass(LocalDate proofDate, int conf) {
        return VerificationResult.builder()
                .verificationType(VerificationType.ADDRESS)
                .status(VerificationStatus.PASS)
                .confidence(conf)
                .proofDate(proofDate)
                .timestamp(T0.plusSeconds(3))
                .build();
    }

    private static VerificationResult sanctionsClear(int matchCount) {
        return VerificationResult.builder()
                .verificationType(VerificationType.SANCTIONS)
                .status(VerificationStatus.PASS)
                .confidence(100)
                .sanctionsMatchCount(matchCount)
                .timestamp(T0.plusSeconds(4))
                .build();
    }

    private static DecisionEngine engineAt(LocalDate today) {
        Clock fixed = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        return new DecisionEngine(fixed);
    }

    @Test
    void approved_when_all_pass() {
        DecisionEngine engine = engineAt(LocalDate.of(2026, 1, 8));

        List<VerificationResult> results = List.of(
                docPass(LocalDate.of(2027, 12, 31), 90),
                facePass(92, 92.5),
                addrPass(LocalDate.of(2025, 12, 15), 88), // within 90d from 2026-01-08
                sanctionsClear(0)
        );

        KycDecision d = engine.decide(results);
        assertEquals(KycDecisionType.APPROVED, d.getDecision());
    }

    @Test
    void rejected_when_sanctions_hit() {
        DecisionEngine engine = engineAt(LocalDate.of(2026, 1, 8));

        List<VerificationResult> results = List.of(
                docPass(LocalDate.of(2027, 12, 31), 95),
                facePass(95, 95.0),
                addrPass(LocalDate.of(2025, 12, 15), 90),
                sanctionsClear(2) // HIT
        );

        KycDecision d = engine.decide(results);
        assertEquals(KycDecisionType.REJECTED, d.getDecision());
        assertTrue(String.join(",", d.getDecisionReasons()).contains("SANCTIONS"));
    }

    @Test
    void rejected_when_sanctions_service_fails() {
        DecisionEngine engine = engineAt(LocalDate.of(2026, 1, 8));

        VerificationResult sanctionsError = VerificationResult.builder()
                .verificationType(VerificationType.SANCTIONS)
                .status(VerificationStatus.ERROR)
                .confidence(0)
                .timestamp(T0.plusSeconds(4))
                .build();

        List<VerificationResult> results = List.of(
                docPass(LocalDate.of(2027, 12, 31), 95),
                facePass(95, 95.0),
                addrPass(LocalDate.of(2025, 12, 15), 90),
                sanctionsError
        );

        KycDecision d = engine.decide(results);
        assertEquals(KycDecisionType.REJECTED, d.getDecision());
    }

    @Test
    void rejected_when_document_expired() {
        DecisionEngine engine = engineAt(LocalDate.of(2026, 1, 8));

        List<VerificationResult> results = List.of(
                docPass(LocalDate.of(2025, 12, 31), 99), // expired
                facePass(99, 99.0),
                addrPass(LocalDate.of(2025, 12, 15), 90),
                sanctionsClear(0)
        );

        KycDecision d = engine.decide(results);
        assertEquals(KycDecisionType.REJECTED, d.getDecision());
        assertTrue(String.join(",", d.getDecisionReasons()).contains("expired"));
    }

    @Test
    void manual_review_when_document_low_confidence() {
        DecisionEngine engine = engineAt(LocalDate.of(2026, 1, 8));

        List<VerificationResult> results = List.of(
                docPass(LocalDate.of(2027, 12, 31), 80), // <=85
                facePass(92, 92.5),
                addrPass(LocalDate.of(2025, 12, 15), 88),
                sanctionsClear(0)
        );

        KycDecision d = engine.decide(results);
        assertEquals(KycDecisionType.MANUAL_REVIEW, d.getDecision());
    }

    @Test
    void manual_review_when_face_scores_low() {
        DecisionEngine engine = engineAt(LocalDate.of(2026, 1, 8));

        List<VerificationResult> results = List.of(
                docPass(LocalDate.of(2027, 12, 31), 90),
                facePass(84, 92.5), // confidence low
                addrPass(LocalDate.of(2025, 12, 15), 88),
                sanctionsClear(0)
        );

        KycDecision d = engine.decide(results);
        assertEquals(KycDecisionType.MANUAL_REVIEW, d.getDecision());
    }

    @Test
    void manual_review_when_address_proof_too_old() {
        DecisionEngine engine = engineAt(LocalDate.of(2026, 1, 8));

        List<VerificationResult> results = List.of(
                docPass(LocalDate.of(2027, 12, 31), 90),
                facePass(92, 92.5),
                addrPass(LocalDate.of(2025, 9, 1), 88), // > 90 days old
                sanctionsClear(0)
        );

        KycDecision d = engine.decide(results);
        assertEquals(KycDecisionType.MANUAL_REVIEW, d.getDecision());
    }
}

