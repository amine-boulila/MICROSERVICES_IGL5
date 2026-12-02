package tn.esprit.studentmanagement.enrollmentservice.exceptions;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import lombok.extern.slf4j.Slf4j;
import org.axonframework.commandhandling.CommandExecutionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tn.esprit.studentmanagement.enrollmentservice.aggregate.EnrollmentErrorCode;

import java.util.concurrent.CompletionException;
import java.util.stream.Collectors;

/**
 * Transforme les exceptions en réponses HTTP propres (format standard RFC 7807 "Problem Details").
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage()); // 404
    }

    @ExceptionHandler({InvalidReferenceException.class, IllegalArgumentException.class})
    public ProblemDetail handleBadRequest(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage()); // 400
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ProblemDetail handleConflict(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage()); // 409
    }

    /**
     * Erreur levée dans l'AGGREGATE (CQRS) et transportée par Axon.
     * Le code métier voyage dans getDetails() ; sans code, on reconnaît le refus de l'event store
     * de créer deux fois le même flux (double inscription), sinon c'est une erreur technique.
     */
    @ExceptionHandler(CommandExecutionException.class)
    public ProblemDetail handleCommandFailure(CommandExecutionException ex) {
        String code = ex.getDetails().map(Object::toString).orElse("");
        HttpStatus status = switch (code) {
            case EnrollmentErrorCode.INVALID_GRADE -> HttpStatus.BAD_REQUEST;                 // 400
            case EnrollmentErrorCode.INVALID_STATUS_TRANSITION -> HttpStatus.CONFLICT;        // 409
            default -> isDuplicateAggregate(ex) ? HttpStatus.CONFLICT : HttpStatus.INTERNAL_SERVER_ERROR;
        };
        if (status == HttpStatus.INTERNAL_SERVER_ERROR) {
            log.error("Échec technique d'une commande", ex);
        }
        String message = status == HttpStatus.CONFLICT && code.isEmpty()
                ? "Cette inscription existe déjà (l'event store refuse de recréer le même aggregate)"
                : ex.getMessage();
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, message);
        if (!code.isEmpty()) {
            pd.setProperty("code", code);
        }
        return pd;
    }

    /** Les QueryGateway renvoient des CompletableFuture : on déballe l'exception d'origine. */
    @ExceptionHandler(CompletionException.class)
    public ProblemDetail handleCompletion(CompletionException ex) {
        Throwable cause = ex.getCause();
        if (cause instanceof ResourceNotFoundException nf) {
            return handleNotFound(nf);
        }
        log.error("Échec d'une requête", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                cause != null ? cause.getMessage() : ex.getMessage());
    }

    @ExceptionHandler(RemoteServiceUnavailableException.class)
    public ProblemDetail handleRemoteUnavailable(RemoteServiceUnavailableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage()); // 503
    }

    /** Circuit OUVERT sans fallback applicable : on refuse vite, sans appeler le service distant. */
    @ExceptionHandler(CallNotPermittedException.class)
    public ProblemDetail handleCircuitOpen(CallNotPermittedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage()); // 503
    }

    /** Rate limiter : plus de 5 requêtes dans la même seconde. */
    @ExceptionHandler(RequestNotPermitted.class)
    public ProblemDetail handleRateLimited(RequestNotPermitted ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS,
                "Trop de requêtes : limite de 5 requêtes par seconde atteinte, réessayez dans un instant");
        pd.setProperty("rateLimiter", "enrollmentApi");
        return pd; // 429
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        String errors = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + " : " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, errors); // 400
    }

    /**
     * Double création du même aggregate : l'event store refuse un 2e événement n°0 pour ce flux.
     * Selon le stockage, l'erreur s'appelle AggregateStreamCreationException (JPA) ou porte
     * le code AXONIQ-2000 "invalid sequence" (Axon Server) : on cherche dans toute la chaîne de causes.
     */
    private static boolean isDuplicateAggregate(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            String text = t.getClass().getSimpleName() + " " + t.getMessage();
            if (text.contains("AggregateStreamCreationException") || text.contains("AXONIQ-2000")
                    || text.toLowerCase().contains("invalid sequence") || text.contains("already exists")) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }
}
