package org.example.integration.dto;

public final class FaceMatchResponse {
    private String status;          // PASS | FAIL | MANUAL_REVIEW (vendor-defined, string ok)
    private int confidence;         // 0..100
    private double similarityScore; // e.g. 92.5

    public String getStatus() { return status; }
    public int getConfidence() { return confidence; }
    public double getSimilarityScore() { return similarityScore; }
}

