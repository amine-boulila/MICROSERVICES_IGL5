package tn.esprit.studentmanagement.apigateway.filters;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Filtre GLOBAL : s'applique à TOUTES les routes (préoccupation transverse).
 * Journalise chaque requête : méthode, chemin, route choisie, code HTTP et durée.
 *
 * Modèle réactif : chain.filter(exchange) renvoie un Mono<Void> qui se termine
 * quand la réponse est envoyée ; doFinally(...) s'exécute donc APRÈS le service appelé.
 *   code avant chain.filter  = "pre-filter"  (requête entrante)
 *   code dans doFinally(...) = "post-filter" (réponse sortante, succès OU erreur)
 */
@Component
public class LoggingGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(LoggingGlobalFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long start = System.currentTimeMillis();
        ServerHttpRequest request = exchange.getRequest();

        // doFinally (et non .then) : s'exécute aussi quand la requête échoue (service injoignable...)
        return chain.filter(exchange).doFinally(signal -> {
            Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
            log.info("{} {} -> route={} -> {} ({} ms, {})",
                    request.getMethod(),
                    request.getURI().getPath(),
                    route != null ? route.getId() : "aucune",
                    exchange.getResponse().getStatusCode(),
                    System.currentTimeMillis() - start,
                    signal); // onComplete = succès, onError = échec
        });
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE; // exécuté en premier : mesure la durée totale
    }
}
