package com.btg.infrastructure.persistence.repository;

import com.btg.infrastructure.persistence.entity.ProductoEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductoR2dbcRepository extends ReactiveCrudRepository<ProductoEntity, Long> {
}
