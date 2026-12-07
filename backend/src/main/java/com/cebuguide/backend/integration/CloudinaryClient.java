package com.cebuguide.backend.integration;

import com.cebuguide.backend.exception.ExternalServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Talks to the Cloudinary REST API (signed upload and delete). It is called only from the backend, so the API
 * secret never reaches the browser. Every call has a connect timeout and a request timeout, and any failure
 * is logged and turned into an ExternalServiceException with a message that is safe to show to the user.
 */
@Component
public class CloudinaryClient implements ImageStorageClient {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryClient.class);
    private static final Pattern PUBLIC_ID = Pattern.compile("\"public_id\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern SECURE_URL = Pattern.compile("\"secure_url\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern RESULT = Pattern.compile("\"result\"\\s*:\\s*\"([^\"]+)\"");

    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;
    private final String folder;
    private final String apiBase;
    private final Duration requestTimeout;
    private final HttpClient http;

    public CloudinaryClient(@Value("${app.cloudinary.cloud-name:}") String cloudName,
                            @Value("${app.cloudinary.api-key:}") String apiKey,
                            @Value("${app.cloudinary.api-secret:}") String apiSecret,
                            @Value("${app.cloudinary.folder:cebuguide/spots}") String folder,
                            @Value("${app.cloudinary.api-base:https://api.cloudinary.com/v1_1}") String apiBase,
                            @Value("${app.cloudinary.connect-timeout-ms:5000}") long connectTimeoutMs,
                            @Value("${app.cloudinary.read-timeout-ms:10000}") long readTimeoutMs) {
        this.cloudName = cloudName;
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
        this.folder = folder;
        this.apiBase = apiBase;
        this.requestTimeout = Duration.ofMillis(readTimeoutMs);
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectTimeoutMs)).build();
    }

    @Override
    public StoredImage upload(byte[] data, String filename, String contentType) {
        requireConfigured();
        long timestamp = Instant.now().getEpochSecond();
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("api_key", apiKey);
        fields.put("folder", folder);
        fields.put("timestamp", String.valueOf(timestamp));
        // The signature covers the parameters in alphabetical order, followed by the secret.
        fields.put("signature", sha1("folder=" + folder + "&timestamp=" + timestamp + apiSecret));

        String boundary = "----CebuGuide" + UUID.randomUUID();
        HttpRequest request = HttpRequest.newBuilder(URI.create(apiBase + "/" + cloudName + "/image/upload"))
                .timeout(requestTimeout)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(BodyPublishers.ofByteArray(multipart(boundary, fields, data, filename, contentType)))
                .build();

        HttpResponse<String> response = send(request);
        if (response.statusCode() != 200) {
            log.error("Cloudinary upload failed with HTTP {}: {}", response.statusCode(), shorten(response.body()));
            throw new ExternalServiceException("The photo service rejected the upload. Please try again later.");
        }
        String publicId = find(PUBLIC_ID, response.body());
        String url = find(SECURE_URL, response.body());
        if (publicId == null || url == null) {
            log.error("Cloudinary upload answered without a public id or url: {}", shorten(response.body()));
            throw new ExternalServiceException("The photo service sent an unexpected answer. Please try again later.");
        }
        return new StoredImage(publicId, url.replace("\\/", "/"));
    }

    @Override
    public void delete(String publicId) {
        requireConfigured();
        long timestamp = Instant.now().getEpochSecond();
        Map<String, String> form = new LinkedHashMap<>();
        form.put("public_id", publicId);
        form.put("timestamp", String.valueOf(timestamp));
        form.put("api_key", apiKey);
        form.put("signature", sha1("public_id=" + publicId + "&timestamp=" + timestamp + apiSecret));
        StringBuilder body = new StringBuilder();
        form.forEach((k, v) -> {
            if (body.length() > 0) {
                body.append('&');
            }
            body.append(k).append('=').append(URLEncoder.encode(v, StandardCharsets.UTF_8));
        });

        HttpRequest request = HttpRequest.newBuilder(URI.create(apiBase + "/" + cloudName + "/image/destroy"))
                .timeout(requestTimeout)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(BodyPublishers.ofString(body.toString()))
                .build();

        HttpResponse<String> response = send(request);
        String result = response.statusCode() == 200 ? find(RESULT, response.body()) : null;
        if (!"ok".equals(result) && !"not found".equals(result)) {
            log.error("Cloudinary delete failed with HTTP {}: {}", response.statusCode(), shorten(response.body()));
            throw new ExternalServiceException("The photo service could not delete the image.");
        }
    }

    private void requireConfigured() {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            log.error("Cloudinary is not configured: set CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY and CLOUDINARY_API_SECRET");
            throw new ExternalServiceException("Photo upload is not available right now.");
        }
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExternalServiceException("The photo service is not responding. Please try again later.", e);
        } catch (IOException e) {
            // Includes connection refused, DNS failure, and timeouts.
            throw new ExternalServiceException("The photo service is not responding. Please try again later.", e);
        }
    }

    private static byte[] multipart(String boundary, Map<String, String> fields, byte[] data, String filename, String contentType) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        fields.forEach((name, value) -> out.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\""
                + name + "\"\r\n\r\n" + value + "\r\n").getBytes(StandardCharsets.UTF_8)));
        out.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + filename
                + "\"\r\nContent-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.writeBytes(data);
        out.writeBytes(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return out.toByteArray();
    }

    private static String sha1(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String find(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text == null ? "" : text);
        return m.find() ? m.group(1) : null;
    }

    private static String shorten(String text) {
        return text == null ? "" : text.length() > 300 ? text.substring(0, 300) + "..." : text;
    }
}
