package org.example.kitchenapp.data.model;

import lombok.Data;
import org.example.kitchenapp.data.model.enums.OrderStatus;
import org.springframework.data.annotation.Id;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
public class Order {
 private    UUID orderId;
   private  UUID userId;
    private UUID branchId;
    private   OrderStatus status;
   private String deliveryAddress;
    private BigDecimal totalPrice;
    private LocalDateTime createdAt;
  private  LocalDateTime updatedAt;


}
