package mx.edu.cetis117.asistencia.escuela.rest;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.regex.Pattern;

@Component
public final class SchoolRestScopeFilter extends OncePerRequestFilter {
    private static final Pattern SCHOOL = Pattern.compile("^/api/v2/escuelas/([A-Za-z0-9_-]+)(?:/|$)");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !path(request).startsWith("/api/v2/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");
        var path = SCHOOL.matcher(path(request));
        String[] query = request.getParameterValues("escuelaId");
        var headers = Collections.list(request.getHeaders("X-Escuela-Id"));
        if ((query != null || !headers.isEmpty()) && (!path.find()
                || (query != null && (query.length != 1 || !path.group(1).equals(query[0])))
                || (!headers.isEmpty() && (headers.size() != 1 || !path.group(1).equals(headers.getFirst()))))) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"solicitud_invalida\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    private static String path(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
}
