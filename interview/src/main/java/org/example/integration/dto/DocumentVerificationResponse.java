package org.example.integration.dto;

import java.util.List;

public final class DocumentVerificationResponse {

    private String status;      // PASS | FAIL | MANUAL_REVIEW
    private int confidence;     // 0..100
    private List<String> reasons;

    public String getStatus() { return status; }
    public int getConfidence() { return confidence; }
    public List<String> getReasons() { return reasons; }
}

