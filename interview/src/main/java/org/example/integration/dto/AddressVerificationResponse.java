package org.example.integration.dto;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class AddressVerificationResponse {
    private String status;  // PASS | FAIL | MANUAL_REVIEW
    private int confidence; // 0..100
    private List<String> reasons;

    public String getStatus() { return status; }
    public int getConfidence() { return confidence; }
    public List<String> getReasons() { return reasons; }
}
