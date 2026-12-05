package dev.cruzs.gustavo.FlashSale.order.models;

import dev.cruzs.gustavo.FlashSale.order.enums.OrderStatusEnum;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.validator.constraints.br.CPF;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(
    name = "tb_order",
    indexes = {
        @Index(name = "idx_ticketId_and_status", columnList = "ticket_id, status")
    }
)
public class OrderModel implements Persistable<UUID> {
  @Id
  private UUID id;

  @Column(name = "ticket_id",  nullable = false)
  private UUID ticketId;

  @Column(name = "idempotency_key", unique = true, nullable = false)
  private String idempotencyKey;

  @CPF
  @Column(name = "cpf_holder",  nullable = false)
  private String cpfHolder;

  @Email(message = "Email invalid")
  @Column(name = "email_holder", nullable = false)
  private String emailHolder;

  @Column(name = "ticket_value",  nullable = false)
  private BigDecimal ticketValue;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private OrderStatusEnum status;

  @Version
  private Long version;

  @CreationTimestamp
  @Column(nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(nullable = false)
  private Instant updatedAt;

  @Transient
  private boolean isNew = true;

  @Override
  public boolean isNew() {
    return isNew;
  }

  @PostPersist
  @PostLoad
  void markNotNew() {
    this.isNew = false;
  }

  public static OrderModel create(
      UUID ticketId, String idempotencyKey, String cpfHolder, String emailHolder, BigDecimal ticketValue
  ) {
    return new OrderModel(
        UUID.randomUUID(),
        ticketId,
        idempotencyKey,
        cpfHolder,
        emailHolder,
        ticketValue,
        OrderStatusEnum.PENDING,
        null,
        null,
        null,
        true
    );
  }

  public void confirm() {
    if (status != OrderStatusEnum.PENDING) throw new IllegalArgumentException("Status must be PENDING.");

    status = OrderStatusEnum.CONFIRMED;
  }

  public void cancel() {
    if (status != OrderStatusEnum.PENDING) throw new IllegalArgumentException("Status must be PENDING.");

    status = OrderStatusEnum.CANCELLED;
  }

  public void refund(Instant dataOfEvent) {
    if (status != OrderStatusEnum.CONFIRMED) throw new IllegalArgumentException("Status must be CONFIRMED.");

    Instant now = Instant.now();

    if (now.compareTo(dataOfEvent) >= 0)
      throw new IllegalArgumentException("Event dataOfEvent has already passed, or is today.");

    if (now.isAfter(updatedAt.plus(Duration.ofDays(7))))
      throw new IllegalArgumentException("Deadline 7 day expired.");

    if (createdAt.isAfter(dataOfEvent.minus(Duration.ofHours(48))))
      throw new IllegalArgumentException("Deadline 48 hours expired.");

    status = OrderStatusEnum.REFUND;
  }
}
