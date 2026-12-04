package mx.edu.cetis117.asistencia.service;

import mx.edu.cetis117.asistencia.config.FirestoreCollections;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.Transaction;
import mx.edu.cetis117.asistencia.escuela.rest.onboarding.SystemAccessCodes;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QuerySnapshot;
import mx.edu.cetis117.asistencia.dto.ActualizarUsuarioSistemaRequest;
import mx.edu.cetis117.asistencia.dto.CrearUsuarioSistemaRequest;
import mx.edu.cetis117.asistencia.dto.UsuarioSistemaResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AdministracionUsuarioSistemaService {

    private final Firestore firestore;
    private final UsuarioSistemaService autenticacion;
    private final SystemAccessCodes codes;

    public AdministracionUsuarioSistemaService(
            Firestore firestore,
            UsuarioSistemaService autenticacion, SystemAccessCodes codes
    ) {
        this.firestore = firestore;
        this.autenticacion = autenticacion;
        this.codes = codes;
    }

    public List<UsuarioSistemaResponse> listar(String codigo)
            throws Exception {
        autorizar(codigo);

        QuerySnapshot consulta = coleccion().get().get();
        List<UsuarioSistemaResponse> resultado = new ArrayList<>();
        for (DocumentSnapshot documento : consulta.getDocuments()) {
            resultado.add(respuesta(documento));
        }
        resultado.sort(Comparator.comparing(
                UsuarioSistemaResponse::idUsuario,
                String.CASE_INSENSITIVE_ORDER
        ));
        return resultado;
    }

    public UsuarioSistemaResponse crear(
            CrearUsuarioSistemaRequest request,
            String codigo
    ) throws Exception {
        autorizar(codigo);

        Map<String, Object> datos = new HashMap<>();
        datos.put("nombre", request.nombre().trim());
        datos.put("rol", request.rol().trim());
        datos.put("tituloPuesto", textoOpcional(request.tituloPuesto()));
        datos.put("activo", true);
        datos.put("fechaCreacion", Timestamp.now());

        return transact(tx -> {
            String id = siguienteIdUsuario(tx);
            var reference = coleccion().document();
            String codigoGenerado = codes.issueSystemCode(tx, reference.getId(), null);
            datos.put("codigoHash", SystemAccessCodes.encode(codigoGenerado));
            datos.put("idUsuario", id);
            tx.create(reference, datos);
            return respuesta(datos, codigoGenerado);
        });
    }

    public UsuarioSistemaResponse actualizar(
            String idUsuario,
            ActualizarUsuarioSistemaRequest request,
            String codigo
    ) throws Exception {
        DocumentSnapshot actor = autorizar(codigo);
        DocumentSnapshot existente = buscarPorId(idUsuario);
        if (existente == null) {
            throw new IllegalArgumentException("Usuario de sistema no encontrado");
        }

        boolean activo = request.activo() == null
                ? Boolean.TRUE.equals(existente.getBoolean("activo"))
                : request.activo();
        if (!activo && existente.getId().equals(actor.getId())) {
            throw new IllegalArgumentException(
                    "No puedes desactivar tu propio usuario mientras tienes la sesión activa"
            );
        }

        Map<String, Object> cambios = new HashMap<>();
        cambios.put("nombre", request.nombre().trim());
        cambios.put("rol", request.rol().trim());
        cambios.put("tituloPuesto", textoOpcional(request.tituloPuesto()));
        cambios.put("activo", activo);
        cambios.put("fechaActualizacion", Timestamp.now());

        return transact(tx -> {
            var current = tx.get(existente.getReference()).get();
            String hash = codes.applySystemCode(tx, current, actor.getId(), request.renovacionId());
            if (hash != null) cambios.put("codigoHash", hash);
            tx.update(current.getReference(), cambios);
            Map<String, Object> actualizado = new HashMap<>(current.getData());
            actualizado.putAll(cambios);
            return respuesta(actualizado, null);
        });
    }

    public SystemAccessCodes.RenovacionCodigo prepareSystemCode(String idUsuario, String codigo) throws Exception {
        var actor = autorizar(codigo);
        var target = buscarPorId(idUsuario);
        if (target == null) throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND);
        return transact(tx -> {
            var current = tx.get(target.getReference()).get();
            if (!current.exists()) throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND);
            return codes.prepareSystemCode(tx, current, actor.getId());
        });
    }

    public Map<String, Object> eliminar(
            String idUsuario,
            String codigo
    ) throws Exception {
        DocumentSnapshot actor = autorizar(codigo);
        DocumentSnapshot existente = buscarPorId(idUsuario);
        if (existente == null) {
            throw new IllegalArgumentException("Usuario de sistema no encontrado");
        }
        if (existente.getId().equals(actor.getId())) {
            throw new IllegalArgumentException(
                    "No puedes eliminar tu propio usuario mientras tienes la sesión activa"
            );
        }

        existente.getReference().update(Map.of(
                "activo", false,
                "fechaActualizacion", Timestamp.now()
        )).get();

        return Map.of(
                "idUsuario", existente.getString("idUsuario"),
                "activo", false,
                "mensaje", "Usuario eliminado"
        );
    }

    private DocumentSnapshot autorizar(String codigo) throws Exception {
        if (!SystemAccessCodes.valid(codigo)) {
            throw new IllegalArgumentException("Código de sistema requerido");
        }
        DocumentSnapshot usuario = autenticacion.buscarPorCodigo(codigo);
        if (usuario == null) {
            throw new IllegalArgumentException("Código de usuario de sistema inválido");
        }
        if (!Boolean.TRUE.equals(usuario.get("EsSuperUsuario"))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }
        return usuario;
    }

    private DocumentSnapshot buscarPorId(String idUsuario) throws Exception {
        String idNormalizado = normalizarId(idUsuario);
        QuerySnapshot consulta = coleccion().get().get();
        DocumentSnapshot encontrado = null;
        for (DocumentSnapshot documento : consulta.getDocuments()) {
            String idExistente = documento.getString("idUsuario");
            if (idExistente != null
                    && idNormalizado.equals(normalizarId(idExistente))) {
                if (encontrado != null) {
                    throw new IllegalArgumentException(
                            "Hay usuarios con el mismo ID; corrige el catálogo antes de editar"
                    );
                }
                encontrado = documento;
            }
        }
        return encontrado;
    }

    private String siguienteIdUsuario(Transaction tx) throws Exception {
        long maximo = 0;
        for (DocumentSnapshot documento : tx.get(coleccion()).get().getDocuments()) {
            maximo = Math.max(maximo, idNumerico(documento.getId()));
            maximo = Math.max(maximo, idNumerico(documento.getString("idUsuario")));
        }
        if (maximo == Long.MAX_VALUE) {
            throw new IllegalArgumentException("Se alcanzó el límite de IDs de usuarios");
        }
        return Long.toString(maximo + 1);
    }

    private static long idNumerico(String valor) {
        if (valor == null || !valor.matches("[0-9]+")) {
            return 0;
        }
        try {
            return Long.parseLong(valor);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private <T> T transact(Transaction.Function<T> operation) throws Exception {
        try {
            return firestore.runTransaction(operation).get();
        } catch (java.util.concurrent.ExecutionException exception) {
            for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
                if (cause instanceof org.springframework.web.server.ResponseStatusException status) throw status;
            }
            throw exception;
        }
    }

    private CollectionReference coleccion() {
        return firestore.collection(FirestoreCollections.USUARIOS_SISTEMA);
    }

    private static String normalizarId(String valor) {
        if (valor == null || !valor.trim().matches("[A-Za-z0-9._-]{1,64}")) {
            throw new IllegalArgumentException(
                    "El ID de usuario debe tener de 1 a 64 caracteres: letras, números, punto, guion o guion bajo"
            );
        }
        return valor.trim().toUpperCase(Locale.ROOT);
    }

    private static String textoOpcional(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private static UsuarioSistemaResponse respuesta(DocumentSnapshot documento) {
        return respuesta(documento.getData(), null);
    }

    private static UsuarioSistemaResponse respuesta(Map<String, Object> datos, String codigoGenerado) {
        Object activo = datos.get("activo");
        return new UsuarioSistemaResponse(
                String.valueOf(datos.getOrDefault("idUsuario", "")),
                String.valueOf(datos.getOrDefault("nombre", "")),
                String.valueOf(datos.getOrDefault("rol", "")),
                String.valueOf(datos.getOrDefault("tituloPuesto", "")),
                Boolean.TRUE.equals(activo), codigoGenerado
        );
    }
}
