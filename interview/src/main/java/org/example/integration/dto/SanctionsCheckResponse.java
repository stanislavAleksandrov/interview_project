package org.example.integration.dto;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class SanctionsCheckResponse {

    private String status;   // CLEAR | HIT

    @JsonProperty("match_count")
    private int matchCount;

    private List<SanctionsMatch> matches;

    public String getStatus() { return status; }
    public int getMatchCount() { return matchCount; }
    public List<SanctionsMatch> getMatches() { return matches; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class SanctionsMatch {
        private String name;
        private String source;
        private double score;
        private String reason;

        public String getName() { return name; }
        public String getSource() { return source; }
        public double getScore() { return score; }
        public String getReason() { return reason; }
    }
}
