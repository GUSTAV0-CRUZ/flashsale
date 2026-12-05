package dev.cruzs.gustavo.FlashSale.order.exceptions;

public class TicketSoldOut extends RuntimeException{
  public TicketSoldOut() {
    super("Ticket sold out.");
  }
}
