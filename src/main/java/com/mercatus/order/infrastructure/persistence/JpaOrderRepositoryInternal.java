package com.mercatus.order.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface JpaOrderRepositoryInternal extends JpaRepository<OrderPO, Long> {

    Optional<OrderPO> findByOrderId(String orderId);

    List<OrderPO> findByUserId(String userId);
}
