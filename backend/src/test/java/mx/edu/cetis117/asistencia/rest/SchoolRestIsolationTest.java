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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"cae.firestore.emulator-host=127.0.0.1:8287", "server.address=127.0.0.1",
        "cae.web.local=true"})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@EnabledIfSystemProperty(named = "cae.qa.schoolEmulator", matches = "true")
class SchoolRestIsolationTest {
    private static final String PLATFORM_KEY = UUID.randomUUID().toString();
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
    @Test
    void platformCreatesSchoolAndSuperUserDelegatesOnlyWithinOwnSchool() throws Exception {
        String school = "alta-" + UUID.randomUUID();
        String admin = "admin-" + UUID.randomUUID();
        String platformId = "plat-" + UUID.randomUUID();
        firestore.collection("CAEUsuariosSistema").document(platformId).set(Map.of(
                "idUsuario", platformId, "nombre", "Plataforma ficticia", "activo", true,
                "EsSuperUsuario", true, "codigoHash", PLATFORM_KEY)).get();
        String legacyCode = UUID.randomUUID().toString();
        String legacyHash = mx.edu.cetis117.asistencia.escuela.rest.onboarding.SystemAccessCodes
                .encode(legacyCode).substring("pbkdf2:".length());
        String legacyId = "hash-" + UUID.randomUUID();
        firestore.collection("CAEUsuariosSistema").document(legacyId).create(Map.of(
                "idUsuario", legacyId, "nombre", "Usuario ficticio", "activo", true,
                "EsSuperUsuario", false, "escuelaId", escuelaB, "codigoHash", legacyHash)).get();
        loginByCode(legacyCode, "ADMINISTRADOR", null);
        String splitCode = UUID.randomUUID().toString();
        String splitHash = mx.edu.cetis117.asistencia.escuela.rest.onboarding.SystemAccessCodes
                .encode(splitCode).substring("pbkdf2:".length());
        String splitId = "split-" + UUID.randomUUID();
        firestore.collection("CAEUsuariosSistema").document(splitId).create(Map.of(
                "idUsuario", splitId, "nombre", "Usuario ficticio", "activo", true,
                "EsSuperUsuario", false, "escuelaId", escuelaB, "codigoVerificador", splitHash)).get();
        loginByCode(splitCode, "ADMINISTRADOR", null);
        var platformResponse = mvc.perform(post("/api/v2/sesiones/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("codigo", PLATFORM_KEY))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("PLATAFORMA"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String platformSession = "Bearer " + json.readTree(platformResponse).path("token").asText();
        String manual = "manual-" + UUID.randomUUID();
        var legacyUser = new LinkedHashMap<String, Object>(Map.of(
                "nombre", "Usuario ficticio", "rol", "SYSADMIN", "codigoSeguridad", manual));
        var created = mvc.perform(post("/api/usuarios-sistema").header("X-Codigo-Sistema", PLATFORM_KEY)
                        .contentType(MediaType.APPLICATION_JSON).content(body(legacyUser)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String legacyUserId = json.readTree(created).path("idUsuario").asText();
        String legacyFirst = codigoEmitido(created);
        legacyUser.put("nombre", "Usuario ficticio editado");
        String legacyPath = "/api/usuarios-sistema/" + legacyUserId;
        var legacyRenewal = mvc.perform(post(legacyPath + "/generar-clave").header("X-Codigo-Sistema", PLATFORM_KEY))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String legacyAdminCode = codigoEmitido(legacyRenewal);
        legacyUser.put("renovacionId", json.readTree(legacyRenewal).path("renovacionId").asText());
        mvc.perform(put(legacyPath)
                        .header("X-Codigo-Sistema", PLATFORM_KEY).contentType(MediaType.APPLICATION_JSON).content(body(legacyUser)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.codigoGenerado").doesNotExist());
        assertFalse(legacyFirst.equals(legacyAdminCode));
        var storedAccount = firestore.collection("CAEUsuariosSistema").whereEqualTo("idUsuario", legacyUserId)
                .get().get().getDocuments().getFirst();
        assertTrue(storedAccount.getString("codigoHash").startsWith("pbkdf2:"));
        assertFalse(storedAccount.contains("codigoVerificador"));
        assertFalse(storedAccount.contains("codigoHuella"));
        mvc.perform(post("/api/acceso/validar").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("codigo", legacyAdminCode))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.idUsuario").value(legacyUserId));
        mvc.perform(post("/api/v2/sesiones/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("codigo", ""))))
                .andExpect(status().isUnauthorized());
        var alta = Map.of("escuelaId", school, "nombre", "Escuela sintética alta",
                "zonaHoraria", "America/Mexico_City", "clave", manual,
                "nombreUsuario", "Superusuario ficticio");
        mvc.perform(post("/api/v2/plataforma/escuelas").header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON).content(body(alta)))
                .andExpect(status().isUnauthorized());
        String schoolKey = codigoEmitido(mvc.perform(post("/api/v2/plataforma/escuelas")
                        .header(HttpHeaders.AUTHORIZATION, platformSession).contentType(MediaType.APPLICATION_JSON).content(body(alta)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String superSession = loginByCode(schoolKey, "SUPERUSUARIO", alta.get("nombre"));
        mvc.perform(post("/api/v2/plataforma/escuelas").header(HttpHeaders.AUTHORIZATION, superSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(alta)))
                .andExpect(status().isForbidden());
        var raceA = new LinkedHashMap<>(alta);
        var raceB = new LinkedHashMap<>(alta);
        String racingCode = UUID.randomUUID().toString();
        raceA.put("escuelaId", "race-a-" + UUID.randomUUID());
        raceB.put("escuelaId", "race-b-" + UUID.randomUUID());
        raceA.put("clave", racingCode);
        raceB.put("clave", racingCode);
        try (var executor = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var gate = new java.util.concurrent.CyclicBarrier(2);
            var first = executor.submit(() -> createConcurrentSchool(gate, platformSession, raceA));
            var second = executor.submit(() -> createConcurrentSchool(gate, platformSession, raceB));
            assertFalse(first.get(45, java.util.concurrent.TimeUnit.SECONDS)
                    .equals(second.get(45, java.util.concurrent.TimeUnit.SECONDS)));
        }
        var nuevo = Map.of("usuario", admin, "clave", manual, "nombre", "Admin ficticio");
        String adminKey = codigoEmitido(mvc.perform(post(route(school, "/administradores"))
                        .header(HttpHeaders.AUTHORIZATION, superSession).contentType(MediaType.APPLICATION_JSON).content(body(nuevo)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertFalse(schoolKey.equals(adminKey));
        String adminSession = loginByCode(adminKey, "ADMINISTRADOR", alta.get("nombre"));
        String editRoute = "/api/v2/usuarios-sistema/" + admin;
        var edit = Map.of("nombre", "Administrador ficticio editado", "rol", "SYSADMIN",
                "tituloPuesto", "Control escolar", "activo", true);
        mvc.perform(put("/api/v2/usuarios-sistema/" + legacyId).header(HttpHeaders.AUTHORIZATION, adminSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(edit)))
                .andExpect(status().isNotFound());
        mvc.perform(put(editRoute).header(HttpHeaders.AUTHORIZATION, platformSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(edit)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v2/me/escuelas").header(HttpHeaders.AUTHORIZATION, adminSession))
                .andExpect(status().isOk());
        var preview = mvc.perform(post(editRoute + "/generar-clave").header(HttpHeaders.AUTHORIZATION, platformSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String updatedCode = codigoEmitido(preview);
        assertFalse(adminKey.equals(updatedCode));
        mvc.perform(post("/api/v2/sesiones/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("codigo", updatedCode))))
                .andExpect(status().isUnauthorized());
        var renewal = new LinkedHashMap<String, Object>(edit);
        renewal.put("renovacionId", json.readTree(preview).path("renovacionId").asText());
        mvc.perform(put(editRoute).header(HttpHeaders.AUTHORIZATION, adminSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(renewal)))
                .andExpect(status().isConflict());
        mvc.perform(put(editRoute).header(HttpHeaders.AUTHORIZATION, platformSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(renewal)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v2/me/escuelas").header(HttpHeaders.AUTHORIZATION, adminSession))
                .andExpect(status().isUnauthorized());
        adminKey = updatedCode;
        adminSession = loginByCode(adminKey, "ADMINISTRADOR", alta.get("nombre"));
        var edited = firestore.collection("CAEUsuariosSistema").document(admin).get().get();
        assertEquals("Administrador ficticio editado", edited.getString("nombre"));
        assertEquals(school, edited.getString("escuelaId"));
        assertEquals(false, edited.getBoolean("EsSuperUsuario"));
        mvc.perform(get("/api/v2/usuarios-sistema").header(HttpHeaders.AUTHORIZATION, platformSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.idUsuario == '" + legacyId + "')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.idUsuario == '" + admin + "')]").isNotEmpty())
                .andExpect(jsonPath("$..codigoHash").isEmpty());
        mvc.perform(get("/api/v2/usuarios-sistema").param("escuelaId", escuelaB)
                        .header(HttpHeaders.AUTHORIZATION, adminSession))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v2/usuarios-sistema").header(HttpHeaders.AUTHORIZATION, adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.escuelaId != '" + school + "')]").isEmpty())
                .andExpect(jsonPath("$[?(@.idUsuario == '" + admin + "' && @.esSuperUsuario == false)]").isNotEmpty())
                .andExpect(jsonPath("$..codigoHash").isEmpty());
        assertTrue(firestore.collection("CAEUsuariosSistema").document(admin).get().get()
                .getString("codigoHash").startsWith("pbkdf2:"));
        login(admin, adminKey, "ADMINISTRADOR");
        mvc.perform(post(route(escuelaB, "/administradores")).header(HttpHeaders.AUTHORIZATION, adminSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(nuevo)))
                .andExpect(status().isForbidden());
        String newAdmin = "admin-" + UUID.randomUUID();
        var newAccount = Map.of("usuario", newAdmin, "clave", UUID.randomUUID().toString(), "nombre", "Alta ficticia");
        mvc.perform(post(route(school, "/administradores")).header(HttpHeaders.AUTHORIZATION, adminSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(newAccount)))
                .andExpect(status().isCreated());
        var editBySchool = Map.of("nombre", "Edición escolar", "rol", "PLATAFORMA", "activo", false);
        mvc.perform(put("/api/v2/usuarios-sistema/" + newAdmin).header(HttpHeaders.AUTHORIZATION, adminSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(editBySchool)))
                .andExpect(status().isNoContent());
        var deactivated = firestore.collection("CAEUsuariosSistema").document(newAdmin).get().get();
        assertEquals(school, deactivated.getString("escuelaId"));
        assertEquals("Edición escolar", deactivated.getString("nombre"));
        assertEquals("SYSADMIN", deactivated.getString("rol"));
        assertEquals(false, deactivated.getBoolean("activo"));
        assertEquals(false, deactivated.getBoolean("EsSuperUsuario"));
        mvc.perform(put(editRoute).header(HttpHeaders.AUTHORIZATION, adminSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(editBySchool)))
                .andExpect(status().isBadRequest());
        mvc.perform(put(route(school, "/grupos/g-demo")).header(HttpHeaders.AUTHORIZATION, adminSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("nombre", "Grupo ficticio"))))
                .andExpect(status().isNoContent());
        mvc.perform(put(route(school, "/grupos/g-demo/horarios/base")).header(HttpHeaders.AUTHORIZATION, superSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("entrada", "08:00", "salida", "14:00"))))
                .andExpect(status().isNoContent());
        mvc.perform(put(route(school, "/alumnos/a-demo")).header(HttpHeaders.AUTHORIZATION, adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("grupoId", "g-demo", "nombre", "Alumno ficticio"))))
                .andExpect(status().isNoContent());
        mvc.perform(put(route(escuelaB, "/grupos/g-demo")).header(HttpHeaders.AUTHORIZATION, adminSession)
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("nombre", "Grupo ficticio"))))
                .andExpect(status().isNotFound());
        assertTrue(col(school, "grupos").document("g-demo").collection("horarios").document("base").get().get().exists());
        assertTrue(col(school, "alumnos").document("a-demo").get().get().exists());
        assertFalse(col(escuelaB, "grupos").document("g-demo").get().get().exists());

        var invalidCode = Map.of("codigo", UUID.randomUUID().toString());
        mvc.perform(post("/api/v2/sesiones/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content(body(invalidCode)))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("identidad_no_valida"));

        firestore.collection("CAEUsuariosSistema").document(admin)
                .update("accesoSoloLocal", true).get();
        mvc.perform(post("/api/v2/sesiones/codigo")
                        .header(HttpHeaders.ORIGIN, "http://127.0.0.1:5173")
                        .header(HttpHeaders.REFERER, "http://127.0.0.1:5173/")
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("codigo", adminKey))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error").value("permiso_insuficiente"));

        String incompatibleCode = UUID.randomUUID().toString();
        String incompatibleId = "local-qa-" + UUID.randomUUID();
        firestore.collection("CAEUsuariosSistema").document(incompatibleId).create(Map.of(
                "idUsuario", incompatibleId, "nombre", "Usuario ficticio", "activo", true,
                "EsSuperUsuario", true, "accesoSoloLocal", true, "codigoHash", incompatibleCode)).get();
        mvc.perform(post("/api/v2/sesiones/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("codigo", incompatibleCode))))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/acceso/validar").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("codigo", incompatibleCode))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.valido").value(false));
    }

    private String createConcurrentSchool(java.util.concurrent.CyclicBarrier gate, String session,
            Map<String, String> fields) throws Exception {
        gate.await(10, java.util.concurrent.TimeUnit.SECONDS);
        return codigoEmitido(mvc.perform(post("/api/v2/plataforma/escuelas").header(HttpHeaders.AUTHORIZATION, session)
                .contentType(MediaType.APPLICATION_JSON).content(body(fields)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private String codigoEmitido(String response) throws Exception {
        String code = json.readTree(response).path("codigoGenerado").asText();
        assertTrue(code.matches("[0-9]{6}"));
        return code;
    }

    private String loginByCode(String code, String role, String nombreEscuela) throws Exception {
        var response = mvc.perform(post("/api/v2/sesiones/codigo").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("codigo", code))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value(role))
                .andExpect(jsonPath("$.nombreEscuela").value(org.hamcrest.Matchers.is(nombreEscuela)))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return "Bearer " + json.readTree(response).path("token").asText();
    }

    private String login(String usuario, String clave, String rol) throws Exception {
        var response = mvc.perform(post("/api/v2/sesiones").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("usuario", usuario, "clave", clave))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value(rol))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return "Bearer " + json.readTree(response).path("token").asText();
    }

    @TestBean(methodName = "emulatedFirestore")
    private Firestore firestore;

    static Firestore emulatedFirestore() {
        String host = "127.0.0.1:8287";
        return FirestoreOptions.newBuilder().setProjectId("demo-cae2")
                .setDatabaseId("qa-rest-" + UUID.randomUUID().toString().substring(0, 8))
                .setHost(host).setEmulatorHost(host).setCredentials(NoCredentials.getInstance()).build().getService();
    }

    private String escuelaA;
    private String escuelaB;
    private String uidA;
    private String uidB;
    private String tutorA;

    @DynamicPropertySource
    static void configureSyntheticIssuer(DynamicPropertyRegistry registry) {
        registry.add("CAE_PLATFORM_USERNAME", () -> "plataforma-qa");
        registry.add("CAE_PLATFORM_PASSWORD", () -> PLATFORM_KEY);
        registry.add("CAE_CODE_LOOKUP_KEY", () -> Base64.getEncoder().encodeToString(SECRET));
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
    void monitoringDetailsAndExistingSchedulesStayInsideTheSchool() throws Exception {
        String day = "2026-12-03";
        var arrival = java.util.Date.from(Instant.parse("2026-12-03T14:12:00Z"));
        col(escuelaA, "alumnos").document("retardo-a").set(Map.of(
                "activo", true, "idGrupo", GROUP, "nombre", "Ana Ficticia")).get();
        col(escuelaA, "alumnos").document("suspendido-a").set(Map.of(
                "activo", true, "idGrupo", GROUP, "nombre", "Beto Ficticio")).get();
        col(escuelaA, "registros").document("entrada-a").set(Map.of(
                "fechaEscolar", day, "idGrupo", GROUP, "idAlumno", "retardo-a",
                "fechaHoraEntrada", arrival, "retardo", true, "horaEntradaProgramada", "08:00")).get();
        col(escuelaA, "suspensiones").document("suspension-a").set(Map.of(
                "idAlumno", "suspendido-a", "activo", true, "fechaInicio",
                java.util.Date.from(Instant.parse("2026-12-03T06:00:00Z")), "motivo", "Prueba")).get();
        var a = person(uidA);
        mvc.perform(get(route(escuelaA, "/monitoreo/detalle")).param("fecha", day).header(HttpHeaders.AUTHORIZATION, a))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.faltas[0].nombre").value("Alumno ficticio A"))
                .andExpect(jsonPath("$.retardos[0].minutosRetardo").value(12))
                .andExpect(jsonPath("$.suspensiones[0].nombre").value("Beto Ficticio"))
                .andExpect(jsonPath("$.grupos[0].elegibles").value(2))
                .andExpect(jsonPath("$.grupos[0].porcentajeAsistencia").value(50));
        mvc.perform(get(route(escuelaB, "/monitoreo/detalle")).param("fecha", day).header(HttpHeaders.AUTHORIZATION, a))
                .andExpect(status().isNotFound());
        mvc.perform(get(route(escuelaB, "/monitoreo/detalle")).param("fecha", day)
                        .header(HttpHeaders.AUTHORIZATION, person(uidB)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.faltas[0].nombre").value("Alumno ficticio B"));
        String path = "/grupos/" + GROUP + "/horarios";
        for (String entrada : List.of("08:00", "09:00")) {
            mvc.perform(put(route(escuelaA, path + "/base")).header(HttpHeaders.AUTHORIZATION, a)
                            .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("entrada", entrada, "salida", "14:00"))))
                    .andExpect(status().isNoContent());
        }
        mvc.perform(get(route(escuelaA, path)).header(HttpHeaders.AUTHORIZATION, a))
                .andExpect(status().isOk()).andExpect(jsonPath("$.base.horaEntrada").value("09:00"));
        mvc.perform(get(route(escuelaB, path)).header(HttpHeaders.AUTHORIZATION, a))
                .andExpect(status().isNotFound());
    }

    @Test
    void schoolSuspensionDirectoryKeepsScopeAndSeverity() throws Exception {
        var a = person(uidA);
        var b = person(uidB);
        var suspension = Map.of("id", "suspension-qa", "alumnoId", STUDENT,
                "inicio", "2026-12-03T06:00:00Z", "fin", "2026-12-04T06:00:00Z",
                "motivo", "Prueba ficticia", "severidad", "CRÍTICA");
        mvc.perform(post(route(escuelaA, "/suspensiones")).header(HttpHeaders.AUTHORIZATION, a)
                        .contentType(MediaType.APPLICATION_JSON).content(body(suspension)))
                .andExpect(status().isCreated());
        mvc.perform(get(route(escuelaA, "/suspensiones")).header(HttpHeaders.AUTHORIZATION, a))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.['suspension-qa'].severidad").value("CRÍTICA"))
                .andExpect(jsonPath("$.['suspension-qa'].activo").value(true));
        mvc.perform(get(route(escuelaB, "/suspensiones")).header(HttpHeaders.AUTHORIZATION, b))
                .andExpect(status().isOk()).andExpect(jsonPath("$.['suspension-qa']").doesNotExist());
        mvc.perform(get(route(escuelaA, "/suspensiones")).header(HttpHeaders.AUTHORIZATION, b))
                .andExpect(status().isNotFound());
    }

    @Test
    void groupExitCardsUseSchoolPolicyAndIgnoreAuthorizationsFromOtherSchools() throws Exception {
        var from = java.util.Date.from(Instant.now().minusSeconds(300));
        var until = java.util.Date.from(Instant.now().plusSeconds(1800));
        String status = "/grupos/estado-salida";
        col(escuelaA, "autorizaciones").document("salida-de-grupo").set(Map.of(
                "tipo", "GRUPO", "direccion", "SALIDA", "idGrupo", GROUP,
                "activo", true, "inicio", from, "fin", until)).get();
        col(escuelaB, "grupos").document(GROUP).collection("horarios").document("base")
                .set(Map.of("horaEntrada", "07:00", "horaSalida", "14:00")).get();
        var fechaLocal = java.time.LocalDate.now(java.time.ZoneId.of("America/Mexico_City"));
        col(escuelaB, "grupos").document(GROUP).collection("horarios").document(fechaLocal.toString())
                .set(Map.of("horaSalida", "15:15")).get();
        col(escuelaB, "configuracion").document("operacion").set(Map.of("minutosToleranciaSalida", 1440)).get();
        var a = person(uidA);
        var b = person(uidB);
        mvc.perform(get(route(escuelaA, status)).header(HttpHeaders.AUTHORIZATION, a))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.idGrupo == '" + GROUP + "' && @.estadoSalida == 'SALIDA_POR_AUTORIZACION')]").isNotEmpty());
        mvc.perform(get(route(escuelaB, status)).header(HttpHeaders.AUTHORIZATION, b))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.idGrupo == '" + GROUP + "' && @.horaSalidaEfectiva == '15:15')]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.idGrupo == '" + GROUP + "' && @.estadoSalida == 'SALIDA_POR_HORARIO')]").isNotEmpty());
        col(escuelaA, "autorizaciones").document("salida-general").set(Map.of(
                "tipo", "GENERAL", "direccion", "SALIDA", "activo", true, "inicio", from, "fin", until)).get();
        mvc.perform(get(route(escuelaA, status)).header(HttpHeaders.AUTHORIZATION, a))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.idGrupo == '" + GROUP + "' && @.estadoSalida == 'SALIDA_GENERAL')]").isNotEmpty());
        mvc.perform(get(route(escuelaB, status)).header(HttpHeaders.AUTHORIZATION, a))
                .andExpect(status().isNotFound());
    }

    @Test
    void membershipWriteUpdatesOnlyTheAuthorizedSchoolAndPrivateIndex() throws Exception {
        col(escuelaA, "membresias").document(uidA).update("rol", "SUPERUSUARIO").get();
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
        var tutor = Map.of("nombre", "Tutor ficticio", "parentesco", "Tutor", "telefono", "0000000000");
        var alta = mvc.perform(put(route(escuelaA, "/alumnos/tutor-nuevo")).param("confirmacion", "true")
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("nombre", "Alumno ficticio nuevo", "grupoId", GROUP, "tutor", tutor))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idAlumno").value("tutor-nuevo"))
                .andReturn();
        var nuevo = col(escuelaA, "alumnos").document("tutor-nuevo").get().get();
        assertTrue(nuevo.getString("codigoTutorHash").matches("[0-9]{6}"));
        assertEquals(nuevo.getString("codigoTutorHash"),
                json.readTree(alta.getResponse().getContentAsString()).path("codigoTutorHash").asText());
        assertFalse(col(escuelaB, "alumnos").document("tutor-nuevo").get().get().exists());
        mvc.perform(put(route(escuelaA, "/alumnos/" + STUDENT))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("nombre", "Alumno A editado", "grupoId", GROUP, "tutor", tutor))))
                .andExpect(status().isNoContent());
        assertEquals("Alumno A editado", col(escuelaA, "alumnos").document(STUDENT).get().get().getString("nombre"));
        assertEquals("Tutor ficticio", col(escuelaA, "alumnos").document(STUDENT).get().get().getString("tutor.nombre"));
        assertEquals("Alumno ficticio B", col(escuelaB, "alumnos").document(STUDENT).get().get().getString("nombre"));
        assertFalse(col(escuelaB, "alumnos").document(STUDENT).get().get().contains("tutor"));
        assertEquals("credencial-de-prueba",
                col(escuelaA, "alumnos").document(STUDENT).get().get().getString("codigoTutorHash"));
        String codigoTutor = nuevo.getString("codigoTutorHash");
        mvc.perform(put(route(escuelaA, "/alumnos/tutor-nuevo"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("nombre", "Alumno A editado", "grupoId", GROUP, "tutor", tutor))))
                .andExpect(status().isNoContent());
        assertEquals(codigoTutor, col(escuelaA, "alumnos").document("tutor-nuevo").get().get().getString("codigoTutorHash"));
        mvc.perform(get(route(escuelaA, "/alumnos")).header(HttpHeaders.AUTHORIZATION, person(uidA)))
                .andExpect(status().isOk()).andExpect(jsonPath("$..tutor").isEmpty());
        mvc.perform(get(route(escuelaA, "/alumnos/tutor-nuevo/detalle"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grupoId").value(GROUP))
                .andExpect(jsonPath("$.tutor.nombre").value("Tutor ficticio"))
                .andExpect(jsonPath("$.codigoAccesoTutor").value(codigoTutor))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Server-Timing", org.hamcrest.Matchers.matchesPattern(
                                "session;dur=[0-9]+, firestore;dur=[0-9]+, preparation;dur=[0-9]+")))
                .andExpect(jsonPath("$.registros").isMap())
                .andExpect(jsonPath("$.horarios").isMap())
                .andExpect(jsonPath("$..codigoTutorHash").doesNotExist());
        mvc.perform(get(route(escuelaA, "/alumnos/tutor-nuevo/detalle"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidB)))
                .andExpect(status().isNotFound());
        mvc.perform(get(route(escuelaB, "/alumnos/" + STUDENT + "/detalle"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidB)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tutor").isEmpty())
                .andExpect(jsonPath("$.codigoAccesoTutor").doesNotExist());
        mvc.perform(get(route(escuelaA, "/catalogo")).header(HttpHeaders.AUTHORIZATION, person(uidA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grupos").isMap())
                .andExpect(jsonPath("$.alumnos").isMap())
                .andExpect(jsonPath("$..codigoTutorHash").isEmpty())
                .andExpect(jsonPath("$..codigoAccesoTutor").isEmpty());

        mvc.perform(put(route(escuelaA, "/alumnos/nuevo"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("nombre", "Alumno nuevo", "grupoId", GROUP_B))))
                .andExpect(status().isNotFound());
        assertFalse(col(escuelaA, "alumnos").document("nuevo").get().get().exists());
    }

    @Test
    void tutorCodeOpensOnlyItsSchoolStudentAndFailsAfterDeactivation() throws Exception {
        String alumno = "tutor-portal-demo";
        var tutor = Map.of("nombre", "Tutor ficticio", "parentesco", "Tutor", "telefono", "0000000000");
        for (String escuela : List.of(escuelaA, escuelaB)) {
            mvc.perform(put(route(escuela, "/alumnos/" + alumno))
                            .header(HttpHeaders.AUTHORIZATION, person(escuela.equals(escuelaA) ? uidA : uidB))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body(Map.of("nombre", escuela.equals(escuelaA) ? "Alumno A" : "Alumno B",
                                    "grupoId", GROUP, "tutor", tutor))))
                    .andExpect(status().isNoContent());
            col(escuela, "registros").document(escuela.equals(escuelaA) ? "asistencia-a" : "asistencia-b")
                    .set(Map.of("idAlumno", alumno, "fechaEscolar", "2026-11-18", "estado", "ENTRADA_REGISTRADA")).get();
        }
        var student = col(escuelaA, "alumnos").document(alumno);
        String code = student.get().get().getString("codigoTutorHash");
        byte[] lesson = body(Map.of("codigo", code)).getBytes(StandardCharsets.UTF_8);
        var zone = java.time.ZoneId.of("America/Mexico_City");
        var today = java.time.LocalDate.now(zone);
        mvc.perform(post(route(escuelaA, "/autorizaciones")).header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("id", "entrada-demo",
                                "tipo", "ALUMNO", "alumnoId", alumno, "horaEntradaLimite", "10:30", "motivo", "Llegada acordada"))))
                .andExpect(status().isCreated());
        var auth = col(escuelaA, "autorizaciones").document("entrada-demo").get().get();
        assertEquals(today, auth.getDate("inicio").toInstant().atZone(zone).toLocalDate());
        assertEquals(today.plusDays(1).atStartOfDay(zone).toInstant(), auth.getDate("fin").toInstant());
        col(escuelaA, "suspensiones").document("suspension-demo").set(Map.of("idAlumno", alumno, "activo", true,
                "fechaInicio", java.util.Date.from(today.atStartOfDay(zone).toInstant()),
                "fechaFin", java.util.Date.from(today.plusDays(1).atStartOfDay(zone).toInstant()),
                "motivo", "Suspensión ficticia", "severidad", "MODERADA")).get();
        col(escuelaB, "suspensiones").document("suspension-ajena").set(Map.of("idAlumno", alumno, "activo", true,
                "fechaInicio", java.util.Date.from(today.atStartOfDay(zone).toInstant()),
                "motivo", "Suspensión de otro plantel")).get();
        mvc.perform(get(route(escuelaA, "/alumnos/" + alumno + "/detalle"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registros['entrada:entrada-demo'].horaEntradaLimite").value("10:30"))
                .andExpect(jsonPath("$.registros['suspension:suspension-demo'].estado").value("Suspendido"))
                .andExpect(jsonPath("$.registros['suspension:suspension-ajena']").doesNotExist());
        mvc.perform(post("/api/v2/sesiones/tutor").contentType(MediaType.APPLICATION_JSON).content(lesson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreCompleto").value("Alumno A"))
                .andExpect(jsonPath("$.registros.asistencia-a").exists())
                .andExpect(jsonPath("$.registros.asistencia-b").doesNotExist())
                .andExpect(jsonPath("$.registros['entrada:entrada-demo'].horaEntradaLimite").value("10:30"))
                .andExpect(jsonPath("$.registros['entrada:entrada-demo'].fechaHoraEntrada").doesNotExist())
                .andExpect(jsonPath("$.registros['suspension:suspension-demo'].estado").value("Suspendido"))
                .andExpect(jsonPath("$.registros['suspension:suspension-ajena']").doesNotExist())
                .andExpect(jsonPath("$..codigoTutorHash").doesNotExist());
        mvc.perform(post(route(escuelaA, "/autorizaciones")).header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("id", "salida-demo",
                                "tipo", "ALUMNO", "alumnoId", alumno, "motivo", "Salida acordada"))))
                .andExpect(status().isCreated());
        var ahora = java.util.Date.from(Instant.now());
        col(escuelaA, "registros").document("asistencia-hoy").set(Map.of(
                "idAlumno", alumno, "fechaEscolar", today.toString(), "estado", "COMPLETADO",
                "fechaHoraEntrada", ahora, "fechaHoraSalida", ahora)).get();
        mvc.perform(get(route(escuelaA, "/alumnos/" + alumno + "/detalle"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registros.asistencia-hoy.fechaHoraEntrada").exists())
                .andExpect(jsonPath("$.registros.asistencia-hoy.fechaHoraSalida").exists())
                .andExpect(jsonPath("$.registros['entrada:entrada-demo'].fechaEscolar").value(today.toString()))
                .andExpect(jsonPath("$.registros['salida:salida-demo'].tipoHorarioAutorizacion").value("SALIDA"))
                .andExpect(jsonPath("$.registros['suspension:suspension-demo'].fechaEscolar").value(today.toString()));
        mvc.perform(post("/api/v2/sesiones/tutor").param("escuelaId", escuelaB)
                        .contentType(MediaType.APPLICATION_JSON).content(lesson))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v2/sesiones/tutor").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("codigo", "un-codigo-invalido"))))
                .andExpect(status().isUnauthorized());
        student.update("activo", false).get();
        mvc.perform(post("/api/v2/sesiones/tutor").contentType(MediaType.APPLICATION_JSON).content(lesson))
                .andExpect(status().isForbidden());
    }

    @Test
    void platformCreatesAndPermanentlyDeletesSchoolAdministrator() throws Exception {
        String platformId = "plataforma-qa-" + UUID.randomUUID();
        String platformCode = UUID.randomUUID().toString();
        firestore.collection("CAEUsuariosSistema").document(platformId).create(Map.of(
                "idUsuario", platformId, "nombre", "Plataforma ficticia", "activo", true,
                "EsSuperUsuario", true, "codigoHash", platformCode)).get();
        String platform = loginByCode(platformCode, "PLATAFORMA", null);
        String path = "/api/v2/plataforma/escuelas/" + escuelaA + "/administradores";
        String admin = "admin-qa-" + UUID.randomUUID();
        String code = codigoEmitido(mvc.perform(post(path).header(HttpHeaders.AUTHORIZATION, platform)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("usuario", admin, "nombre", "Administrador ficticio"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String adminSession = loginByCode(code, "ADMINISTRADOR", "Escuela ficticia");
        mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, platform))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].idUsuario").value(admin))
                .andExpect(jsonPath("$..codigoHash").isEmpty());
        mvc.perform(delete(path + "/" + admin).header(HttpHeaders.AUTHORIZATION, adminSession))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v2/plataforma/escuelas/" + escuelaB + "/administradores/" + admin)
                        .header(HttpHeaders.AUTHORIZATION, platform)).andExpect(status().isNotFound());
        mvc.perform(delete(path + "/" + admin).header(HttpHeaders.AUTHORIZATION, platform))
                .andExpect(status().isNoContent());
        assertFalse(firestore.collection("CAEUsuariosSistema").document(admin).get().get().exists());
        assertFalse(col(escuelaA, "membresias").document(admin).get().get().exists());
        assertTrue(firestore.collection("escuelas").document(escuelaA).get().get().exists());
        mvc.perform(get("/api/v2/me/escuelas").header(HttpHeaders.AUTHORIZATION, adminSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void editsStudentAndRenewsTutorCodeOnlyInsideSchool() throws Exception {
        var student = col(escuelaA, "alumnos").document(STUDENT);
        student.update(Map.of("codigoTutorHash", "123", "iniciales", "FA",
                "tutor", Map.of("nombre", "Tutor original", "telefono", "0000000000"))).get();
        String editor = "/alumnos/" + STUDENT + "/edicion";
        String codeRoute = "/alumnos/" + STUDENT + "/codigo-tutor";
        var auth = person(uidA);
        mvc.perform(get(route(escuelaA, editor)).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$.codigoTutorHash").value("123"));
        col(escuelaA, "grupos").document("nuevo-grupo")
                .set(Map.of("nombre", "Nuevo grupo ficticio", "activo", true)).get();
        var cambios = new java.util.HashMap<String, Object>(Map.of("nombre", "Alumno actualizado",
                "grupoId", GROUP_B, "matricula", "00102", "iniciales", "AA", "estado", "ACTIVO"));
        mvc.perform(put(route(escuelaA, editor)).header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON).content(body(cambios))).andExpect(status().isNotFound());
        cambios.put("grupoId", "nuevo-grupo");
        mvc.perform(put(route(escuelaA, editor)).header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON).content(body(cambios))).andExpect(status().isNoContent());
        assertEquals("nuevo-grupo", student.get().get().getString("idGrupo"));
        assertEquals("0001", student.get().get().getString("matricula"));
        assertEquals("FA", student.get().get().getString("iniciales"));
        assertEquals("123", student.get().get().getString("codigoTutorHash"));
        mvc.perform(put(route(escuelaA, editor)).header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("nombre", "", "grupoId", " ",
                                "estado", "", "tutor", Map.of("nombre", "", "correo", "tutor@example.invalid")))))
                .andExpect(status().isNoContent());
        var edited = student.get().get();
        assertEquals("Alumno actualizado", edited.getString("nombre"));
        assertEquals("nuevo-grupo", edited.getString("idGrupo"));
        assertEquals("Tutor original", edited.getString("tutor.nombre"));
        assertEquals("0000000000", edited.getString("tutor.telefono"));
        assertEquals("tutor@example.invalid", edited.getString("tutor.correo"));
        mvc.perform(post(route(escuelaA, codeRoute)).header(HttpHeaders.AUTHORIZATION, person(uidB)))
                .andExpect(status().isNotFound());
        var result = mvc.perform(post(route(escuelaA, codeRoute)).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk()).andReturn();
        String issued = json.readTree(result.getResponse().getContentAsString()).path("codigoTutorHash").asText();
        assertTrue(issued.matches("[0-9]{6}"));
        assertEquals(issued, student.get().get().getString("codigoTutorHash"));
        mvc.perform(post("/api/v2/sesiones/tutor").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("codigo", issued))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombreCompleto").value("Alumno actualizado"))
                .andExpect(jsonPath("$.idGrupo").value("nuevo-grupo"));
        mvc.perform(post(route(escuelaA, codeRoute)).header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v2/sesiones/tutor").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("codigo", issued)))).andExpect(status().isForbidden());
    }

    @Test
    void administratorCanOpenAttendanceForStudentWithoutMatriculaOrInitials() throws Exception {
        col(escuelaA, "alumnos").document(STUDENT).set(Map.of(
                "idAlumno", STUDENT, "nombre", "Alumno ficticio", "idGrupo", GROUP, "activo", false)).get();
        col(escuelaA, "registros").document("asistencia-anterior").set(Map.of(
                "idAlumno", STUDENT, "fechaEscolar", "2026-11-18", "estado", "ENTRADA_REGISTRADA",
                "fechaHoraEntrada", java.util.Date.from(Instant.parse("2026-11-18T14:00:00Z")))).get();
        mvc.perform(get(route(escuelaA, "/alumnos/" + STUDENT + "/detalle"))
                        .header(HttpHeaders.AUTHORIZATION, person(uidA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registros['asistencia-anterior'].fechaEscolar").value("2026-11-18"));
    }

    @Test
    void monitoringExportsFiveRealXlsFilesInsideAuthorizedSchool() throws Exception {
        var reports = Map.of("RESUMEN", "Resumen", "FALTAS", "Faltas", "RETARDOS", "Retardos",
                "FALTAS_GRUPO", "Faltas por grupo", "SUSPENSIONES_ACTIVAS", "Suspensiones");
        String path = "/monitoreo/excel";
        for (var report : reports.entrySet()) {
            var result = mvc.perform(get(route(escuelaA, path)).header(HttpHeaders.AUTHORIZATION, person(uidA))
                            .param("fecha", "2026-11-18").param("tipo", report.getKey()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType("application/vnd.ms-excel"))
                    .andReturn();
            try (var libro = new org.apache.poi.hssf.usermodel.HSSFWorkbook(
                    new java.io.ByteArrayInputStream(result.getResponse().getContentAsByteArray()))) {
                var sheet = libro.getSheet(report.getValue());
                assertNotNull(sheet);
                if (report.getKey().equals("FALTAS")) {
                    assertEquals(1, sheet.getLastRowNum());
                    assertEquals("Alumno ficticio A", sheet.getRow(1).getCell(1).getStringCellValue());
                }
            }
        }
        mvc.perform(get(route(escuelaB, path)).header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .param("fecha", "2026-11-18").param("tipo", "FALTAS"))
                .andExpect(status().isNotFound());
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
    void fingerprintIdsCanRepeatAcrossSchoolsWithoutCrossingAttendanceOrExit() throws Exception {
        String student = "alumno-huella-demo";
        String credentialA = bearer(signed(DEVICE, "DISPOSITIVO", escuelaA, AUDIENCE));
        String credentialB = bearer(signed(DEVICE, "DISPOSITIVO", escuelaB, AUDIENCE));
        for (String school : List.of(escuelaA, escuelaB)) {
            String admin = person(school.equals(escuelaA) ? uidA : uidB);
            mvc.perform(put(route(school, "/alumnos/" + student)).param("confirmacion", "true")
                            .header(HttpHeaders.AUTHORIZATION, admin).contentType(MediaType.APPLICATION_JSON)
                            .content(body(Map.of("nombre", "Alumno ficticio", "grupoId", GROUP))))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.fingerprintId").value(1));
            mvc.perform(put(route(school, "/dispositivos/" + DEVICE + "/huellas/1"))
                            .header(HttpHeaders.AUTHORIZATION, admin).contentType(MediaType.APPLICATION_JSON)
                            .content(body(Map.of("alumnoId", student))))
                    .andExpect(status().isNoContent());
        }
        mvc.perform(put(route(escuelaA, "/alumnos/otro-alumno")).param("confirmacion", "true")
                        .header(HttpHeaders.AUTHORIZATION, person(uidA)).contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("nombre", "Otro alumno ficticio", "grupoId", GROUP))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fingerprintId").value(2));

        var entry = new LinkedHashMap<String, Object>(Map.of("eventoId", "entrada-huella", "fingerprintId", 1,
                "instante", Instant.now().toString(), "direccion", "ENTRADA"));
        mvc.perform(post(route(escuelaB, "/asistencia/eventos")).header(HttpHeaders.AUTHORIZATION, credentialA)
                        .contentType(MediaType.APPLICATION_JSON).content(body(entry)))
                .andExpect(status().isNotFound());
        mvc.perform(post(route(escuelaB, "/asistencia/eventos")).header(HttpHeaders.AUTHORIZATION, credentialB)
                        .contentType(MediaType.APPLICATION_JSON).content(body(entry)))
                .andExpect(status().isOk());
        entry.put("escuelaId", escuelaA);
        mvc.perform(post("/api/asistencia/registrar").contentType(MediaType.APPLICATION_JSON).content(body(entry)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/asistencia/registrar").header(HttpHeaders.AUTHORIZATION, credentialA)
                        .contentType(MediaType.APPLICATION_JSON).content(body(entry)))
                .andExpect(status().isOk());

        mvc.perform(post(route(escuelaA, "/autorizaciones")).header(HttpHeaders.AUTHORIZATION, person(uidA))
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of(
                                "id", "salida-a", "tipo", "ALUMNO", "alumnoId", student, "motivo", "Salida ficticia"))))
                .andExpect(status().isCreated());
        String exit = body(Map.of("eventoId", "salida-huella", "fingerprintId", 1,
                "instante", Instant.now().plusSeconds(1).toString(), "direccion", "SALIDA", "autorizacionId", "salida-a"));
        mvc.perform(post(route(escuelaB, "/asistencia/eventos")).header(HttpHeaders.AUTHORIZATION, credentialB)
                        .contentType(MediaType.APPLICATION_JSON).content(exit))
                .andExpect(status().isNotFound());
        mvc.perform(post(route(escuelaA, "/asistencia/eventos")).header(HttpHeaders.AUTHORIZATION, credentialA)
                        .contentType(MediaType.APPLICATION_JSON).content(exit))
                .andExpect(status().isOk());
        assertEquals("SALIDA_REGISTRADA", col(escuelaA, "registros").get().get().getDocuments().getFirst().getString("estado"));
        assertEquals("ENTRADA_REGISTRADA", col(escuelaB, "registros").get().get().getDocuments().getFirst().getString("estado"));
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
