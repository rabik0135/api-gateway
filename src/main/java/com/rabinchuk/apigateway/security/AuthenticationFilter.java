package com.rabinchuk.apigateway.security;


import com.rabinchuk.apigateway.dto.UserInfo;
import com.rabinchuk.apigateway.dto.ValidateTokenRequest;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

public class AuthenticationFilter extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    private final List<String> openApiEndpoints = List.of(
            "api/auth/signIn",
            "api/auth/SignUp"
    );

    private final WebClient.Builder webClientBuilder;

    public AuthenticationFilter(WebClient.Builder webClientBuilder) {
        super(Config.class);
        this.webClientBuilder = webClientBuilder;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return ((exchange, chain) -> {
            String path = exchange.getRequest().getURI().getPath();

            if (openApiEndpoints.contains(path)) {
                return chain.filter(exchange);
            }

            if (!exchange.getRequest().getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                return onError(exchange, HttpStatus.UNAUTHORIZED);
            }

            String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return onError(exchange, HttpStatus.UNAUTHORIZED);
            }
            String token = authHeader.substring(7);

            return webClientBuilder.build()
                    .post()
                    .uri("http://localhost:8082/api/auth/validate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(new ValidateTokenRequest(token))
                    .retrieve()
                    .bodyToMono(UserInfo.class)
                    .flatMap(userInfo -> {
                        exchange.getRequest().mutate()
                                .header("X-User-Id", userInfo.id())
                                .header("X-User-Roles", String.join(",", userInfo.roles()));
                        return chain.filter(exchange);
                    })
                    .onErrorResume(e -> {
                        return onError(exchange, HttpStatus.UNAUTHORIZED);
                    });
        });
    }


    private Mono<Void> onError(ServerWebExchange exchange, HttpStatus httpStatus) {
        exchange.getResponse().setStatusCode(httpStatus);
        return exchange.getResponse().setComplete();

    }

    public static class Config {

    }

}

