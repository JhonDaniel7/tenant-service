package com.tenant_service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Postgres vero + migrazioni Liquibase vere: verifica schema, seed, regole e permessi end-to-end. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TenantApiIntegrationTest {

    private static final String BEA_JAIMES_ID = "00000000-0000-0000-0000-000000000001";
    private static final String INTERNAL_KEY = "test-internal-key";
    private static final SecretKey JWT_KEY = Keys.secretKeyFor(SignatureAlgorithm.HS256);

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.liquibase.user", POSTGRES::getUsername);
        registry.add("spring.liquibase.password", POSTGRES::getPassword);
        registry.add("security.jwt.secret-key", () -> Encoders.BASE64.encode(JWT_KEY.getEncoded()));
        registry.add("security.internal.api-key", () -> INTERNAL_KEY);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ---------- seed e risoluzione ----------

    @Test
    void beaJaimesIsSeededWithFixedIdAndResolvesFromLocalhostInDev() throws Exception {
        mvc.perform(internal(get("/api/v1/internal/tenants/resolve").param("host", "LOCALHOST:4200")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value(BEA_JAIMES_ID))
                .andExpect(jsonPath("$.slug").value("bea-jaimes"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void resolveUnknownOrInvalidHostIs404() throws Exception {
        mvc.perform(internal(get("/api/v1/internal/tenants/resolve").param("host", "sconosciuto.example")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
        mvc.perform(internal(get("/api/v1/internal/tenants/resolve").param("host", "not a host")))
                .andExpect(status().isNotFound());
    }

    // ---------- permessi ----------

    @Test
    void resolveRequiresTheInternalKey() throws Exception {
        mvc.perform(get("/api/v1/internal/tenants/resolve").param("host", "localhost"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/internal/tenants/resolve").param("host", "localhost")
                        .header("X-Internal-Api-Key", "sbagliata"))
                .andExpect(status().isUnauthorized());
        // Neanche il gestore della piattaforma: e' un'API per i servizi
        mvc.perform(asPlatformAdmin(get("/api/v1/internal/tenants/resolve").param("host", "localhost")))
                .andExpect(status().isForbidden());
    }

    @Test
    void tenantManagementIsOnlyForPlatformAdmin() throws Exception {
        mvc.perform(get("/api/v1/tenants")).andExpect(status().isUnauthorized());
        // ADMIN e' l'amministratore di un negozio: non puo' vedere gli altri negozi
        mvc.perform(get("/api/v1/tenants").header("Authorization", "Bearer " + token("ADMIN")))
                .andExpect(status().isForbidden());
        mvc.perform(internal(get("/api/v1/tenants"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/tenants").header("Authorization", "Bearer non-un-token"))
                .andExpect(status().isUnauthorized());
        mvc.perform(asPlatformAdmin(get("/api/v1/tenants"))).andExpect(status().isOk());
    }

    @Test
    void unknownPathsAreClosedByDefault() throws Exception {
        mvc.perform(asPlatformAdmin(get("/api/v1/qualcosa"))).andExpect(status().isForbidden());
    }

    // ---------- ciclo di vita di un tenant ----------

    @Test
    void createTenantWithDomainsThenResolveSuspendAndManageDomains() throws Exception {
        String slug = "cugina-" + shortId();
        String shop = slug + ".example.com";

        JsonNode created = json(mvc.perform(asPlatformAdmin(post("/api/v1/tenants"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"slug": "%s", "name": "  Negozio Cugina ",
                                 "domains": [{"domain": "WWW.%s."}, {"domain": "%s"}]}
                                """.formatted(slug.toUpperCase(), shop, shop)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value(slug))
                .andExpect(jsonPath("$.name").value("Negozio Cugina"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.domains.length()").value(2))
                .andReturn().getResponse().getContentAsString());
        String tenantId = created.get("id").asText();

        // Il primo dominio e' il primario, salvato normalizzato
        assertThat(created.get("domains").get(0).get("domain").asText()).isEqualTo("www." + shop);
        assertThat(created.get("domains").get(0).get("primary").asBoolean()).isTrue();
        assertThat(created.get("domains").get(1).get("primary").asBoolean()).isFalse();

        mvc.perform(internal(get("/api/v1/internal/tenants/resolve").param("host", shop + ":443")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value(tenantId));

        // Nuovo dominio primario: il vecchio primario smette di esserlo
        JsonNode withThird = json(mvc.perform(asPlatformAdmin(post("/api/v1/tenants/{id}/domains", tenantId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"domain\": \"shop.%s\", \"primary\": true}".formatted(shop)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        assertThat(primaryDomains(withThird)).containsExactly("shop." + shop);

        // Rimuovo il primario: il piu' vecchio rimasto diventa primario
        String thirdId = domainId(withThird, "shop." + shop);
        mvc.perform(asPlatformAdmin(delete("/api/v1/tenants/{id}/domains/{d}", tenantId, thirdId)))
                .andExpect(status().isNoContent());
        JsonNode afterDelete = json(mvc.perform(asPlatformAdmin(get("/api/v1/tenants/{id}", tenantId)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertThat(primaryDomains(afterDelete)).containsExactly("www." + shop);
        mvc.perform(internal(get("/api/v1/internal/tenants/resolve").param("host", "shop." + shop)))
                .andExpect(status().isNotFound());

        // Sospensione: la risoluzione funziona ancora, ma dice SUSPENDED
        mvc.perform(asPlatformAdmin(patch("/api/v1/tenants/{id}", tenantId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"SUSPENDED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"))
                .andExpect(jsonPath("$.name").value("Negozio Cugina"));
        mvc.perform(internal(get("/api/v1/internal/tenants/resolve").param("host", shop)))
                .andExpect(jsonPath("$.status").value("SUSPENDED"));
    }

    @Test
    void duplicatesAreRejected() throws Exception {
        String slug = "dup-" + shortId();
        mvc.perform(asPlatformAdmin(post("/api/v1/tenants")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\": \"%s\", \"name\": \"Dup\", \"domains\": [{\"domain\": \"%s.example.com\"}]}".formatted(slug, slug)))
                .andExpect(status().isCreated());

        mvc.perform(asPlatformAdmin(post("/api/v1/tenants")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\": \"%s\", \"name\": \"Altro\"}".formatted(slug)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SLUG_ALREADY_EXISTS"));

        // Il dominio di un altro tenant (anche scritto diversamente) non si puo' prendere
        mvc.perform(asPlatformAdmin(post("/api/v1/tenants")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\": \"other-%s\", \"name\": \"Altro\", \"domains\": [{\"domain\": \"%s.EXAMPLE.com.\"}]}".formatted(slug, slug)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOMAIN_ALREADY_EXISTS"));
        mvc.perform(asPlatformAdmin(post("/api/v1/tenants/{id}/domains", BEA_JAIMES_ID)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"domain\": \"%s.example.com\"}".formatted(slug)))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidInputIs400() throws Exception {
        mvc.perform(asPlatformAdmin(post("/api/v1/tenants")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\": \"admin\", \"name\": \"X\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SLUG"));
        mvc.perform(asPlatformAdmin(post("/api/v1/tenants")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\": \"ok-%s\", \"name\": \"X\", \"domains\": [{\"domain\": \"https://x.com\"}]}".formatted(shortId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_DOMAIN"));
        mvc.perform(asPlatformAdmin(post("/api/v1/tenants")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\": \"ok-%s\", \"name\": \"   \"}".formatted(shortId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_NAME"));
        mvc.perform(asPlatformAdmin(post("/api/v1/tenants")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Senza slug\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(asPlatformAdmin(get("/api/v1/tenants/non-un-uuid")))
                .andExpect(status().isBadRequest());
        mvc.perform(asPlatformAdmin(get("/api/v1/tenants/{id}", UUID.randomUUID())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
    }

    // ---------- helper ----------

    private static MockHttpServletRequestBuilder internal(MockHttpServletRequestBuilder request) {
        return request.header("X-Internal-Api-Key", INTERNAL_KEY);
    }

    private static MockHttpServletRequestBuilder asPlatformAdmin(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token("PLATFORM_ADMIN"));
    }

    private static String token(String role) {
        return Jwts.builder()
                .claim("role", role)
                .setSubject("test@example.com")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(JWT_KEY)
                .compact();
    }

    private JsonNode json(String body) throws Exception {
        return objectMapper.readTree(body);
    }

    private static java.util.List<String> primaryDomains(JsonNode tenant) {
        java.util.List<String> primaries = new java.util.ArrayList<>();
        tenant.get("domains").forEach(d -> {
            if (d.get("primary").asBoolean()) {
                primaries.add(d.get("domain").asText());
            }
        });
        return primaries;
    }

    private static String domainId(JsonNode tenant, String domain) {
        for (JsonNode d : tenant.get("domains")) {
            if (d.get("domain").asText().equals(domain)) {
                return d.get("id").asText();
            }
        }
        throw new AssertionError("dominio non trovato: " + domain);
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
