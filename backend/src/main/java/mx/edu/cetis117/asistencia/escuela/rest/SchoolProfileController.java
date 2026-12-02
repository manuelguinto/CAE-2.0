package mx.edu.cetis117.asistencia.escuela.rest;

import mx.edu.cetis117.asistencia.escuela.SchoolAccess;
import mx.edu.cetis117.asistencia.escuela.rest.auth.SchoolRestAuth;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
final class SchoolProfileController {
    private final SchoolRestAuth auth;
    private final SchoolAccess access;

    SchoolProfileController(SchoolRestAuth auth, SchoolAccess access) {
        this.auth = auth;
        this.access = access;
    }

    @GetMapping("/api/v2/me/escuelas")
    List<SchoolAccess.SchoolSummary> schools(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return access.listSchools(auth.authenticateHuman(authorization));
    }
}
