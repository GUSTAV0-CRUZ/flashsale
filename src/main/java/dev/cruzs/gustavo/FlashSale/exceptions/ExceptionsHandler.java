package dev.cruzs.gustavo.FlashSale.exceptions;

import dev.cruzs.gustavo.FlashSale.exceptions.dtos.ExceptionsResponseDto;
import dev.cruzs.gustavo.FlashSale.order.exceptions.OrderNotFoundException;
import dev.cruzs.gustavo.FlashSale.order.exceptions.TicketSoldOut;
import dev.cruzs.gustavo.FlashSale.payment.exceptions.MercadoPagoException;
import dev.cruzs.gustavo.FlashSale.ticket.exceptions.TicketNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLIntegrityConstraintViolationException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class ExceptionsHandler {
  private final Logger logger = LoggerFactory.getLogger(ExceptionsHandler.class);

  private void loggerError(ExceptionsResponseDto exceptionsResponseDto) {
    logger.warn(exceptionsResponseDto.toString());
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ExceptionsResponseDto> illegalArgumentException(
      IllegalArgumentException e,
      HttpServletRequest request
  ) {
    var error = new ExceptionsResponseDto(400, e.getMessage(), Instant.now(), request.getRequestURI());

    loggerError(error);
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(NullPointerException.class)
  public ResponseEntity<ExceptionsResponseDto> nullPointerException(
      NullPointerException e,
      HttpServletRequest request
  ) {
    var error = new ExceptionsResponseDto(400, e.getMessage(), Instant.now(), request.getRequestURI());

    loggerError(error);
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(SQLIntegrityConstraintViolationException.class)
  public ResponseEntity<ExceptionsResponseDto> sQLIntegrityConstraintViolationException(
      SQLIntegrityConstraintViolationException e,
      HttpServletRequest request
  ) {
    var error = new ExceptionsResponseDto(409, "Order already processed", Instant.now(), request.getRequestURI());

    loggerError(error);
    return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
  }

  @ExceptionHandler(TicketNotFoundException.class)
  public ResponseEntity<ExceptionsResponseDto> ticketNotFoundException(
      TicketNotFoundException e,
      HttpServletRequest request
  ) {
    var error = new ExceptionsResponseDto(404, e.getMessage(), Instant.now(), request.getRequestURI());

    loggerError(error);
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
  public ResponseEntity<ExceptionsResponseDto> objectOptimisticLockingFailureException(
      ObjectOptimisticLockingFailureException e,
      HttpServletRequest request
  ) {
    var error = new ExceptionsResponseDto(409, e.getMessage(), Instant.now(), request.getRequestURI());

    loggerError(error);
    return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
  }

  @ExceptionHandler(OrderNotFoundException.class)
  public ResponseEntity<ExceptionsResponseDto> orderNotFoundException(
      OrderNotFoundException e,
      HttpServletRequest request
  ) {
    var error = new ExceptionsResponseDto(404, e.getMessage(), Instant.now(), request.getRequestURI());

    loggerError(error);
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  @ExceptionHandler(TicketSoldOut.class)
  public ResponseEntity<ExceptionsResponseDto> ticketSoldOut(
      TicketSoldOut e,
      HttpServletRequest request
  ) {
    var error = new ExceptionsResponseDto(409, e.getMessage(), Instant.now(), request.getRequestURI());

    loggerError(error);
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ExceptionsResponseDto> constraintViolationException(
      ConstraintViolationException e,
      HttpServletRequest request
  ) {
    Map<String, String> errorsMessages = new HashMap<>();
    e.getConstraintViolations().forEach((constraintViolation) -> {
      String propertyPath = constraintViolation.getPropertyPath().toString();
      String fieldName = propertyPath.substring(propertyPath.lastIndexOf('.') + 1);
      String errorMessage = constraintViolation.getMessage();

      errorsMessages.put(fieldName, errorMessage);
    });

    var error = new ExceptionsResponseDto(400, errorsMessages.toString(), Instant.now(), request.getRequestURI());

    loggerError(error);
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  @ExceptionHandler(MercadoPagoException.class)
  public ResponseEntity<ExceptionsResponseDto> mercadoPagoException(
      MercadoPagoException e,
      HttpServletRequest request
  ) {
    var error = new ExceptionsResponseDto(400, e.getMessage(), Instant.now(), request.getRequestURI());

    loggerError(error);
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }
}
