package com.mercatus.order.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface JpaOrderRepositoryInternal extends JpaRepository<OrderPO, Long> {

    Optional<OrderPO> findByOrderId(String orderId);
}
