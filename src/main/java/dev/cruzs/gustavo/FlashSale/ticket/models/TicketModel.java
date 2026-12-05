package dev.cruzs.gustavo.FlashSale.ticket.models;

import dev.cruzs.gustavo.FlashSale.ticket.enums.TicketStatusEnum;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Data
@Table(name = "tb_ticket")
public class TicketModel {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private Instant date;

  @Column(nullable = false)
  private String location;

  @Column(nullable = false)
  private String sector;

  @Column(nullable = false)
  private String type;

  @Column(nullable = false)
  private BigDecimal price;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TicketStatusEnum status;

  @Column(nullable = false)
  private int quantity;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  public void changeStatus(TicketStatusEnum ticketStatusEnum) {
    if (ticketStatusEnum == null) throw new IllegalArgumentException("Status cannot be null.");

    if (status == ticketStatusEnum) throw new IllegalArgumentException("Status already updated.");

    status = ticketStatusEnum;
  }
}
