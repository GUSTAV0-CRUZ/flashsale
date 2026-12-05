package dev.cruzs.gustavo.FlashSale.ticket.models;

import dev.cruzs.gustavo.FlashSale.ticket.enums.TicketStatusEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TicketTest {
  private TicketModel ticketModel;

  @BeforeEach
  void setUp() {
    UUID id = UUID.randomUUID();
    String name = "Name Test";
    Instant date = Instant.now().plus(Duration.ofDays(7));
    String location = "Location of test";
    String sector = "Sector of test";
    String type = "Ticket Type of test";
    BigDecimal price = BigDecimal.valueOf(50);
    TicketStatusEnum status = TicketStatusEnum.AVAILABLE;
    int quantity = 100;
    Instant instant = Instant.now();

    ticketModel = new TicketModel(id, name, date, location, sector, type, price, status, quantity, instant, instant);
  }

  @DisplayName("changeStatusSuccess - Should changed ticket per status=SOLD_OUT")
  @Test
  void changeStatusSuccess() {
    ticketModel.changeStatus(TicketStatusEnum.SOLD_OUT);

    assertEquals(TicketStatusEnum.SOLD_OUT, ticketModel.getStatus());
  }

  @DisplayName("changeStatusErrorCase1 - Should return error: Status cannot be null.")
  @Test
  void changeStatusErrorCase1() {
    IllegalArgumentException result = assertThrows(
        IllegalArgumentException.class,
        () -> ticketModel.changeStatus(null)
    );

    assertEquals("Status cannot be null.", result.getMessage());
  }

  @DisplayName("changeStatusErrorCase2 - Should return error: Status already updated.")
  @Test
  void changeStatusErrorCase2() {
    ticketModel.setStatus(TicketStatusEnum.AVAILABLE);
    IllegalArgumentException result = assertThrows(
        IllegalArgumentException.class,
        () -> ticketModel.changeStatus(TicketStatusEnum.AVAILABLE)
    );

    assertEquals("Status already updated.", result.getMessage());
  }
}
