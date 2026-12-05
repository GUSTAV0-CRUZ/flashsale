package dev.cruzs.gustavo.FlashSale.order.models;

import dev.cruzs.gustavo.FlashSale.order.enums.OrderStatusEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OrderTest {
  private OrderModel orderModel;

  @BeforeEach
  void setUp() {
    UUID orderId =  UUID.randomUUID();
    String idempotencyKey = UUID.randomUUID().toString();
    String cpfHolder = "591.385.200-10";
    String emailHolder = "test@gmail.com";
    BigDecimal orderValue = BigDecimal.valueOf(50);

    orderModel = OrderModel.create(orderId, idempotencyKey, cpfHolder, emailHolder, orderValue);
  }

  @Test
  void create() {
    assertNotNull(orderModel);
    assertNotNull(orderModel.getId());
    assertNotNull(orderModel.getTicketId());
    assertNotNull(orderModel.getIdempotencyKey());
    assertEquals("591.385.200-10", orderModel.getCpfHolder());
    assertEquals("test@gmail.com",  orderModel.getEmailHolder());
    assertEquals(BigDecimal.valueOf(50),  orderModel.getTicketValue());
    assertEquals(OrderStatusEnum.PENDING, orderModel.getStatus());
  }

  @DisplayName("confirmSuccess - Should return order with status=SOLD")
  @Test
  void confirmSuccess() {
    orderModel.setStatus(OrderStatusEnum.PENDING);
    orderModel.confirm();

    assertEquals(OrderStatusEnum.CONFIRMED, orderModel.getStatus());
  }

  @DisplayName("confirmError - Should return error: Status must be PENDING.")
  @Test
  void confirmError() {
    orderModel.setStatus(OrderStatusEnum.CONFIRMED);
    IllegalArgumentException result = assertThrows(
        IllegalArgumentException.class,
        () -> orderModel.confirm()
    );

    assertEquals("Status must be PENDING.", result.getMessage());
  }

  @DisplayName("cancelSuccess - Should return order with status=AVAILABLE")
  @Test
  void cancelSuccess() {
    orderModel.setStatus(OrderStatusEnum.PENDING);
    orderModel.cancel();

    assertEquals(OrderStatusEnum.CANCELLED, orderModel.getStatus());
  }

  @DisplayName("cancelError - Should return error: Status must be PENDING.")
  @Test
  void cancelError() {
    orderModel.setStatus(OrderStatusEnum.CONFIRMED);
    IllegalArgumentException result = assertThrows(
        IllegalArgumentException.class,
        () -> orderModel.confirm()
    );

    assertEquals("Status must be PENDING.", result.getMessage());
  }

  @DisplayName("refundSuccess - Should return order with status=AVAILABLE")
  @Test
  void refundSuccess() {
    Instant now = Instant.now();

    orderModel.setCreatedAt(now);
    orderModel.setUpdatedAt(now);

    Instant dataOfEvent = now.plus(7, ChronoUnit.DAYS);

    orderModel.setStatus(OrderStatusEnum.CONFIRMED);

    orderModel.refund(dataOfEvent);

    assertEquals(OrderStatusEnum.REFUND, orderModel.getStatus());
  }

  @DisplayName("refundErrorCase1 - Should return error: Status must be CONFIRMED.")
  @Test
  void refundErrorCase1() {
    Instant now = Instant.now();

    orderModel.setCreatedAt(now);
    orderModel.setUpdatedAt(now);

    Instant dataOfEvent = now.plus(7, ChronoUnit.DAYS);

    orderModel.setStatus(OrderStatusEnum.PENDING);

    IllegalArgumentException result = assertThrows(
        IllegalArgumentException.class,
        () -> orderModel.refund(dataOfEvent)
    );

    assertEquals("Status must be CONFIRMED.", result.getMessage());
  }

  @DisplayName("refundErrorCase2 - Should return error: Event dataOfEvent has already passed, or is today.")
  @Test
  void refundErrorCase2() {
    Instant now = Instant.now();

    orderModel.setCreatedAt(now);
    orderModel.setUpdatedAt(now);

    Instant dataOfEvent = now.minus(Duration.ofSeconds(1));

    orderModel.setStatus(OrderStatusEnum.CONFIRMED);

    IllegalArgumentException result = assertThrows(
        IllegalArgumentException.class,
        () -> orderModel.refund(dataOfEvent)
    );

    assertEquals("Event dataOfEvent has already passed, or is today.", result.getMessage());
  }

  @DisplayName("refundErrorCase3 - Should return error: Deadline 7 day expired.")
  @Test
  void refundErrorCase3() {
    Instant now = Instant.now();

    orderModel.setCreatedAt(now);
    orderModel.setUpdatedAt(Instant.now().minus(Duration.ofDays(8)));

    Instant dataOfEvent = now.plus(7, ChronoUnit.DAYS);

    orderModel.setStatus(OrderStatusEnum.CONFIRMED);

    IllegalArgumentException result = assertThrows(
        IllegalArgumentException.class,
        () -> orderModel.refund(dataOfEvent)
    );

    assertEquals("Deadline 7 day expired.", result.getMessage());
  }

  @DisplayName("refundErrorCase4 - Should return error: Deadline 48 hours expired.")
  @Test
  void refundErrorCase4() {
    Instant now = Instant.now();

    orderModel.setCreatedAt(now);
    orderModel.setUpdatedAt(Instant.now());

    Instant dataOfEvent = now.plus(Duration.ofDays(1));

    orderModel.setStatus(OrderStatusEnum.CONFIRMED);

    IllegalArgumentException result = assertThrows(
        IllegalArgumentException.class,
        () -> orderModel.refund(dataOfEvent)
    );

    assertEquals("Deadline 48 hours expired.", result.getMessage());
  }
}