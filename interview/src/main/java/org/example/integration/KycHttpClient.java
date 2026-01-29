package org.example.integration;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class KycHttpClient {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(5);

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final Duration timeout;

    public KycHttpClient() {
        this(DEFAULT_TIMEOUT);
    }

    public KycHttpClient(Duration timeout) {
        this.timeout = timeout;
        this.objectMapper = new ObjectMapper()
                .findAndRegisterModules()
                .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .build();
    }

    public <T> T postJson(String url, Object request, Class<T> responseType) {
        try {
            String body = objectMapper.writeValueAsString(request);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response =
                    httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

            int status = response.statusCode();

            if (status >= 500) {
                throw new HttpClientException("Remote server error: HTTP " + status);
            }

            if (status >= 400) {
                throw new HttpClientException(
                        "Client error: HTTP " + status + ", body=" + response.body()
                );
            }

            return objectMapper.readValue(response.body(), responseType);

        } catch (java.net.http.HttpTimeoutException e) {
            throw new HttpClientException("HTTP request timed out", e);
        } catch (IOException e) {
            throw new HttpClientException("I/O error during HTTP call", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new HttpClientException("HTTP call interrupted", e);
        }
    }
}

