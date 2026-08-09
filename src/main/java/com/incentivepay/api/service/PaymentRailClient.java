package com.incentivepay.api.service;

import com.incentivepay.api.domain.Disbursement;
import com.incentivepay.api.security.HmacProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Stands in for a real payment rail integration. The call is entirely local
 * (no network hop, always "succeeds"), but the request is signed with the
 * same HMAC scheme used on every mutating endpoint in this platform, so the
 * demo shows the same secure-handoff pattern a real disbursement call to a
 * payment processor would need.
 */
@Component
public class PaymentRailClient {

    private final HmacProperties hmacProperties;

    public PaymentRailClient(HmacProperties hmacProperties) {
        this.hmacProperties = hmacProperties;
    }

    public PaymentRailResult submit(Disbursement disbursement) {
        String payload = disbursement.getId() + "|" + disbursement.getComputedAmount();
        String signature = sign(payload);
        // A real integration would POST `payload` + `signature` to the payment
        // processor and return its confirmation id. Here we just mint one.
        String confirmationId = "SIM-" + UUID.randomUUID();
        return new PaymentRailResult(confirmationId, signature);
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacProperties.getSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to sign payment rail payload", e);
        }
    }

    public record PaymentRailResult(String confirmationId, String requestSignature) {
    }
}
