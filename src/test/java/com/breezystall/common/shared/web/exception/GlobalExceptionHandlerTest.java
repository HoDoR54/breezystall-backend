package com.breezystall.common.shared.web.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionSystemException;
import com.breezystall.common.shared.web.response.ErrorResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @Mock
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        when(request.getRequestURI()).thenReturn("/api/v1/platform/roles/123");
    }

    @Test
    void foreignKeyViolation_shouldReturnConflictResourceInUse() {

        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException(
                        "ERROR: update or delete on table \"platform_roles\" "
                                + "violates foreign key constraint "
                                + "\"fk_role_permissions_on_role\""));

        ResponseEntity<ErrorResponse> response =
                handler.handleDataIntegrityViolation(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getErrorCode()).isEqualTo("RESOURCE_IN_USE");
        assertThat(response.getBody().getMessage())
                .contains("still referenced by other records");
    }

    @Test
    void duplicateKeyViolation_shouldReturnConflictDuplicateResource() {

        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException(
                        "ERROR: duplicate key value violates unique constraint "
                                + "\"uc_platform_roles_name\""));

        ResponseEntity<ErrorResponse> response =
                handler.handleDataIntegrityViolation(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getErrorCode()).isEqualTo("DUPLICATE_RESOURCE");
    }

    @Test
    void notNullViolation_shouldReturnBadRequest() {

        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException(
                        "ERROR: null value in column \"name\" violates not-null constraint"));

        ResponseEntity<ErrorResponse> response =
                handler.handleDataIntegrityViolation(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getErrorCode()).isEqualTo("MISSING_REQUIRED_VALUE");
    }

    @Test
    void commitTimeViolationWrappedInTransactionSystem_shouldStillMap() {

        DataIntegrityViolationException cause = new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException(
                        "ERROR: insert or update on table \"platform_users\" "
                                + "violates foreign key constraint \"fk_users_role\""));
        TransactionSystemException ex =
                new TransactionSystemException("Could not commit JPA transaction", cause);

        ResponseEntity<ErrorResponse> response =
                handler.handleTransactionSystem(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getErrorCode()).isEqualTo("RESOURCE_IN_USE");
    }

    @Test
    void transactionSystemWithoutDataIntegrity_shouldReturn500() {

        TransactionSystemException ex = new TransactionSystemException(
                "Could not commit JPA transaction",
                new IllegalStateException("unexpected"));

        ResponseEntity<ErrorResponse> response =
                handler.handleTransactionSystem(ex, request);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().getErrorCode()).isEqualTo("INTERNAL_SERVER_ERROR");
    }
}
