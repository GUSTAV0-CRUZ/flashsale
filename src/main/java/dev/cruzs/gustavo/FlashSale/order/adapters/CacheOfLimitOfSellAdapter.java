package dev.cruzs.gustavo.FlashSale.order.adapters;

import com.github.benmanes.caffeine.cache.Cache;
import dev.cruzs.gustavo.FlashSale.order.enums.OrderStatusEnum;
import dev.cruzs.gustavo.FlashSale.order.gateways.CacheOfLimitOfSell;
import dev.cruzs.gustavo.FlashSale.order.repositories.OrderJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Component
public class CacheOfLimitOfSellAdapter implements CacheOfLimitOfSell {
  private final Logger logger = LoggerFactory.getLogger(CacheOfLimitOfSellAdapter.class);
  private final OrderJpaRepository orderJpaRepository;
  private final Cache<UUID, Long> cacheOfLimitOfSell;

  public CacheOfLimitOfSellAdapter(CacheManager cacheManager, OrderJpaRepository orderJpaRepository) {
    this.orderJpaRepository = orderJpaRepository;

    org.springframework.cache.Cache springCache = Objects.requireNonNull(
        cacheManager.getCache("limitOfSell"),
        "Cache 'limitOfSell' not found"
    );
    this.cacheOfLimitOfSell = (Cache<UUID, Long>) springCache.getNativeCache();
  }

  @Override
  public long calculateLimitOfSell(UUID ticketId, long limitBase) {
    logger.info("load count in db with ticketId={}", ticketId);

    long limitCurrent = orderJpaRepository.countByTicketIdAndStatusIn(
        ticketId,
        List.of(OrderStatusEnum.CONFIRMED, OrderStatusEnum.PENDING)
    );

    return limitBase -  limitCurrent;
  }

  @Override
  public boolean decrementLimitOfSell(UUID ticketId, long limitBase) {
    logger.info("decrement with ticketId={}", ticketId);

    Long newLimit = cacheOfLimitOfSell.asMap().compute(
        ticketId,
        (key, currentVal) -> {
          long baseLimit = (currentVal != null) ? currentVal : calculateLimitOfSell(ticketId, limitBase);
          return baseLimit - 1;
        }
    );

    if (newLimit < 0) {
      cacheOfLimitOfSell.asMap().computeIfPresent(ticketId, (key, val) -> val + 1);
      return false;
    }

    return true;
  }

  @Override
  public void incrementLimitOfSell(UUID ticketId, long limitBase) {
    logger.info("increment with ticketId={}", ticketId);

    cacheOfLimitOfSell.asMap().compute(
        ticketId,
        (key, currentVal) -> {
          long baseLimit = (currentVal != null) ? currentVal : calculateLimitOfSell(ticketId, limitBase);
          return baseLimit + 1;
        }
    );
  }
}
