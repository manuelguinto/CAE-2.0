package mx.edu.cetis117.asistencia.config;

import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FirestoreConfig {

    @Bean
    public Firestore firestore() {
        if (System.getenv("FIRESTORE_EMULATOR_HOST") != null) {
            throw new IllegalStateException("Retira FIRESTORE_EMULATOR_HOST para usar el proyecto Firestore configurado.");
        }

        return FirestoreOptions.newBuilder()
                .setProjectId("cae-controlasistenciaescolar")
                .setDatabaseId("(default)")
                .build()
                .getService();
    }
}
