package com.incentivepay.api.web;

import com.incentivepay.api.domain.AppliesTo;
import com.incentivepay.api.domain.Disbursement;
import com.incentivepay.api.domain.DisbursementStatus;
import com.incentivepay.api.domain.IncentiveEvent;
import com.incentivepay.api.domain.IncentiveRule;
import com.incentivepay.api.domain.Participant;
import com.incentivepay.api.domain.ParticipantType;
import com.incentivepay.api.repository.DisbursementRepository;
import com.incentivepay.api.security.CorsProperties;
import com.incentivepay.api.security.HmacProperties;
import com.incentivepay.api.security.SecurityConfig;
import com.incentivepay.api.service.DisbursementProcessingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * This is the test called out explicitly in the PRD (Section 9): a valid
 * token from the wrong role must get 403, not 200, on a mutating endpoint.
 * Requests still need a correct HMAC signature to clear HmacSignatureFilter
 * first - RBAC is enforced after integrity, the same order a real payment
 * platform would use.
 */
@WebMvcTest(controllers = DisbursementController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@EnableConfigurationProperties({HmacProperties.class, CorsProperties.class})
@TestPropertySource(properties = {
        "incentivepay.hmac.secret=test-shared-secret",
        "incentivepay.hmac.max-clock-skew-seconds=300"
})
class DisbursementControllerAuthorizationTest {

    private static final String SECRET = "test-shared-secret";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DisbursementRepository disbursementRepository;

    @MockBean
    private DisbursementProcessingService processingService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void viewerHittingApproveEndpointGets403() throws Exception {
        UUID id = UUID.randomUUID();
        String path = "/v1/disbursements/" + id + "/approve";
        String timestamp = String.valueOf(Instant.now().getEpochSecond());

        mockMvc.perform(post(path)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_viewer")))
                        .header("X-Timestamp", timestamp)
                        .header("X-Signature", sign("POST", path, timestamp, ""))
                        .contentType("application/json"))
                .andExpect(status().isForbidden());
    }

    @Test
    void approverHittingApproveEndpointSucceeds() throws Exception {
        UUID id = UUID.randomUUID();
        String path = "/v1/disbursements/" + id + "/approve";
        String timestamp = String.valueOf(Instant.now().getEpochSecond());

        when(processingService.approve(any(UUID.class), anyString())).thenReturn(sampleApprovedDisbursement());

        mockMvc.perform(post(path)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_approver")))
                        .header("X-Timestamp", timestamp)
                        .header("X-Signature", sign("POST", path, timestamp, ""))
                        .contentType("application/json"))
                .andExpect(status().isOk());
    }

    @Test
    void requestWithoutValidSignatureIsRejectedBeforeAuthorizationRuns() throws Exception {
        UUID id = UUID.randomUUID();
        String path = "/v1/disbursements/" + id + "/approve";

        mockMvc.perform(post(path)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_approver")))
                        .header("X-Timestamp", String.valueOf(Instant.now().getEpochSecond()))
                        .header("X-Signature", "deadbeef")
                        .contentType("application/json"))
                .andExpect(status().isUnauthorized());
    }

    private static Disbursement sampleApprovedDisbursement() throws Exception {
        Participant participant = new Participant("EMP-1", "Jane Doe", "jane@example.com", ParticipantType.EMPLOYEE);
        IncentiveRule rule = IncentiveRule.flat("Referral bonus", AppliesTo.BOTH, new BigDecimal("100.00"), LocalDate.of(2026, 1, 1));
        IncentiveEvent event = new IncentiveEvent("evt-1", participant, rule, "REFERRAL", new BigDecimal("100.00"), Instant.now(), null);
        setId(event, UUID.randomUUID());

        Disbursement disbursement = new Disbursement(event, new BigDecimal("100.00"), DisbursementStatus.APPROVED);
        setId(disbursement, UUID.randomUUID());
        return disbursement;
    }

    /** These entities use generated (identity-assigned) ids, so tests build them the way JPA would after a save. */
    private static void setId(Object entity, UUID id) throws Exception {
        Field idField = entity.getClass().getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(entity, id);
    }

    private static String sign(String method, String path, String timestamp, String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String canonical = method + "\n" + path + "\n" + timestamp + "\n" + body;
        return HexFormat.of().formatHex(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
    }
}
