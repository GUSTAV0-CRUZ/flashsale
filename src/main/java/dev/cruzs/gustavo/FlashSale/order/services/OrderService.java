package dev.cruzs.gustavo.FlashSale.order.services;

import com.github.benmanes.caffeine.cache.Cache;
import dev.cruzs.gustavo.FlashSale.notification.services.NotificationService;
import dev.cruzs.gustavo.FlashSale.order.dtos.OrderSellDto;
import dev.cruzs.gustavo.FlashSale.order.dtos.OrderSellResponseDto;
import dev.cruzs.gustavo.FlashSale.order.enums.OrderStatusEnum;
import dev.cruzs.gustavo.FlashSale.order.exceptions.OrderNotFoundException;
import dev.cruzs.gustavo.FlashSale.order.exceptions.TicketSoldOut;
import dev.cruzs.gustavo.FlashSale.order.models.OrderModel;
import dev.cruzs.gustavo.FlashSale.order.repositories.OrderJpaRepository;
import dev.cruzs.gustavo.FlashSale.payment.dtos.ProcessPaymentDto;
import dev.cruzs.gustavo.FlashSale.payment.dtos.QrCodeDto;
import dev.cruzs.gustavo.FlashSale.payment.services.PaymentService;
import dev.cruzs.gustavo.FlashSale.ticket.enums.TicketStatusEnum;
import dev.cruzs.gustavo.FlashSale.ticket.models.TicketModel;
import dev.cruzs.gustavo.FlashSale.ticket.services.TicketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class OrderService {
  private final Logger logger = LoggerFactory.getLogger(OrderService.class);
  private final TransactionTemplate transactionTemplate;

  private final OrderJpaRepository orderJpaRepository;
  private final TicketService ticketService;
  private final PaymentService paymentService;
  private final NotificationService notificationService;
  private final Cache<UUID, Long> cacheOfLimitOfSell;

  public OrderService(
      TransactionTemplate transactionTemplate,
      OrderJpaRepository orderJpaRepository,
      TicketService ticketService,
      PaymentService paymentService,
      NotificationService notificationService,
      CacheManager cacheManager
  ) {
    this.transactionTemplate = transactionTemplate;
    this.orderJpaRepository = orderJpaRepository;
    this.ticketService = ticketService;
    this.paymentService = paymentService;
    this.notificationService = notificationService;

    org.springframework.cache.Cache springCache = Objects.requireNonNull(
        cacheManager.getCache("limitOfSell"),
        "Cache 'limitOfSell' not found"
    );
    this.cacheOfLimitOfSell = (Cache<UUID, Long>) springCache.getNativeCache();
  }

  private long calculateLimitOfSell(UUID ticketId, long limitBase) {
    return limitBase - orderJpaRepository.countByTicketIdAndStatusIn(
        ticketId,
        List.of(OrderStatusEnum.CONFIRMED, OrderStatusEnum.PENDING)
    );
  }

  private boolean decrementLimitOfSell(UUID ticketId, long limitBase) {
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

  private void incrementLimitOfSell(UUID ticketId, long limitBase) {
    Long newLimit = cacheOfLimitOfSell.asMap().compute(
        ticketId,
        (key, currentVal) -> {
          long baseLimit = (currentVal != null) ? currentVal : calculateLimitOfSell(ticketId, limitBase);
          return baseLimit + 1;
        }
    );
  }

  public OrderModel findByIdOrOrderNotFoundException(UUID id) {
    return orderJpaRepository.findById(id).orElseThrow(
        OrderNotFoundException::new
    );
  }


  public OrderSellResponseDto sell(OrderSellDto orderSellDto) {
    TicketModel ticket = ticketService.findByIdOrTicketNotFoundException(orderSellDto.ticketId());

    if (!decrementLimitOfSell(ticket.getId(), ticket.getQuantity())) {
      if (ticket.getStatus() == TicketStatusEnum.AVAILABLE)
        ticketService.changeStatus(ticket.getId(), TicketStatusEnum.SOLD_OUT);
      throw new TicketSoldOut();
    }

    OrderModel orderModelUpdated = transactionTemplate.execute(
        status -> {
          OrderModel orderModel = OrderModel.create(
              orderSellDto.ticketId(),
              orderSellDto.idempotencyKey(),
              orderSellDto.cpfHolder(),
              orderSellDto.email(),
              ticket.getPrice()
          );

          orderJpaRepository.save(orderModel);

          return orderModel;
        }
    );

    QrCodeDto qrCodeDto = paymentService.processPayment(
        new ProcessPaymentDto(
            orderSellDto.paymentType(),
            orderModelUpdated.getId().toString(),
            orderModelUpdated.getTicketValue(),
            orderModelUpdated.getIdempotencyKey(),
            orderSellDto.email(),
            orderSellDto.token(),
            orderSellDto.paymentMethodId(),
            orderSellDto.installments()
        )
    );

    logger.info("Create order with id={} and status={}.", orderModelUpdated.getId(), orderModelUpdated.getStatus().getValue());
    return new OrderSellResponseDto(orderModelUpdated.getId(), qrCodeDto);
  }

  public void confirmSale(UUID id) {
    OrderModel orderModelUpdated = transactionTemplate.execute(
        status -> {
          OrderModel orderModel = findByIdOrOrderNotFoundException(id);

          orderModel.confirm();

          return  orderJpaRepository.save(orderModel);
        }
    );

    notificationService.sendToEmail(
        "Confirm sell",
        "Sold Ticket with id of order=" + id + " has been confirmed",
        orderModelUpdated.getEmailHolder()
    );
    logger.info("Update order with id={}. status={}.", id, orderModelUpdated.getStatus().getValue());
  }

  public void cancelled(UUID id) {
    OrderModel orderModel = findByIdOrOrderNotFoundException(id);
    TicketModel ticket = ticketService.findByIdOrTicketNotFoundException(orderModel.getTicketId());

    incrementLimitOfSell(orderModel.getTicketId(), ticket.getQuantity());
    if (ticket.getStatus() == TicketStatusEnum.SOLD_OUT)
      ticketService.changeStatus(ticket.getId(), TicketStatusEnum.AVAILABLE);

    OrderModel orderModelUpdated = transactionTemplate.execute(
        status -> {
          orderModel.cancel();

          return orderJpaRepository.save(orderModel);
        }
    );

    notificationService.sendToEmail(
        "Cancel sell",
        "Cancel sell of Ticket with id=" +
            orderModelUpdated.getTicketId() +
            "and with id of order=" +
            orderModelUpdated.getId(),
        orderModelUpdated.getEmailHolder()
    );
    logger.info("Update order with id={}. status={}.", id, orderModelUpdated.getStatus().getValue());
  }

  public void actionRequired(UUID id) {
    OrderModel orderModel = findByIdOrOrderNotFoundException(id);

    notificationService.sendToEmail(
        "Required action",
        "Sell of Ticket pending, with id of order=" + orderModel.getId(),
        orderModel.getEmailHolder()
    );
    logger.info("Order with id: {} is required action", id);
  }

  public void refund(UUID id) {
     OrderModel orderModelUpdated = transactionTemplate.execute(
        status -> {
          OrderModel orderModel = findByIdOrOrderNotFoundException(id);
          TicketModel ticket = ticketService.findByIdOrTicketNotFoundException(orderModel.getTicketId());
          orderModel.refund(ticket.getDate());

          if (ticket.getStatus() == TicketStatusEnum.SOLD_OUT)
            ticketService.changeStatus(orderModel.getTicketId(), TicketStatusEnum.AVAILABLE);

          return orderJpaRepository.save(orderModel);
        }
    );

//    Add call to the payment system
    notificationService.sendToEmail(
        "Required action",
        "Sell of Ticket pending, with id of order=" + orderModelUpdated.getId(),
        orderModelUpdated.getEmailHolder()
    );
    logger.info("Update order with id={}. status={}", id, orderModelUpdated.getStatus().getValue());
  }
}
