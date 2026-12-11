package edu.tecmm.ksllg.crudspringboot;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * Pruebas de extremo a extremo de la seguridad: registro, login con JWT
 * y reglas de acceso por rol en cada ruta.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTests {

    private static final AtomicInteger SEQ = new AtomicInteger();

    private static final String ADMIN_USER = "admin";
    private static final String ADMIN_PASSWORD = "AdminTest123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    // ---------- Rutas públicas / autenticación ----------

    @Test
    void sinTokenLasRutasProtegidasResponden401() throws Exception {
        mvc.perform(get("/api/v0/customers/all"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/api/v0/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v0/users/all")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInvalidoResponde401() throws Exception {
        mvc.perform(get("/api/v0/customers/all").header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registroCreaUsuarioConRolUserYSinPassword() throws Exception {
        String username = uniqueName();
        mvc.perform(post("/api/v0/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(username, "Password123")))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void registroDuplicadoResponde409() throws Exception {
        String username = uniqueName();
        register(username, "Password123");
        mvc.perform(post("/api/v0/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(username.toUpperCase(), "Password123")))
                .andExpect(status().isConflict());
    }

    @Test
    void registroInvalidoResponde400ConErroresPorCampo() throws Exception {
        mvc.perform(post("/api/v0/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"a\",\"email\":\"no-es-email\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void loginConPasswordIncorrectoResponde401() throws Exception {
        String username = uniqueName();
        register(username, "Password123");
        mvc.perform(post("/api/v0/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(username, "otraClave999")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meDevuelveElUsuarioDelToken() throws Exception {
        String username = uniqueName();
        register(username, "Password123");
        String token = login(username, "Password123");
        mvc.perform(get("/api/v0/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username));
    }

    // ---------- Reglas por rol en /customers ----------

    @Test
    void usuarioConRolUserPuedeLeerPeroNoEscribirCustomers() throws Exception {
        String username = uniqueName();
        register(username, "Password123");
        String token = login(username, "Password123");

        mvc.perform(get("/api/v0/customers/all").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v0/customers/create").header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(customerJson("Ana", 30)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(put("/api/v0/customers/update/1").header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(customerJson("Ana", 30)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v0/customers/delete/1").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminHaceElCrudCompletoDeCustomers() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);

        MvcResult created = mvc.perform(post("/api/v0/customers/create")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(customerJson("Luis", 25)))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.name").value("Luis"))
                .andReturn();
        Number id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mvc.perform(put("/api/v0/customers/update/" + id).header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(customerJson("Luis Pérez", 26)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Luis Pérez"))
                .andExpect(jsonPath("$.age").value(26));

        mvc.perform(delete("/api/v0/customers/delete/" + id).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v0/customers/" + id).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void customerInvalidoOIdInexistenteDevuelvenErroresClaros() throws Exception {
        String token = login(ADMIN_USER, ADMIN_PASSWORD);

        mvc.perform(post("/api/v0/customers/create").header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\",\"age\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.age").exists());

        mvc.perform(put("/api/v0/customers/update/999999").header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(customerJson("X", 1)))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/v0/customers/abc").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isBadRequest());
    }

    // ---------- Administración de usuarios ----------

    @Test
    void soloAdminPuedeAdministrarUsuarios() throws Exception {
        String username = uniqueName();
        register(username, "Password123");
        String userToken = login(username, "Password123");
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);

        mvc.perform(get("/api/v0/users/all").header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v0/users/all").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", hasItem(username)))
                .andExpect(jsonPath("$[*].password").isEmpty());
    }

    @Test
    void adminPromueveUsuarioYElNuevoTokenTieneRolAdmin() throws Exception {
        String username = uniqueName();
        long id = register(username, "Password123");
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);

        mvc.perform(put("/api/v0/users/" + id + "/roles").header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"ROLE_USER\",\"ROLE_ADMIN\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", hasItem("ROLE_ADMIN")));

        String newToken = login(username, "Password123");
        mvc.perform(post("/api/v0/customers/create").header(HttpHeaders.AUTHORIZATION, bearer(newToken))
                .contentType(MediaType.APPLICATION_JSON).content(customerJson("Promovido", 40)))
                .andExpect(status().isCreated());
    }

    @Test
    void usuarioDeshabilitadoNoPuedeIniciarSesion() throws Exception {
        String username = uniqueName();
        long id = register(username, "Password123");
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);

        mvc.perform(patch("/api/v0/users/" + id + "/status").header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mvc.perform(post("/api/v0/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(username, "Password123")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminNoPuedeQuitarseSuRolNiEliminarseASiMismo() throws Exception {
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);
        MvcResult me = mvc.perform(get("/api/v0/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andReturn();
        Number adminId = JsonPath.read(me.getResponse().getContentAsString(), "$.id");

        mvc.perform(put("/api/v0/users/" + adminId + "/roles").header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"ROLE_USER\"]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/v0/users/delete/" + adminId).header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminEliminaUsuario() throws Exception {
        String username = uniqueName();
        long id = register(username, "Password123");
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);

        mvc.perform(delete("/api/v0/users/delete/" + id).header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v0/users/all").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(jsonPath("$[*].username", not(hasItem(username))));
    }

    @Test
    void rutasNoDeclaradasSeDeniegan() throws Exception {
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);
        mvc.perform(get("/api/v0/otra-cosa").header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isForbidden());
    }

    // ---------- Validación del JWT (expiración, emisor, firma) ----------

    @Test
    void tokenExpiradoResponde401() throws Exception {
        long adminId = currentUserId(login(ADMIN_USER, ADMIN_PASSWORD));
        Instant past = Instant.now().minus(Duration.ofHours(2));
        String token = mint(jwtEncoder, "crudspringboot", past, past.plus(Duration.ofMinutes(5)), ADMIN_USER, adminId);
        mvc.perform(get("/api/v0/customers/all").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenDeOtroEmisorResponde401() throws Exception {
        long adminId = currentUserId(login(ADMIN_USER, ADMIN_PASSWORD));
        Instant now = Instant.now();
        String token = mint(jwtEncoder, "otro-emisor", now, now.plus(Duration.ofMinutes(5)), ADMIN_USER, adminId);
        mvc.perform(get("/api/v0/customers/all").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenFirmadoConOtraClaveResponde401() throws Exception {
        long adminId = currentUserId(login(ADMIN_USER, ADMIN_PASSWORD));
        JwtEncoder foreign = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(
                "otra-clave-distinta-de-mas-de-32-bytes!!".getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        Instant now = Instant.now();
        String token = mint(foreign, "crudspringboot", now, now.plus(Duration.ofMinutes(5)), ADMIN_USER, adminId);
        mvc.perform(get("/api/v0/customers/all").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInvalidoNoBloqueaElLogin() throws Exception {
        mvc.perform(post("/api/v0/auth/login").header(HttpHeaders.AUTHORIZATION, "Bearer token.vencido.xyz")
                .contentType(MediaType.APPLICATION_JSON).content(loginJson(ADMIN_USER, ADMIN_PASSWORD)))
                .andExpect(status().isOk());
    }

    // ---------- Los cambios en BD aplican aunque el token siga vigente ----------

    @Test
    void adminDegradadoNoPuedeUsarSuTokenViejoParaRestaurarse() throws Exception {
        String username = uniqueName();
        long id = register(username, "Password123");
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);
        setRoles(adminToken, id, "[\"ROLE_USER\",\"ROLE_ADMIN\"]");
        String oldToken = login(username, "Password123"); // token con ROLE_ADMIN

        setRoles(adminToken, id, "[\"ROLE_USER\"]");

        mvc.perform(put("/api/v0/users/" + id + "/roles").header(HttpHeaders.AUTHORIZATION, bearer(oldToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"ROLE_ADMIN\"]}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v0/customers/create").header(HttpHeaders.AUTHORIZATION, bearer(oldToken))
                .contentType(MediaType.APPLICATION_JSON).content(customerJson("X", 1)))
                .andExpect(status().isForbidden());
        // Lectura sigue permitida porque conserva ROLE_USER.
        mvc.perform(get("/api/v0/customers/all").header(HttpHeaders.AUTHORIZATION, bearer(oldToken)))
                .andExpect(status().isOk());
    }

    @Test
    void tokenDeUsuarioDeshabilitadoOEliminadoResponde401() throws Exception {
        String disabledName = uniqueName();
        long disabledId = register(disabledName, "Password123");
        String disabledToken = login(disabledName, "Password123");

        String deletedName = uniqueName();
        long deletedId = register(deletedName, "Password123");
        String deletedToken = login(deletedName, "Password123");

        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);
        mvc.perform(patch("/api/v0/users/" + disabledId + "/status").header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/v0/users/delete/" + deletedId).header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v0/customers/all").header(HttpHeaders.AUTHORIZATION, bearer(disabledToken)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v0/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(deletedToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenDeUsuarioEliminadoNoSirveParaOtroConElMismoNombre() throws Exception {
        String username = uniqueName();
        long id = register(username, "Password123");
        String oldToken = login(username, "Password123");
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);
        mvc.perform(delete("/api/v0/users/delete/" + id).header(HttpHeaders.AUTHORIZATION, bearer(adminToken)))
                .andExpect(status().isNoContent());
        register(username, "OtraClave123"); // mismo nombre, id distinto

        mvc.perform(get("/api/v0/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(oldToken)))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Más reglas de acceso y validaciones ----------

    @Test
    void usuarioConRolUserNoPuedeUsarNingunaRutaDeAdministracion() throws Exception {
        String username = uniqueName();
        long id = register(username, "Password123");
        String token = login(username, "Password123");

        mvc.perform(get("/api/v0/users/" + id).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v0/users/" + id + "/roles").header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"ROLE_ADMIN\"]}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/v0/users/" + id + "/status").header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v0/users/delete/" + id).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminNoPuedeDeshabilitarse() throws Exception {
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);
        long adminId = currentUserId(adminToken);
        mvc.perform(patch("/api/v0/users/" + adminId + "/status").header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emailDuplicadoConMayusculasResponde409() throws Exception {
        String first = uniqueName();
        register(first, "Password123");
        String json = "{\"username\":\"" + uniqueName() + "\",\"email\":\"" + first.toUpperCase()
                + "@MAIL.COM\",\"password\":\"Password123\"}";
        mvc.perform(post("/api/v0/auth/register").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict());
    }

    @Test
    void passwordConMasDe72BytesResponde400() throws Exception {
        String password = "ñ".repeat(40); // 40 caracteres, pero 80 bytes en UTF-8
        mvc.perform(post("/api/v0/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(uniqueName(), password)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void rolInexistenteResponde400() throws Exception {
        String adminToken = login(ADMIN_USER, ADMIN_PASSWORD);
        long id = register(uniqueName(), "Password123");
        mvc.perform(put("/api/v0/users/" + id + "/roles").header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"ROLE_SUPERUSER\"]}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Utilidades ----------

    private long currentUserId(String token) throws Exception {
        MvcResult me = mvc.perform(get("/api/v0/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andReturn();
        Number id = JsonPath.read(me.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private void setRoles(String adminToken, long id, String rolesJsonArray) throws Exception {
        mvc.perform(put("/api/v0/users/" + id + "/roles").header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON).content("{\"roles\":" + rolesJsonArray + "}"))
                .andExpect(status().isOk());
    }

    private static String mint(JwtEncoder encoder, String issuer, Instant issuedAt, Instant expiresAt,
            String subject, long uid) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(subject)
                .claim("uid", uid)
                .claim("roles", List.of("ROLE_ADMIN"))
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    private static String uniqueName() {
        return "user" + SEQ.incrementAndGet() + "_" + System.nanoTime() % 100000;
    }

    private long register(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/v0/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(username, password)))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/v0/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(username, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static String registerJson(String username, String password) {
        return "{\"username\":\"" + username + "\",\"email\":\"" + username.toLowerCase()
                + "@mail.com\",\"password\":\"" + password + "\"}";
    }

    private static String loginJson(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }

    private static String customerJson(String name, int age) {
        return "{\"name\":\"" + name + "\",\"age\":" + age + "}";
    }
}
