package tn.esprit.studentmanagement.courseservice.chaos;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Injecte les pannes simulées sur GET /courses/{id} (l'endpoint appelé par enrollment-service),
 * SANS toucher au code métier :
 *  - latence : Thread.sleep avant de traiter la requête (défaillance "temps de réponse")
 *  - corruption : renvoie 200 avec un JSON incohérent (défaillance "réponse incorrecte")
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "chaos.enabled", havingValue = "true")
public class ChaosFilter extends OncePerRequestFilter {

    private static final Pattern COURSE_BY_ID = Pattern.compile("^/courses/(\\d+)$");

    private final ChaosState chaos;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("GET".equals(request.getMethod()) && COURSE_BY_ID.matcher(request.getRequestURI()).matches());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long latency = chaos.getLatencyMs();
        if (latency > 0) {
            log.warn("[CHAOS] latence injectée : {} ms sur {}", latency, request.getRequestURI());
            try {
                Thread.sleep(latency);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        if (chaos.isCorruptResponses()) {
            Matcher m = COURSE_BY_ID.matcher(request.getRequestURI());
            m.matches();
            log.warn("[CHAOS] réponse corrompue renvoyée pour {}", request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            // id incohérent, code vide, crédits négatifs : un client naïf l'accepterait
            response.getWriter().write("{\"idCourse\":" + (Long.parseLong(m.group(1)) + 1000)
                    + ",\"name\":null,\"code\":\"\",\"credit\":-1}");
            return;
        }

        chain.doFilter(request, response);
    }
}
