package com.bancoandinodefomento.transferencias.api;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.server.HandlerFilterFunction;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import com.bancoandinodefomento.transferencias.usecase.IdempotencyConflictException;
import com.bancoandinodefomento.transferencias.usecase.ResourceNotFoundException;
import com.bancoandinodefomento.transferencias.usecase.TransferRuleException;

import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;

@Configuration
public class RouterRest {
    @Bean
    public RouterFunction<ServerResponse> routerFunction(Handler handler) {
        HandlerFilterFunction<ServerResponse, ServerResponse> errorHandling = (request, next) ->
                next.handle(request)
                        .onErrorResume(IdempotencyConflictException.class, exception ->
                                handler.error(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_CONFLICT",
                                        exception.getMessage()))
                        .onErrorResume(ResourceNotFoundException.class, handler::resourceNotFoundResponse)
                        .onErrorResume(TransferRuleException.class, handler::ruleErrorResponse)
                        .onErrorResume(ServerWebInputException.class, exception ->
                                handler.invalidDataResponse());

        return RouterFunctions.route()
                .POST("/transferencias", handler::createTransfer)
                .GET("/transferencias/{id}", handler::getTransfer)
                .GET("/cuentas/{numero}/movimientos", handler::getMovements)
                .filter(errorHandling)
                .build();
    }
}
