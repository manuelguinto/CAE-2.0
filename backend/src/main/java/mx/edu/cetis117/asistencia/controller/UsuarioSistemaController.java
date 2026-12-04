package mx.edu.cetis117.asistencia.controller;

import jakarta.validation.Valid;
import mx.edu.cetis117.asistencia.dto.ActualizarUsuarioSistemaRequest;
import mx.edu.cetis117.asistencia.dto.CrearUsuarioSistemaRequest;
import mx.edu.cetis117.asistencia.dto.UsuarioSistemaResponse;
import mx.edu.cetis117.asistencia.service.AdministracionUsuarioSistemaService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/usuarios-sistema")
@CrossOrigin(origins = "*")
public class UsuarioSistemaController {

    private final AdministracionUsuarioSistemaService usuarios;

    public UsuarioSistemaController(
            AdministracionUsuarioSistemaService usuarios
    ) {
        this.usuarios = usuarios;
    }

    @GetMapping
    public List<UsuarioSistemaResponse> listar(
            @RequestHeader("X-Codigo-Sistema") String codigo
    ) throws Exception {
        return usuarios.listar(codigo);
    }

    @PostMapping
    public ResponseEntity<UsuarioSistemaResponse> crear(
            @RequestHeader("X-Codigo-Sistema") String codigo,
            @Valid @RequestBody CrearUsuarioSistemaRequest request
    ) throws Exception {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(usuarios.crear(request, codigo));
    }

    @PutMapping("/{idUsuario}")
    public ResponseEntity<UsuarioSistemaResponse> actualizar(
            @PathVariable String idUsuario,
            @RequestHeader("X-Codigo-Sistema") String codigo,
            @Valid @RequestBody ActualizarUsuarioSistemaRequest request
    ) throws Exception {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(usuarios.actualizar(idUsuario, request, codigo));
    }

    @DeleteMapping("/{idUsuario}")
    public Map<String, Object> eliminar(
            @PathVariable String idUsuario,
            @RequestHeader("X-Codigo-Sistema") String codigo
    ) throws Exception {
        return usuarios.eliminar(idUsuario, codigo);
    }

    @PostMapping("/{idUsuario}/generar-clave")
    public ResponseEntity<mx.edu.cetis117.asistencia.escuela.rest.onboarding.SystemAccessCodes.RenovacionCodigo> generarClave(
            @PathVariable String idUsuario, @RequestHeader("X-Codigo-Sistema") String codigo) throws Exception {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(usuarios.prepareSystemCode(idUsuario, codigo));
    }
}
