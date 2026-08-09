package com.incentivepay.api.registration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private KeycloakAdminClient keycloakAdminClient;

    private RegistrationService service;

    private RegisterRequest sampleRequest(String requestedRole) {
        return new RegisterRequest("jdoe", "jdoe@example.com", "Jane Doe", "correct-horse-battery", requestedRole);
    }

    @Test
    void rejectsUnknownRequestedRoleWithoutCallingKeycloak() {
        service = new RegistrationService(keycloakAdminClient);

        assertThatThrownBy(() -> service.register(sampleRequest("superuser")))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(keycloakAdminClient);
    }

    @Test
    void createsPendingUserForAKnownRole() {
        service = new RegistrationService(keycloakAdminClient);

        assertThatCode(() -> service.register(sampleRequest("approver"))).doesNotThrowAnyException();
        verify(keycloakAdminClient).createPendingUser("jdoe", "jdoe@example.com", "Jane Doe", "correct-horse-battery", "approver");
    }

    @Test
    void rejectsUnknownRoleOnApproveWithoutCallingKeycloak() {
        service = new RegistrationService(keycloakAdminClient);

        assertThatThrownBy(() -> service.approve("user-1", "superuser"))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(keycloakAdminClient);
    }

    @Test
    void approvesAKnownRole() {
        service = new RegistrationService(keycloakAdminClient);

        service.approve("user-1", "viewer");

        verify(keycloakAdminClient).approveUser("user-1", "viewer");
    }
}
