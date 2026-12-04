package mx.edu.cetis117.asistencia.config;

import com.google.cloud.NoCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FirestoreConfig {

    @Bean
    public Firestore firestore(
            @Value("${cae.firestore.local:false}") boolean local,
            @Value("${server.address:}") String address) {
        if (local) {
            if (!"127.0.0.1".equals(address)) {
                throw new IllegalStateException("Firestore local requiere un servidor en loopback.");
            }
            String emulator = "127.0.0.1:8287";
            return FirestoreOptions.newBuilder()
                    .setProjectId("demo-cae2")
                    .setDatabaseId("(default)")
                    .setHost(emulator)
                    .setEmulatorHost(emulator)
                    .setCredentials(NoCredentials.getInstance())
                    .build()
                    .getService();
        }
        return FirestoreOptions.newBuilder()
                .setProjectId("cae-controlasistenciaescolar")
                .setDatabaseId("(default)")
                .build()
                .getService();
    }
}
