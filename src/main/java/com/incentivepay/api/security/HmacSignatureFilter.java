package com.incentivepay.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Set;

/**
 * Verifies HMAC-SHA256 signatures on mutating requests: POST/PUT/PATCH/DELETE
 * must carry X-Signature (hex-encoded HMAC over "METHOD\nPATH\nTIMESTAMP\nBODY")
 * and X-Timestamp (epoch seconds, within the configured clock-skew window).
 * Comparison is timing-safe via {@link MessageDigest#isEqual}.
 *
 * This proves request integrity against tampering/replay the same way a real
 * payment rail integration would need to, even though the payment call itself
 * is simulated. Multipart CSV uploads under /v1/imports are exempt - see
 * {@link #UNSIGNED_PATH_PREFIX}.
 */
public class HmacSignatureFilter extends OncePerRequestFilter {

    private static final String SIGNATURE_HEADER = "X-Signature";
    private static final String TIMESTAMP_HEADER = "X-Timestamp";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Set<String> SIGNED_METHODS = Set.of(
            HttpMethod.POST.name(), HttpMethod.PUT.name(), HttpMethod.PATCH.name(), HttpMethod.DELETE.name());

    /**
     * Multipart uploads aren't signed: a simple "hash the whole body" scheme
     * doesn't fit a large file payload well (the canonical string would need
     * to buffer and hash the entire upload), and this is a demo, not a
     * payment mutation - the disbursement path it feeds into is still fully
     * signed. A production version would sign a manifest/checksum header, or
     * put uploads behind presigned URLs. See README "Known simplifications".
     */
    private static final String UNSIGNED_PATH_PREFIX = "/v1/imports";

    private final HmacProperties hmacProperties;

    public HmacSignatureFilter(HmacProperties hmacProperties) {
        this.hmacProperties = hmacProperties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith(UNSIGNED_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if (!SIGNED_METHODS.contains(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        CachedBodyHttpServletRequest cachedRequest = new CachedBodyHttpServletRequest(request);

        String signatureHeader = cachedRequest.getHeader(SIGNATURE_HEADER);
        String timestampHeader = cachedRequest.getHeader(TIMESTAMP_HEADER);

        if (signatureHeader == null || signatureHeader.isBlank() || timestampHeader == null || timestampHeader.isBlank()) {
            reject(response, "Missing X-Signature or X-Timestamp header");
            return;
        }

        long timestamp;
        try {
            timestamp = Long.parseLong(timestampHeader.trim());
        } catch (NumberFormatException e) {
            reject(response, "X-Timestamp must be epoch seconds");
            return;
        }

        long skew = Math.abs(Instant.now().getEpochSecond() - timestamp);
        if (skew > hmacProperties.getMaxClockSkewSeconds()) {
            reject(response, "Request timestamp outside allowed clock skew");
            return;
        }

        String expectedSignature;
        try {
            expectedSignature = computeSignature(cachedRequest, timestampHeader);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new ServletException("Unable to compute HMAC signature", e);
        }

        if (!constantTimeEquals(expectedSignature, signatureHeader.trim())) {
            reject(response, "Invalid signature");
            return;
        }

        filterChain.doFilter(cachedRequest, response);
    }

    private String computeSignature(CachedBodyHttpServletRequest request, String timestamp)
            throws NoSuchAlgorithmException, InvalidKeyException {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(hmacProperties.getSecret().getBytes(java.nio.charset.StandardCharsets.UTF_8), HMAC_ALGORITHM));

        ByteArrayOutputStream canonical = new ByteArrayOutputStream();
        writeUtf8(canonical, request.getMethod());
        writeUtf8(canonical, "\n");
        writeUtf8(canonical, request.getRequestURI());
        writeUtf8(canonical, "\n");
        writeUtf8(canonical, timestamp);
        writeUtf8(canonical, "\n");
        canonical.writeBytes(request.getCachedBody());

        byte[] raw = mac.doFinal(canonical.toByteArray());
        return HexFormat.of().formatHex(raw);
    }

    private static void writeUtf8(ByteArrayOutputStream out, String value) {
        out.writeBytes(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static boolean constantTimeEquals(String expectedHex, String providedHex) {
        try {
            byte[] expected = HexFormat.of().parseHex(expectedHex);
            byte[] provided = HexFormat.of().parseHex(providedHex);
            return MessageDigest.isEqual(expected, provided);
        } catch (IllegalArgumentException e) {
            // Not valid hex - definitely not a match, but still return false rather than throwing.
            return false;
        }
    }

    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"invalid_signature\",\"message\":\"" + message + "\"}");
    }
}
