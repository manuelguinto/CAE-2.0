package mx.edu.cetis117.asistencia.escuela;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.NoCredentials;
import com.google.cloud.firestore.FirestoreOptions;
import mx.edu.cetis117.asistencia.escuela.dominio.SchoolDomainService;
import mx.edu.cetis117.asistencia.escuela.intercambio.SchoolDataExchange;
import mx.edu.cetis117.asistencia.escuela.intercambio.SchoolReports;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfSystemProperty(named = "cae.qa.schoolEmulator", matches = "true")
class SchoolIsolationTest {
    private static final String HOST = "127.0.0.1:8287";
    private static final String GROUP = "grupo-comun";
    private static final String STUDENT = "alumno-comun";
    private static final String EXCLUSIVE_GROUP_B = "grupo-exclusivo-b";
    private static final String EXCLUSIVE_STUDENT_B = "alumno-exclusivo-b";
    private static final String DEVICE = "lector-comun";

    private static Firestore firestore;
    private static SchoolAccess access;
    private static SchoolDomainService domain;
    private static SchoolDataExchange exchange;
    private static SchoolReports reports;

    private String schoolA;
    private String schoolB;
    private String adminA;
    private String adminB;
    private String tutorA;

    @BeforeAll
    static void openDedicatedEmulator() {
        firestore = FirestoreOptions.newBuilder().setProjectId("demo-cae2").setDatabaseId("(default)")
                .setHost(HOST).setEmulatorHost(HOST).setCredentials(NoCredentials.getInstance()).build().getService();
        access = new SchoolAccess(firestore);
        var codes = new mx.edu.cetis117.asistencia.escuela.rest.onboarding.SystemAccessCodes(firestore, "");
        SchoolRepository repository = new SchoolRepository(firestore, access, codes);
        domain = new SchoolDomainService(repository);
        exchange = new SchoolDataExchange(repository);
        reports = new SchoolReports(repository);
    }

    @AfterAll
    static void closeClient() throws Exception {
        if (firestore != null) {
            firestore.close();
        }
    }

    @BeforeEach
    void seedSyntheticSchools() throws Exception {
        String prefix = "qa-" + UUID.randomUUID();
        schoolA = prefix + "-a";
        schoolB = prefix + "-b";
        adminA = prefix + "-admin-a";
        adminB = prefix + "-admin-b";
        tutorA = prefix + "-tutor";
        seedSchool(schoolA, adminA, "Alumno ficticio A");
        seedSchool(schoolB, adminB, "Alumno ficticio B");
        school(schoolB, "grupos").document(EXCLUSIVE_GROUP_B)
                .set(Map.of("nombre", "Grupo exclusivo ficticio B", "activo", true)).get();
        school(schoolB, "alumnos").document(EXCLUSIVE_STUDENT_B)
                .set(Map.of("nombre", "Alumno exclusivo ficticio B", "idGrupo", EXCLUSIVE_GROUP_B, "activo", true)).get();
        seedMember(schoolA, tutorA, "TUTOR");
        school(schoolA, "vinculosTutor").document("vinculo-a")
                .set(Map.of("uid", tutorA, "idAlumno", STUDENT, "activo", true)).get();
        school(schoolA, "alumnos").document("alumno-sin-vinculo")
                .set(Map.of("nombre", "Alumno no vinculado", "idGrupo", GROUP, "activo", true)).get();
    }

    @Test
    void listsOnlyAuthorizedSchoolAndKeepsCoincidentIdentifiersIndependent() {
        SchoolContext readA = authorize(adminA, schoolA, SchoolPermission.LEER);
        SchoolContext readB = authorize(adminB, schoolB, SchoolPermission.LEER);

        assertEquals("Alumno ficticio A", domain.listarAlumnos(readA).get(STUDENT).get("nombre"));
        assertEquals("Alumno ficticio B", domain.listarAlumnos(readB).get(STUDENT).get("nombre"));
        assertFalse(domain.listarAlumnos(readA).containsKey(EXCLUSIVE_STUDENT_B));
        assertThrows(SchoolAccessDeniedException.class,
                () -> authorize(adminA, schoolB, SchoolPermission.LEER));
    }

    @Test
    void tutorVisibilityFollowsActiveStudentLink() throws Exception {
        SchoolContext context = authorize(tutorA, schoolA, SchoolPermission.LEER);
        assertEquals(List.of(STUDENT), domain.listarAlumnos(context).keySet().stream().toList());
        school(schoolA, "vinculosTutor").document("vinculo-a").update("activo", false).get();
        assertTrue(domain.listarAlumnos(context).isEmpty());
        assertThrows(SchoolAccessDeniedException.class,
                () -> authorize(tutorA, schoolB, SchoolPermission.LEER));
    }

    @Test
    void revocationInvalidatesPreviouslyAuthorizedContext() throws Exception {
        SchoolContext context = authorize(adminA, schoolA, SchoolPermission.LEER);
        assertTrue(domain.listarAlumnos(context).containsKey(STUDENT));
        school(schoolA, "membresias").document(adminA).update("activo", false).get();
        assertThrows(SchoolAccessDeniedException.class, () -> domain.listarAlumnos(context));
    }

    @Test
    void writesOnlyWithinAuthorizedSchoolAndRequiresLocalReferences() throws Exception {
        SchoolContext students = authorize(adminA, schoolA, SchoolPermission.GESTIONAR_ALUMNOS);
        domain.guardarAlumno(students, STUDENT, "Alumno ficticio A actualizado", GROUP);
        assertEquals("Alumno ficticio A actualizado",
                school(schoolA, "alumnos").document(STUDENT).get().get().getString("nombre"));
        assertEquals("Alumno ficticio B", school(schoolB, "alumnos").document(STUDENT).get().get().getString("nombre"));
        assertThrows(IllegalArgumentException.class,
                () -> domain.guardarAlumno(students, "invalido", "Alumno de prueba", EXCLUSIVE_GROUP_B));
        assertFalse(school(schoolA, "alumnos").document("invalido").get().get().exists());

        Instant start = Instant.parse("2026-01-12T14:00:00Z");
        SchoolContext suspensions = authorize(adminA, schoolA, SchoolPermission.GESTIONAR_SUSPENSIONES);
        domain.guardarSuspension(suspensions, "suspension-a", STUDENT, start, null, "Motivo ficticio");
        assertTrue(school(schoolA, "suspensiones").document("suspension-a").get().get().exists());
        assertFalse(school(schoolB, "suspensiones").document("suspension-a").get().get().exists());
        assertThrows(IllegalArgumentException.class,
                () -> domain.guardarSuspension(suspensions, "suspension-invalida", EXCLUSIVE_STUDENT_B,
                        start, null, "Motivo ficticio"));
        assertFalse(school(schoolA, "suspensiones").document("suspension-invalida").get().get().exists());
    }

    @Test
    void authorizesOnlyLocalMatchingAttendanceRecord() throws Exception {
        Instant start = Instant.parse("2026-01-12T14:00:00Z");
        String recordA = domain.registrarAsistencia(device(schoolA), entry("entrada-a", start));
        school(schoolB, "registros").document("registro-solo-b").set(Map.of(
                "idAlumno", STUDENT, "idGrupo", GROUP,
                "fechaHoraEntrada", java.util.Date.from(start), "estado", "ENTRADA_REGISTRADA")).get();

        SchoolContext context = authorize(adminA, schoolA, SchoolPermission.GESTIONAR_AUTORIZACIONES);
        domain.guardarAutorizacion(context, authorization("autorizacion-a", recordA, start));
        assertTrue(school(schoolA, "autorizaciones").document("autorizacion-a").get().get().exists());
        assertThrows(IllegalArgumentException.class,
                () -> domain.guardarAutorizacion(context, authorization("autorizacion-invalida", "registro-solo-b", start)));
        assertFalse(school(schoolA, "autorizaciones").document("autorizacion-invalida").get().get().exists());
    }

    @Test
    void deviceRegistrationIsIsolatedAndDeduplicatesIdenticalEvents() throws Exception {
        SchoolContext contextA = device(schoolA);
        SchoolContext contextB = device(schoolB);
        Instant moment = Instant.parse("2026-01-12T14:00:00Z");
        SchoolDomainService.EventoAsistencia event = entry("evento-comun", moment);

        String referenceA = domain.registrarAsistencia(contextA, event);
        assertEquals(referenceA, domain.registrarAsistencia(contextA, event));
        assertTrue(school(schoolB, "registros").get().get().isEmpty());
        String referenceB = domain.registrarAsistencia(contextB, event);
        assertTrue(school(schoolA, "registros").document(referenceA).get().get().exists());
        assertTrue(school(schoolB, "registros").document(referenceB).get().get().exists());
        assertEquals(1, school(schoolA, "registros").get().get().size());
        assertEquals(1, school(schoolB, "registros").get().get().size());

        SchoolPrincipal deviceA = SchoolPrincipal.dispositivoVerificado(DEVICE, schoolA, 1L);
        assertThrows(SchoolAccessDeniedException.class, () -> access.authorize(deviceA, schoolB, SchoolPermission.REGISTRAR_ASISTENCIA));
        school(schoolA, "dispositivos").document(DEVICE).update("versionCredencial", 2L).get();
        assertThrows(SchoolAccessDeniedException.class,
                () -> domain.registrarAsistencia(contextA, entry("evento-tras-rotacion", moment.plusSeconds(1))));
    }

    @Test
    void bulkImportIsAtomicAndExportStaysWithinSchool() throws Exception {
        SchoolContext importA = authorize(adminA, schoolA, SchoolPermission.IMPORTAR);
        SchoolContext exportA = authorize(adminA, schoolA, SchoolPermission.EXPORTAR);
        SchoolContext exportB = authorize(adminB, schoolB, SchoolPermission.EXPORTAR);
        SchoolDataExchange.AlumnoFila correct = new SchoolDataExchange.AlumnoFila(
                schoolA, "alumno-nuevo", GROUP, "0007", "Alumno nuevo A");
        SchoolDataExchange.AlumnoFila outsideGroup = new SchoolDataExchange.AlumnoFila(
                schoolA, "alumno-invalido", EXCLUSIVE_GROUP_B, "0008", "Alumno invalido");
        SchoolDataExchange.AlumnoFila outsideSchool = new SchoolDataExchange.AlumnoFila(
                schoolB, "alumno-edicion-ajena", GROUP, "0009", "Alumno invalido");

        assertThrows(IllegalArgumentException.class, () -> exchange.importarAlumnos(importA, List.of(correct, outsideGroup)));
        assertThrows(IllegalArgumentException.class, () -> exchange.importarAlumnos(importA, List.of(correct, outsideSchool)));
        assertFalse(school(schoolA, "alumnos").document("alumno-nuevo").get().get().exists());
        assertFalse(school(schoolB, "alumnos").document("alumno-edicion-ajena").get().get().exists());

        assertEquals(1, exchange.importarAlumnos(importA, List.of(correct)));
        assertTrue(exchange.exportarAlumnos(exportA, GROUP).stream()
                .anyMatch(row -> row.idAlumno().equals("alumno-nuevo") && "0007".equals(row.matricula())));
        assertTrue(exchange.exportarAlumnos(exportA, EXCLUSIVE_GROUP_B).isEmpty());
        assertTrue(exchange.exportarAlumnos(exportB, EXCLUSIVE_GROUP_B).stream()
                .anyMatch(row -> row.idAlumno().equals(EXCLUSIVE_STUDENT_B)));
    }

    @Test
    void monitoringAndExportDoNotCountAttendanceFromOtherSchool() {
        Instant moment = Instant.parse("2026-01-12T14:00:00Z");
        LocalDate day = LocalDate.parse("2026-01-12");
        domain.registrarAsistencia(device(schoolB), entry("entrada-b", moment));
        SchoolContext monitorA = authorize(adminA, schoolA, SchoolPermission.MONITOREAR);
        SchoolContext monitorB = authorize(adminB, schoolB, SchoolPermission.MONITOREAR);

        assertEquals(0, reports.monitorear(monitorA, day, GROUP).get(GROUP).alumnosPresentes());
        assertEquals(1, reports.monitorear(monitorB, day, GROUP).get(GROUP).alumnosPresentes());
        assertTrue(reports.monitorear(monitorA, day, EXCLUSIVE_GROUP_B).isEmpty());
        assertThrows(SchoolAccessDeniedException.class,
                () -> authorize(tutorA, schoolA, SchoolPermission.MONITOREAR));

        domain.registrarAsistencia(device(schoolA), entry("entrada-a", moment));
        SchoolContext exportA = authorize(adminA, schoolA, SchoolPermission.EXPORTAR);
        assertEquals(1, reports.exportarResumen(exportA, day, GROUP).get(GROUP).alumnosPresentes());
    }
    @Test
    void importAndExportGrantsAreIndependentAndRevalidated() throws Exception {
        SchoolContext context = authorize(adminA, schoolA, SchoolPermission.EXPORTAR);
        school(schoolA, "membresias").document(adminA).update("permisos", List.of("IMPORTAR")).get();
        assertThrows(SchoolAccessDeniedException.class, () -> exchange.exportarAlumnos(context, null));
        assertThrows(SchoolAccessDeniedException.class,
                () -> authorize(adminA, schoolA, SchoolPermission.EXPORTAR));
        SchoolContext canImport = authorize(adminA, schoolA, SchoolPermission.IMPORTAR);
        assertEquals(1, exchange.importarGrupos(canImport, List.of(
                new SchoolDataExchange.GrupoFila(schoolA, "grupo-importado", "Grupo importado"))));
    }
    @Test
    void samePersonUsesDifferentPermissionsInEachSchool() throws Exception {
        school(schoolB, "membresias").document(adminA).set(Map.of(
                "activo", true, "rol", "PERSONAL",
                "permisos", List.of("LEER", "EXPORTAR"),
                "gruposAsignados", List.of(EXCLUSIVE_GROUP_B))).get();

        SchoolContext readA = authorize(adminA, schoolA, SchoolPermission.LEER);
        SchoolContext readB = authorize(adminA, schoolB, SchoolPermission.LEER);
        assertTrue(domain.listarAlumnos(readA).containsKey(STUDENT));
        assertEquals(List.of(EXCLUSIVE_STUDENT_B), domain.listarAlumnos(readB).keySet().stream().toList());
        assertThrows(SchoolAccessDeniedException.class,
                () -> authorize(adminA, schoolB, SchoolPermission.GESTIONAR_ALUMNOS));

        SchoolContext exportB = authorize(adminA, schoolB, SchoolPermission.EXPORTAR);
        assertEquals(List.of(EXCLUSIVE_STUDENT_B),
                exchange.exportarAlumnos(exportB, null).stream().map(SchoolDataExchange.AlumnoExportado::idAlumno).toList());
    }
    @Test
    void earlyExitRequiresLocalAuthorizationAndAllowsAnotherAssignedReader() throws Exception {
        Instant start = Instant.parse("2026-01-12T14:00:00Z");
        String exitReader = "lector-salida";
        school(schoolA, "dispositivos").document(exitReader)
                .set(Map.of("activo", true, "versionCredencial", 1L)).get();
        school(schoolA, "asignacionesLector").document(exitReader + ":3")
                .set(Map.of("activo", true, "idAlumno", STUDENT, "idDispositivo", exitReader)).get();
        school(schoolA, "grupos").document(GROUP).collection("horarios").document("base")
                .set(Map.of("horaEntrada", "08:00", "horaSalida", "14:00")).get();

        String record = domain.registrarAsistencia(device(schoolA), entry("entrada", start));
        SchoolContext exit = access.authorize(SchoolPrincipal.dispositivoVerificado(exitReader, schoolA, 1L),
                schoolA, SchoolPermission.REGISTRAR_ASISTENCIA);
        Instant leaving = start.plusSeconds(900);
        assertThrows(IllegalArgumentException.class, () -> domain.registrarAsistencia(exit,
                new SchoolDomainService.EventoAsistencia("sin-permiso", "3", record, leaving,
                        SchoolDomainService.Direccion.SALIDA, null)));

        SchoolContext manage = authorize(adminA, schoolA, SchoolPermission.GESTIONAR_AUTORIZACIONES);
        domain.guardarAutorizacion(manage, authorization("salida-temprana", record, start));
        assertEquals(record, domain.registrarAsistencia(exit,
                new SchoolDomainService.EventoAsistencia("autorizada", "3", record, leaving,
                        SchoolDomainService.Direccion.SALIDA, "salida-temprana")));
        var saved = school(schoolA, "registros").document(record).get().get();
        assertEquals(DEVICE, saved.getString("idDispositivo"));
        assertEquals(exitReader, saved.getString("idDispositivoSalida"));
        assertEquals("SALIDA_REGISTRADA", saved.getString("estado"));
        assertTrue(school(schoolB, "registros").get().get().isEmpty());
    }
    @Test
    void concurrentCopiesOfSameAttendanceEventCommitOneRecord() throws Exception {
        SchoolContext context = device(schoolA);
        var event = entry("evento-concurrente", Instant.parse("2026-01-12T14:00:00Z"));
        var start = new CountDownLatch(1);
        try (var tasks = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = tasks.submit(() -> {
                start.await();
                return domain.registrarAsistencia(context, event);
            });
            var second = tasks.submit(() -> {
                start.await();
                return domain.registrarAsistencia(context, event);
            });
            start.countDown();
            assertEquals(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS));
        }
        assertEquals(1, school(schoolA, "registros").get().get().size());
        assertEquals(1, school(schoolA, "deduplicacion").get().get().size());
    }
    private SchoolContext device(String school) {
        return access.authorize(SchoolPrincipal.dispositivoVerificado(DEVICE, school, 1L),
                school, SchoolPermission.REGISTRAR_ASISTENCIA);
    }

    private SchoolDomainService.EventoAsistencia entry(String event, Instant moment) {
        return new SchoolDomainService.EventoAsistencia(event, "3", null, moment,
                SchoolDomainService.Direccion.ENTRADA, null);
    }

    private SchoolDomainService.Autorizacion authorization(String id, String record, Instant moment) {
        return new SchoolDomainService.Autorizacion(id, SchoolDomainService.Ambito.ALUMNO, STUDENT, null,
                record, moment, moment.plusSeconds(3600), "Motivo ficticio");
    }
    private SchoolContext authorize(String uid, String school, SchoolPermission permission) {
        return access.authorize(SchoolPrincipal.personaVerificada(uid), school, permission);
    }
    private void seedSchool(String school, String admin, String studentName) throws Exception {
        firestore.collection("escuelas").document(school)
                .set(Map.of("activo", true, "zonaHoraria", "America/Mexico_City")).get();
        seedMember(school, admin, "ADMINISTRADOR");
        school(school, "grupos").document(GROUP)
                .set(Map.of("nombre", "Grupo ficticio", "activo", true)).get();
        school(school, "alumnos").document(STUDENT)
                .set(Map.of("nombre", studentName, "idGrupo", GROUP, "activo", true)).get();
        school(school, "dispositivos").document(DEVICE)
                .set(Map.of("activo", true, "versionCredencial", 1L)).get();
        school(school, "asignacionesLector").document(DEVICE + ":3")
                .set(Map.of("activo", true, "idAlumno", STUDENT, "idDispositivo", DEVICE)).get();
    }

    private void seedMember(String school, String uid, String role) throws Exception {
        firestore.collection("cuentas").document(uid).set(Map.of("activo", true)).get();
        school(school, "membresias").document(uid).set(Map.of("activo", true, "rol", role, "permisos", List.of("IMPORTAR", "EXPORTAR"))).get();
    }

    private CollectionReference school(String school, String collection) {
        return firestore.collection("escuelas").document(school).collection(collection);
    }
}








