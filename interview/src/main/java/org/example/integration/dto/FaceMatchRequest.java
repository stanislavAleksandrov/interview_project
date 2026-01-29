package org.example.integration.dto;



public final class FaceMatchRequest {
    private final String customerId;
    private final String selfieUrl;
    private final String idPhotoUrl;

    private FaceMatchRequest(Builder b) {
        this.customerId = b.customerId;
        this.selfieUrl = b.selfieUrl;
        this.idPhotoUrl = b.idPhotoUrl;
    }

    public String getCustomerId() { return customerId; }
    public String getSelfieUrl() { return selfieUrl; }
    public String getIdPhotoUrl() { return idPhotoUrl; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String customerId;
        private String selfieUrl;
        private String idPhotoUrl;

        public Builder customerId(String v) { this.customerId = v; return this; }
        public Builder selfieUrl(String v) { this.selfieUrl = v; return this; }
        public Builder idPhotoUrl(String v) { this.idPhotoUrl = v; return this; }

        public FaceMatchRequest build() { return new FaceMatchRequest(this); }
    }
}

