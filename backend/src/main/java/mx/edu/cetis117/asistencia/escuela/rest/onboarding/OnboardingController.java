package mx.edu.cetis117.asistencia.escuela.rest.onboarding;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v2")
public final class OnboardingController {
    private final OnboardingService service;

    public OnboardingController(OnboardingService service) {
        this.service = service;
    }

    @PostMapping("/sesiones")
    public OnboardingService.SessionResult signIn(@RequestBody SignIn input) {
        return service.signIn(input.usuario(), input.clave());
    }

    @PostMapping("/sesiones/codigo")
    public OnboardingService.SessionResult signInByCode(@RequestBody CodeSignIn input) {
        return service.signInByCode(input.codigo());
    }

    @PostMapping("/sesiones/tutor")
    public OnboardingService.TutorPortal tutorPortal(@RequestBody CodeSignIn input,
            jakarta.servlet.http.HttpServletRequest request) {
        return service.tutorPortal(input.codigo(), request.getRemoteAddr());
    }

    @DeleteMapping("/sesiones")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void signOut(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        service.signOut(authorization);
    }

    @GetMapping("/plataforma/escuelas")
    public java.util.List<OnboardingService.SchoolSummary> listSchools(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return service.listSchools(authorization);
    }

    @GetMapping("/usuarios-sistema")
    public java.util.List<OnboardingService.SystemUserSummary> listSystemUsers(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return service.listSystemUsers(authorization);
    }

    @PutMapping("/usuarios-sistema/{documentoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateSystemUser(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String documentoId, @RequestBody OnboardingService.SystemUserUpdate input) {
        service.updateSystemUser(authorization, documentoId, input);
    }

    @PutMapping("/plataforma/escuelas/{escuelaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateSchool(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @RequestBody OnboardingService.SchoolUpdate input) {
        service.updateSchool(authorization, escuelaId, input);
    }

    @PostMapping("/plataforma/escuelas")
    @ResponseStatus(HttpStatus.CREATED)
    public void createSchool(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody OnboardingService.CreateSchool input) {
        service.createSchool(authorization, input);
    }

    @PostMapping("/escuelas/{escuelaId}/administradores")
    @ResponseStatus(HttpStatus.CREATED)
    public void createAdministrator(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String escuelaId, @RequestBody OnboardingService.CreateAdmin input) {
        service.createAdministrator(authorization, escuelaId, input);
    }

    public record SignIn(String usuario, String clave) {}
    public record CodeSignIn(String codigo) {}
}
