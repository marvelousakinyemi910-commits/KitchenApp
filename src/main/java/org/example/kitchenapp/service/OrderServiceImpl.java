package org.example.kitchenapp.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.kitchenapp.data.model.*;
import org.example.kitchenapp.data.model.enums.OrderStatus;
import org.example.kitchenapp.data.repository.*;
import org.example.kitchenapp.dto.request.OrderRequest;
import org.example.kitchenapp.dto.response.OrderResponse;
import org.example.kitchenapp.exceptions.OrderNotFoundException;
import org.example.kitchenapp.kafka.event.OrderStatusEvent;
import org.example.kitchenapp.kafka.producer.OrderEventProducer;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusUpdateRepository orderStatusUpdateRepository;
    private final MenuItemRepository menuItemRepository;
    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final OrderEventProducer orderEventProducer;

    public Order placeOrder(OrderRequest request) {
        User customer = userRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new OrderNotFoundException("Customer not found"));

        Branch branch = branchRepository.findById(request.getBranchId())
                .orElseThrow(() -> new OrderNotFoundException("Branch not found"));

        Order order = new Order();
        order.setCustomer(customer);
        order.setBranch(branch);
        order.setOrderType(request.getOrderType());
        order.setDeliveryAddress(request.getDeliveryAddress());
        order.setStatus(OrderStatus.RECEIVED);

        List<OrderItem> items = request.getItems().stream().map(itemRequest -> {
            MenuItem menuItem = menuItemRepository.findById(itemRequest.getMenuItemId())
                    .orElseThrow(() -> new OrderNotFoundException("Menu item not found"));

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setMenuItem(menuItem);
            orderItem.setMenuItemName(menuItem.getName());
            orderItem.setQuantity(itemRequest.getQuantity());
            orderItem.setUnitPrice(menuItem.getPrice());
            orderItem.setSubTotal(menuItem.getPrice()
                    .multiply(BigDecimal.valueOf(itemRequest.getQuantity())));
            orderItem.setSpecialInstructions(itemRequest.getSpecialInstructions());
            return orderItem;
        }).collect(Collectors.toList());

        order.setItems(items);
        order.setTotalAmount(items.stream()
                .map(OrderItem::getSubTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        Order savedOrder = orderRepository.save(order);

        // Publish RECEIVED event to Kafka
        orderEventProducer.publishOrderEvent(OrderStatusEvent.builder()
                .orderId(savedOrder.getOrderId())
                .branchId(branch.getBranchId())
                .customerId(customer.getUserId())
                .oldStatus(null)
                .newStatus(OrderStatus.RECEIVED)
                .orderType(savedOrder.getOrderType())
                .changedAt(LocalDateTime.now())
                .build());

        log.info("Order placed successfully: {}", savedOrder.getOrderId());
        return savedOrder;
    }

    // KitchenStaff updates order status
    public Order updateOrderStatus(UUID orderId, UUID staffId, OrderStatus newStatus, String note) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        User staff = userRepository.findById(staffId)
                .orElseThrow(() -> new OrderNotFoundException("Staff not found"));

        OrderStatus oldStatus = order.getStatus();
        order.setStatus(newStatus);
        orderRepository.save(order);

        // Save status update history
        OrderStatusUpdate statusUpdate = new OrderStatusUpdate();
        statusUpdate.setOrder(order);
        statusUpdate.setUpdatedBy(staff);
        statusUpdate.setOldStatus(oldStatus);
        statusUpdate.setNewStatus(newStatus);
        statusUpdate.setNote(note);
        orderStatusUpdateRepository.save(statusUpdate);

        // Publish status change event to Kafka
        orderEventProducer.publishOrderEvent(OrderStatusEvent.builder()
                .orderId(order.getOrderId())
                .branchId(order.getBranch().getBranchId())
                .customerId(order.getCustomer().getUserId())
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .orderType(order.getOrderType())
                .note(note)
                .changedAt(LocalDateTime.now())
                .build());

        log.info("Order {} status updated from {} to {}", orderId, oldStatus, newStatus);
        return order;
    }

    // BranchManager views live order queue
    public List<Order> getLiveOrdersByBranch(UUID branchId) {
        return orderRepository.findByBranch_BranchIdAndStatusIn(
                branchId,
                List.of(OrderStatus.RECEIVED, OrderStatus.PREPARING, OrderStatus.READY)
        );
    }

    // Get single order details
    public Order getOrderById(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));
    }
}