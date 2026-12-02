package mx.edu.cetis117.asistencia.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import com.google.cloud.NoCredentials;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "cae.firestore.emulator-host=127.0.0.1:8287")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@EnabledIfSystemProperty(named = "cae.qa.schoolEmulator", matches = "true")
class SchoolRestIsolationTest {
    private static final String ISSUER = "urn:cae:qa:issuer";
    private static final String AUDIENCE = "urn:cae:qa:audience";
    private static final String GROUP = "grupo-comun";
    private static final String STUDENT = "alumno-comun";
    private static final String GROUP_B = "grupo-b-exclusivo";
    private static final String DEVICE = "lector-sintetico";
    private static final byte[] SECRET = new byte[32];

    static {
        new SecureRandom().nextBytes(SECRET);
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @TestBean(methodName = "emulatedFirestore")
    private Firestore firestore;

    static Firestore emulatedFirestore() {
        String host = "127.0.0.1:8287";
        return FirestoreOptions.newBuilder().setProjectId("demo-cae2").setDatabaseId("(default)")
                .setHost(host).setEmulatorHost(host).setCredentials(NoCredentials.getInstance()).build().getService();
    }

    private String escuelaA;
    private String escuelaB;
    private String uidA;
    private String uidB;
    private String tutorA;

    @DynamicPropertySource
    static void configureSyntheticIssuer(DynamicPropertyRegistry registry) {
        registry.add("cae.auth.local.enabled", () -> true);
        registry.add("cae.auth.local.issuer", () -> ISSUER);
        registry.add("cae.auth.local.audience", () -> AUDIENCE);
        registry.add("cae.auth.local.secret-base64", () -> Base64.getEncoder().encodeToString(SECRET));
    }

    @BeforeEach
    void seedTwoSchools() throws Exception {
        String prefix = "qa-rest-" + UUID.randomUUID();
        escuelaA = prefix + "-a";
        escuelaB = prefix + "-b";
        uidA = prefix + "-admin-a";
        uidB = prefix + "-admin-b";
        tutorA = prefix + "-tutor-a";
        seedSchool(escuelaA, uidA, "Alumno ficticio A");
        seedSchool(escuelaB, uidB, "Alumno ficticio B");
        seedMembership(escuelaA, tutorA, "TUTOR", List.of());
        col(escuelaA, "vinculosTutor").document("vinculo-sintetico").set(Map.of(
                "activo", true, "uid", tutorA, "idAlumno", STUDENT)).get();
        col(escuelaB, "grupos").document(GROUP_B).set(Map.of(
                "nombre", "Grupo exclusivo B", "activo", true)).get();
    }

    @Test
    void filtersStudentsOnlyWithinTheAuthorizedSchool() throws Exception {
        mvc.perform(get(route(escuelaA, "/alumnos"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .param("q", "ficticio B"))
                .andExpect(status().isOk()).andExpect(content().json("{}"));
        mvc.perform(get(route(escuelaA, "/alumnos"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .param("q", "ficticio A").param("grupoId", GROUP))
                .andExpect(status().isOk()).andExpect(jsonPath("$['" + STUDENT + "']").exists());
    }

    @Test
    void membershipWriteUpdatesOnlyTheAuthorizedSchoolAndPrivateIndex() throws Exception {
        var membership = Map.of("rol", "TUTOR", "activo", true, "permisos", List.of(), "grupos", List.of());
        mvc.perform(put(route(escuelaB, "/membresias/" + uidB))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON).content(body(membership)))
                .andExpect(status().isNotFound());
        mvc.perform(put(route(escuelaA, "/membresias/" + uidB))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON).content(body(membership)))
                .andExpect(status().isNoContent());
        assertEquals("TUTOR", col(escuelaA, "membresias").document(uidB).get().get().getString("rol"));
        mvc.perform(get("/api/v2/me/escuelas").header(HttpHeaders.AUTHORIZATION, person(uidB)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void authenticatesSignedTokensAndListsOnlyOwnSchool() throws Exception {
        mvc.perform(get(route(escuelaA, "/alumnos")))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(route(escuelaA, "/alumnos"))
                        .header(HttpHeaders.AUTHORIZATION, bearer("firma-no-valida")))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(route(escuelaA, "/alumnos"))
                        .header(HttpHeaders.AUTHORIZATION, bearer(signed(uidA, "PERSONA", null, "audiencia-ajena"))))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(route(escuelaA, "/alumnos"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['alumno-comun'].nombre").value("Alumno ficticio A"));
        mvc.perform(get(route(escuelaB, "/alumnos"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['alumno-comun'].nombre").value("Alumno ficticio B"));
    }

    @Test
    void hidesInaccessibleSchoolAndRejectsMissingPermissionInAccessibleSchool() throws Exception {
        String invisible = mvc.perform(get(route(escuelaB, "/alumnos"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA)))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();
        String nonexistent = mvc.perform(get(route(escuelaA + "-desconocida", "/alumnos"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA)))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();
        assertEquals(json.readTree(nonexistent), json.readTree(invisible));

        mvc.perform(put(route(escuelaA, "/alumnos/nuevo"))
                        .header(HttpHeaders.AUTHORIZATION, person(tutorA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("nombre", "Alumno nuevo", "grupoId", GROUP))))
                .andExpect(status().isForbidden());
        assertFalse(col(escuelaA, "alumnos").document("nuevo").get().get().exists());
    }

    @Test
    void alumnoWritesStayInsideSchoolAndRejectUnknownGroup() throws Exception {
        mvc.perform(put(route(escuelaA, "/alumnos/" + STUDENT))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("nombre", "Alumno A editado", "grupoId", GROUP))))
                .andExpect(status().isNoContent());
        assertEquals("Alumno A editado", col(escuelaA, "alumnos").document(STUDENT).get().get().getString("nombre"));
        assertEquals("Alumno ficticio B", col(escuelaB, "alumnos").document(STUDENT).get().get().getString("nombre"));

        mvc.perform(put(route(escuelaA, "/alumnos/nuevo"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("nombre", "Alumno nuevo", "grupoId", GROUP_B))))
                .andExpect(status().isNotFound());
        assertFalse(col(escuelaA, "alumnos").document("nuevo").get().get().exists());
    }

    @Test
    void csvExportsOnlyOwnScopeWithoutCredentialFields() throws Exception {
        String csv = mvc.perform(get(route(escuelaA, "/alumnos/exportacion"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA)).param("grupoId", GROUP))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("text/csv")))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertTrue(csv.contains("Alumno ficticio A"));
        for (String excluded : List.of("Alumno ficticio B", "codigoTutorHash", "fingerprintId", "credencial-de-prueba")) {
            assertFalse(csv.contains(excluded), excluded);
        }
        String filtered = mvc.perform(get(route(escuelaA, "/alumnos/exportacion"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA)).param("grupoId", GROUP_B))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertFalse(filtered.contains("Alumno ficticio A"));
        assertFalse(filtered.contains("Alumno ficticio B"));
    }

    @Test
    void mixedSchoolCsvFailsWithoutPartialWrites() throws Exception {
        String csv = """
                idAlumno,idGrupo,matricula,nombre,escuelaId
                nuevo-valido,%s,0007,Alumno nuevo,%s
                nuevo-rechazado,%s,0008,Alumno fuera de ambito,%s
                """.formatted(GROUP, escuelaA, GROUP, escuelaB);

        mvc.perform(post(route(escuelaA, "/alumnos/importaciones"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.parseMediaType("text/csv")).content(csv))
                .andExpect(status().isUnprocessableEntity());
        assertFalse(col(escuelaA, "alumnos").document("nuevo-valido").get().get().exists());
        assertFalse(col(escuelaB, "alumnos").document("nuevo-rechazado").get().get().exists());

        String valid = """
                idAlumno,idGrupo,matricula,nombre
                nuevo-valido,%s,0007,Alumno nuevo
                """.formatted(GROUP);
        mvc.perform(post(route(escuelaA, "/alumnos/importaciones"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.parseMediaType("text/csv")).content(valid))
                .andExpect(status().is2xxSuccessful());
        assertEquals("0007", col(escuelaA, "alumnos").document("nuevo-valido").get().get().getString("matricula"));
    }

    @Test
    void signedDeviceIsBoundToItsSchool() throws Exception {
        String event = body(Map.of("eventoId", "evento-sintetico", "referenciaLector", "3",
                "instante", "2026-01-12T14:00:00Z", "direccion", "ENTRADA"));
        String credential = bearer(signed(DEVICE, "DISPOSITIVO", escuelaA, AUDIENCE));
        mvc.perform(post(route(escuelaA, "/asistencia/eventos"))
                        .header(HttpHeaders.AUTHORIZATION, credential)
                        .contentType(MediaType.APPLICATION_JSON).content(event))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registroId").isString());
        mvc.perform(post(route(escuelaB, "/asistencia/eventos"))
                        .header(HttpHeaders.AUTHORIZATION, credential)
                        .contentType(MediaType.APPLICATION_JSON).content(event))
                .andExpect(status().isNotFound());
        assertEquals(1, col(escuelaA, "registros").get().get().size());
        assertTrue(col(escuelaB, "registros").get().get().isEmpty());
    }

    @Test
    void conflictsAcrossScopeSelectorsAreRejectedAndMembershipListIsPrivate() throws Exception {
        mvc.perform(get("/api/v2/me/escuelas").header(HttpHeaders.AUTHORIZATION, person(uidA)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].escuelaId").value(escuelaA));
        mvc.perform(get(route(escuelaA, "/alumnos"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .header("X-Escuela-Id", escuelaB))
                .andExpect(status().isBadRequest());
        mvc.perform(get(route(escuelaA, "/alumnos"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .param("escuelaId", escuelaB))
                .andExpect(status().isBadRequest());
        mvc.perform(get(route(escuelaA, "/alumnos"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .header("X-Escuela-Id", escuelaA)
                        .param("escuelaId", escuelaA))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"));
    }
    private void seedSchool(String school, String uid, String studentName) throws Exception {
        firestore.collection("escuelas").document(school).set(Map.of(
                "activo", true, "nombre", "Escuela ficticia", "zonaHoraria", "America/Mexico_City")).get();
        seedMembership(school, uid, "ADMINISTRADOR", List.of("IMPORTAR", "EXPORTAR"));
        col(school, "grupos").document(GROUP).set(Map.of("nombre", "Grupo ficticio", "activo", true)).get();
        col(school, "alumnos").document(STUDENT).set(Map.of(
                "nombre", studentName, "idGrupo", GROUP, "activo", true, "matricula", "0001",
                "codigoTutorHash", "credencial-de-prueba", "fingerprintId", "rastro-sintetico")).get();
        col(school, "dispositivos").document(DEVICE).set(Map.of("activo", true, "versionCredencial", 1L)).get();
        col(school, "asignacionesLector").document(DEVICE + ":3").set(Map.of(
                "activo", true, "idAlumno", STUDENT, "idDispositivo", DEVICE)).get();
    }

    private void seedMembership(String school, String uid, String role, List<String> permissions) throws Exception {
        var account = firestore.collection("cuentas").document(uid);
        account.set(Map.of("activo", true)).get();
        account.collection("escuelas").document(school).set(Map.of("activo", true)).get();
        col(school, "membresias").document(uid).set(Map.of(
                "activo", true, "rol", role, "permisos", permissions)).get();
    }

    private CollectionReference col(String school, String collection) {
        return firestore.collection("escuelas").document(school).collection(collection);
    }

    private String body(Object value) throws Exception {
        return json.writeValueAsString(value);
    }

    private static String route(String school, String suffix) {
        return "/api/v2/escuelas/" + school + suffix;
    }

    private String person(String uid) throws Exception {
        return bearer(signed(uid, "PERSONA", null, AUDIENCE));
    }

    private String signed(String subject, String type, String school, String audience) throws Exception {
        Instant now = Instant.now();
        var claims = new LinkedHashMap<String, Object>(Map.of("sub", subject, "iss", ISSUER,
                "aud", audience, "iat", now.getEpochSecond(), "exp", now.plusSeconds(300).getEpochSecond(), "tipo", type));
        if (school != null) {
            claims.put("escuelaId", school);
            claims.put("versionCredencial", 1L);
        }
        var encoding = Base64.getUrlEncoder().withoutPadding();
        String payload = encoding.encodeToString(json.writeValueAsBytes(Map.of("alg", "HS256", "typ", "JWT")))
                + "." + encoding.encodeToString(json.writeValueAsBytes(claims));
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET, "HmacSHA256"));
        return payload + "." + encoding.encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.US_ASCII)));
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}




