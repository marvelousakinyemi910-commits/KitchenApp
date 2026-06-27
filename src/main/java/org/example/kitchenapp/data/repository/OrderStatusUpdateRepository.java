package org.example.kitchenapp.data.repository;

import org.example.kitchenapp.data.model.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderStatusUpdateRepository extends JpaRepository<OrderStatus, UUID> {
}
