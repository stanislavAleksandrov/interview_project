package org.example.integration.dto;


import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public final class SanctionsCheckRequest {

    @JsonProperty("customer_id")
    private final String customerId;

    @JsonProperty("full_name")
    private final String fullName;

    @JsonProperty("date_of_birth")
    private final LocalDate dateOfBirth;

    private final String nationality;

    private SanctionsCheckRequest(Builder b) {
        this.customerId = b.customerId;
        this.fullName = b.fullName;
        this.dateOfBirth = b.dateOfBirth;
        this.nationality = b.nationality;
    }

    public String getCustomerId() { return customerId; }
    public String getFullName() { return fullName; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getNationality() { return nationality; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String customerId;
        private String fullName;
        private LocalDate dateOfBirth;
        private String nationality;

        public Builder customerId(String v) { this.customerId = v; return this; }
        public Builder fullName(String v) { this.fullName = v; return this; }
        public Builder dateOfBirth(LocalDate v) { this.dateOfBirth = v; return this; }
        public Builder nationality(String v) { this.nationality = v; return this; }

        public SanctionsCheckRequest build() { return new SanctionsCheckRequest(this); }
    }
}
