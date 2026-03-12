package com.btg.infrastructure.persistence.repository;

import com.btg.infrastructure.persistence.entity.ClienteEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClienteR2dbcRepository extends ReactiveCrudRepository<ClienteEntity, Long> {
}
