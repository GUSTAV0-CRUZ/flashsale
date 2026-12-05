package dev.cruzs.gustavo.FlashSale.ticket.enums;

public enum TicketStatusEnum {
  AVAILABLE ("AVAILABLE"),
  SOLD_OUT ("SOLD_OUT"),
  UNAVAILABLE ("UNAVAILABLE");

  private final String value;
  TicketStatusEnum(String value) {
    this.value = value;
  }

  public String getValue() {
    return this.value;
  }
}
