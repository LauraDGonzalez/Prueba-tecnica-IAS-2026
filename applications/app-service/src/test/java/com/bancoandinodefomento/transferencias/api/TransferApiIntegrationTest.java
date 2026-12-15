package com.bancoandinodefomento.transferencias.api;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TransferApiIntegrationTest {
    private static final byte[] TEST_SECRET =
            "synthetic-only-test-signing-key-material".getBytes(StandardCharsets.UTF_8);
    private static final String TEST_SECRET_BASE64 = Base64.getEncoder().encodeToString(TEST_SECRET);

    @Value("${local.server.port}")
    private int port;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @DynamicPropertySource
    static void registerTestJwtSecret(DynamicPropertyRegistry registry) {
        registry.add("app.security.jwt.secret-base64", () -> TEST_SECRET_BASE64);
    }

    @Test
    void protectsEndpointsAndExecutesTransferStatementContract() {
        webTestClient.get()
                .uri("/transferencias/TRF-20261118-000101")
                .exchange()
                .expectStatus().isUnauthorized();

        String customerToken = token("CC 1020456789");
        String idempotencyKey = UUID.randomUUID().toString();
        String body = """
                {
                  "cuenta_origen": "4510000117",
                  "entidad_destino": "1023",
                  "cuenta_destino": "0098765432",
                  "monto": "350000.00"
                }
                """;

        AtomicReference<String> transferId = new AtomicReference<>();
        webTestClient.post()
                .uri("/transferencias")
                .headers(headers -> headers.setBearerAuth(customerToken))
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").value(value -> transferId.set(value.toString()))
                .jsonPath("$.estado").isEqualTo("PENDIENTE")
                .jsonPath("$.monto").isEqualTo("350000.00")
                .jsonPath("$.gmf").isEqualTo("0.00");
        assertNotNull(transferId.get());

        webTestClient.post()
                .uri("/transferencias")
                .headers(headers -> headers.setBearerAuth(customerToken))
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(transferId.get());

        webTestClient.post()
                .uri("/transferencias")
                .headers(headers -> headers.setBearerAuth(customerToken))
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body.replace("350000.00", "351000.00"))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("IDEMPOTENCY_KEY_CONFLICT");

        webTestClient.get()
                .uri("/transferencias/{id}", transferId.get())
                .headers(headers -> headers.setBearerAuth(customerToken))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.estado").isEqualTo("PENDIENTE")
                .jsonPath("$.monto").isEqualTo("350000.00");

        webTestClient.get()
                .uri("/transferencias/{id}", transferId.get())
                .headers(headers -> headers.setBearerAuth(token("CC 79855123")))
                .exchange()
                .expectStatus().isNotFound();

        AtomicReference<String> nextCursor = new AtomicReference<>();
        webTestClient.get()
                .uri("/cuentas/4510000117/movimientos?desde=2026-11-18&hasta=2026-11-18&limite=1")
                .headers(headers -> headers.setBearerAuth(customerToken))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.movimientos[0].id").isEqualTo("MOV-88131")
                .jsonPath("$.siguiente").value(value -> nextCursor.set(value.toString()));
        assertNotNull(nextCursor.get());

        webTestClient.get()
                .uri(uriBuilder -> uriBuilder.path("/cuentas/4510000117/movimientos")
                        .queryParam("desde", "2026-11-18")
                        .queryParam("hasta", "2026-11-18")
                        .queryParam("limite", "1")
                        .queryParam("cursor", nextCursor.get())
                        .build())
                .headers(headers -> headers.setBearerAuth(customerToken))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.movimientos[0].id").isEqualTo("MOV-88120");

        webTestClient.get()
                .uri("/cuentas/4510000117/movimientos?desde=2026-11-18&hasta=2026-11-18")
                .headers(headers -> headers.setBearerAuth(token("CC 79855123")))
                .exchange()
                .expectStatus().isNotFound();

        webTestClient.post()
                .uri("/transferencias")
                .headers(headers -> headers.setBearerAuth(customerToken))
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body.replace("350000.00", "350000.50"))
                .exchange()
                .expectStatus().isEqualTo(422)
                .expectBody()
                .jsonPath("$.codigo").isEqualTo("DATOS_INVALIDOS");
    }

    private String token(String subject) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(subject)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .build();
        SecretKey key = new SecretKeySpec(TEST_SECRET, "HmacSHA256");
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        return encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
