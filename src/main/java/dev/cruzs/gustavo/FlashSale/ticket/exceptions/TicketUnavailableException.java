package dev.cruzs.gustavo.FlashSale.ticket.exceptions;

public class TicketUnavailableException extends RuntimeException {
  public TicketUnavailableException() {
    super("Ticket unavailable");
  }
}
