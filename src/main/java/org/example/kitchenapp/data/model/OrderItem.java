package org.example.kitchenapp.data.model;

import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;
@Data
public class OrderItem {
   private  UUID orderItemId;
  private   UUID menuItemId;
  private   String menuItemName;
   private  int quantity;
   private  BigDecimal price;
   private BigDecimal subTotal;

}
