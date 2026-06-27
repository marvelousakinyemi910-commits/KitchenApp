package org.example.kitchenapp.data.repository;

import org.example.kitchenapp.data.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
}
