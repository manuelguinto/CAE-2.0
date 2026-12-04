package mx.edu.cetis117.asistencia.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.net.URI;
import java.util.Arrays;

@Configuration
class SchoolWebCors implements WebMvcConfigurer {
    private final String[] origins;

    SchoolWebCors(
            @Value("${cae.web.origins:https://cae-controlasistenciaescolar.web.app,https://cae-controlasistenciaescolar.firebaseapp.com}") String origins,
            @Value("${cae.firestore.local:false}") boolean local,
            @Value("${cae.web.local:false}") boolean localPortal,
            @Value("${server.address:}") String address) {
        var allowed = Arrays.stream(origins.split(",")).map(String::strip).filter(s -> !s.isEmpty())
                .map(SchoolWebCors::exactOrigin);
        if ((local || localPortal) && "127.0.0.1".equals(address)) {
            allowed = java.util.stream.Stream.concat(allowed, java.util.stream.Stream.of(
                    "http://127.0.0.1:5173", "http://127.0.0.1:5185"));
        }
        this.origins = allowed.distinct().toArray(String[]::new);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        if (origins.length == 0) {
            return;
        }
        registry.addMapping("/api/v2/**").allowedOrigins(origins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("Authorization", "Content-Type", "Accept", "X-Escuela-Id")
                .exposedHeaders("Content-Disposition").allowCredentials(false);
    }

    private static String exactOrigin(String value) {
        URI origin = URI.create(value);
        if (!"https".equals(origin.getScheme()) || origin.getHost() == null || origin.getUserInfo() != null
                || !origin.getRawPath().isEmpty() || origin.getRawQuery() != null || origin.getRawFragment() != null) {
            throw new IllegalArgumentException("Los orígenes web de CAE deben ser orígenes HTTPS exactos.");
        }
        return value;
    }
}
