package com.btg.infrastructure.api;

import com.btg.domain.exception.BusinessNotFoundException;
import com.btg.domain.exception.MontoInvalidoException;
import com.btg.domain.exception.SaldoInsuficienteException;
import com.btg.infrastructure.api.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;
import java.time.OffsetDateTime;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SaldoInsuficienteException.class)
    public ResponseEntity<ErrorResponse> handleSaldoInsuficiente(SaldoInsuficienteException ex,
                                                                  ServerWebExchange exchange) {
        log.warn("[Handler] SaldoInsuficiente - path={}, message={}", path(exchange), ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(
                ErrorResponse.builder()
                        .timestamp(OffsetDateTime.now())
                        .path(path(exchange))
                        .status(HttpStatus.UNPROCESSABLE_ENTITY.value())
                        .error(ex.getMessage())
                        .technical(ex.toString())
                        .build()
        );
    }

    @ExceptionHandler(MontoInvalidoException.class)
    public ResponseEntity<ErrorResponse> handleMontoInvalido(MontoInvalidoException ex,
                                                              ServerWebExchange exchange) {
        log.warn("[Handler] MontoInvalido - path={}, message={}", path(exchange), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                ErrorResponse.builder()
                        .timestamp(OffsetDateTime.now())
                        .path(path(exchange))
                        .status(HttpStatus.BAD_REQUEST.value())
                        .error(ex.getMessage())
                        .technical(ex.toString())
                        .build()
        );
    }

    @ExceptionHandler(BusinessNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(BusinessNotFoundException ex,
                                                        ServerWebExchange exchange) {
        log.warn("[Handler] NotFound - path={}, message={}", path(exchange), ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                ErrorResponse.builder()
                        .timestamp(OffsetDateTime.now())
                        .path(path(exchange))
                        .status(HttpStatus.NOT_FOUND.value())
                        .error(ex.getMessage())
                        .technical(ex.toString())
                        .build()
        );
    }

    private String path(ServerWebExchange exchange) {
        return exchange.getRequest().getPath().value();
    }
}
