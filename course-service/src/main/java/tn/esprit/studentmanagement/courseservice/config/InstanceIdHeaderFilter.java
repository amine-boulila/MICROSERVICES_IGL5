package tn.esprit.studentmanagement.courseservice.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Ajoute l'en-tête "X-Instance-Id: course-service:<port>" à chaque réponse.
 * Avec plusieurs instances du même service, on voit ainsi QUELLE instance a répondu
 * (preuve de l'équilibrage de charge). Utile aussi en production pour le débogage.
 */
@Component
public class InstanceIdHeaderFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Instance-Id";

    private final Environment environment;

    public InstanceIdHeaderFilter(Environment environment) {
        this.environment = environment;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // local.server.port = port RÉELLEMENT utilisé (après surcharge éventuelle par --server.port)
        String instanceId = environment.getProperty("spring.application.name") + ":"
                + environment.getProperty("local.server.port", "?");
        response.setHeader(HEADER, instanceId);
        chain.doFilter(request, response);
    }
}
