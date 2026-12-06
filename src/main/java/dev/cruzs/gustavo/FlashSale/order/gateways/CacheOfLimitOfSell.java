package dev.cruzs.gustavo.FlashSale.order.gateways;

import java.util.UUID;

public interface CacheOfLimitOfSell {
  long calculateLimitOfSell(UUID ticketId, long limitBase);
  boolean decrementLimitOfSell(UUID ticketId, long limitBase);
  void incrementLimitOfSell(UUID ticketId, long limitBase);
}
