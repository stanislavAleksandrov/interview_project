package org.example.integration.dto;


import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public final class AddressVerificationRequest {
    @JsonProperty("customer_id")
    private final String customerId;

    private final String address;

    @JsonProperty("proof_type")
    private final String proofType;

    @JsonProperty("proof_date")
    private final LocalDate proofDate;

    @JsonProperty("proof_url")
    private final String proofUrl;

    private AddressVerificationRequest(Builder b) {
        this.customerId = b.customerId;
        this.address = b.address;
        this.proofType = b.proofType;
        this.proofDate = b.proofDate;
        this.proofUrl = b.proofUrl;
    }

    public String getCustomerId() { return customerId; }
    public String getAddress() { return address; }
    public String getProofType() { return proofType; }
    public LocalDate getProofDate() { return proofDate; }
    public String getProofUrl() { return proofUrl; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String customerId;
        private String address;
        private String proofType;
        private LocalDate proofDate;
        private String proofUrl;

        public Builder customerId(String v) { this.customerId = v; return this; }
        public Builder address(String v) { this.address = v; return this; }
        public Builder proofType(String v) { this.proofType = v; return this; }
        public Builder proofDate(LocalDate v) { this.proofDate = v; return this; }
        public Builder proofUrl(String v) { this.proofUrl = v; return this; }

        public AddressVerificationRequest build() { return new AddressVerificationRequest(this); }
    }
}
