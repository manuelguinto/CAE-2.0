package mx.edu.cetis117.asistencia.service;

import mx.edu.cetis117.asistencia.config.FirestoreCollections;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QuerySnapshot;
import mx.edu.cetis117.asistencia.escuela.rest.onboarding.SystemAccessCodes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class UsuarioSistemaService {

    private final Firestore firestore;
    private final SystemAccessCodes codes;
    private final boolean localCloudPlatform;

    public UsuarioSistemaService(
            Firestore firestore,
            SystemAccessCodes codes,
            @Value("${cae.platform.local-cloud-demo:false}") boolean allowLocalCloudPlatform,
            @Value("${cae.firestore.local:false}") boolean emulator,
            @Value("${server.address:}") String address
    ) {
        this.firestore = firestore;
        this.codes = codes;
        this.localCloudPlatform = allowLocalCloudPlatform && !emulator && "127.0.0.1".equals(address);
    }

    public DocumentSnapshot buscarPorCodigo(
            String codigo
    ) throws Exception {
        if (!SystemAccessCodes.valid(codigo)) return null;
        var account = firestore.runTransaction(tx -> codes.find(tx, codigo)).get();
        if (account == null || !Boolean.TRUE.equals(account.getBoolean("activo")) || !esUsuarioLegado(account)) {
            return null;
        }
        if ("0000".equals(codigo)) {
            return localCloudPlatform && FirestoreCollections.PLATAFORMA_LOCAL_ID.equals(account.getId())
                    && Boolean.TRUE.equals(account.getBoolean("EsSuperUsuario"))
                    && Boolean.TRUE.equals(account.getBoolean("accesoSoloLocal")) ? account : null;
        }
        return noEsPlataformaSoloLocal(account) ? account : null;
    }

    public DocumentSnapshot buscarPorIdUsuario(
            String idUsuario
    ) throws Exception {

        QuerySnapshot query = firestore
                .collection(FirestoreCollections.USUARIOS_SISTEMA)
                .whereEqualTo("idUsuario", idUsuario)
                .whereEqualTo("activo", true)
                .limit(1)
                .get()
                .get();

        return query.getDocuments().stream().filter(UsuarioSistemaService::esUsuarioLegado)
                .filter(UsuarioSistemaService::noEsPlataformaSoloLocal).findFirst().orElse(null);
    }

    private static boolean noEsPlataformaSoloLocal(DocumentSnapshot usuario) {
        return !FirestoreCollections.PLATAFORMA_LOCAL_ID.equals(usuario.getId())
                && !Boolean.TRUE.equals(usuario.get("accesoSoloLocal"));
    }

    private static boolean esUsuarioLegado(DocumentSnapshot usuario) {
        Object escuela = usuario.get("escuelaId");
        return escuela == null || escuela instanceof String id && id.isBlank();
    }
}
