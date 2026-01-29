package org.example.integration.dto;


import java.time.LocalDate;
import java.util.List;

public final class DocumentVerificationRequest {

    private final String customerId;
    private final String documentType;
    private final String documentNumber;
    private final LocalDate expiryDate;
    private final String documentImageUrl;

    private DocumentVerificationRequest(Builder b) {
        this.customerId = b.customerId;
        this.documentType = b.documentType;
        this.documentNumber = b.documentNumber;
        this.expiryDate = b.expiryDate;
        this.documentImageUrl = b.documentImageUrl;
    }

    public String getCustomerId() { return customerId; }
    public String getDocumentType() { return documentType; }
    public String getDocumentNumber() { return documentNumber; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public String getDocumentImageUrl() { return documentImageUrl; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String customerId;
        private String documentType;
        private String documentNumber;
        private LocalDate expiryDate;
        private String documentImageUrl;

        public Builder customerId(String v) { this.customerId = v; return this; }
        public Builder documentType(String v) { this.documentType = v; return this; }
        public Builder documentNumber(String v) { this.documentNumber = v; return this; }
        public Builder expiryDate(LocalDate v) { this.expiryDate = v; return this; }
        public Builder documentImageUrl(String v) { this.documentImageUrl = v; return this; }

        public DocumentVerificationRequest build() {
            return new DocumentVerificationRequest(this);
        }
    }
}
