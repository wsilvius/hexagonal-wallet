package com.btg.domain.port;

import com.btg.domain.model.Cliente;
import reactor.core.publisher.Mono;

public interface ClienteRepository {
    Mono<Cliente> findById(Long idCliente);
    Mono<Cliente> save(Cliente cliente);
}
