package dev.cruzs.gustavo.FlashSale.ticket.services;

import dev.cruzs.gustavo.FlashSale.ticket.enums.TicketStatusEnum;
import dev.cruzs.gustavo.FlashSale.ticket.exceptions.TicketNotFoundException;
import dev.cruzs.gustavo.FlashSale.ticket.models.TicketModel;
import dev.cruzs.gustavo.FlashSale.ticket.repositories.TicketJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class TicketService {
  private final Logger logger = LoggerFactory.getLogger(TicketService.class);

  private final TicketJpaRepository ticketJpaRepository;

  public TicketService(TicketJpaRepository ticketJpaRepository) {
    this.ticketJpaRepository = ticketJpaRepository;
  }

  @Cacheable(value = "allTickets")
  public List<TicketModel> findAll() {
    logger.info("Find all tickets");

    return ticketJpaRepository.findAllByStatus(TicketStatusEnum.AVAILABLE, Limit.of(10));
  }

  @Cacheable(key = "#id", value = "tickets")
  @Transactional(readOnly = true)
  public TicketModel findByIdOrTicketNotFoundException(UUID id) {
    logger.info("Find a ticket by id={}", id);

    return ticketJpaRepository.findById(id).orElseThrow(
        TicketNotFoundException::new
    );
  }

  @Caching(evict = {
      @CacheEvict(value = "tickets", key = "#id"),
      @CacheEvict(value = "allTickets", allEntries = true)
  })
  @Transactional
  public void changeStatus(UUID id, TicketStatusEnum ticketStatusEnum) {
    TicketModel ticketModel = findByIdOrTicketNotFoundException(id);

    ticketModel.changeStatus(ticketStatusEnum);
    ticketJpaRepository.save(ticketModel);

    logger.info("Ticket with id={} updated for status={}", id, ticketStatusEnum);
  }
}
