package com.seb.eventpass.orders.services;

import com.seb.eventpass.orders.dto.rest.TicketCreationEventDTO;
import com.seb.eventpass.orders.models.Order;
import com.seb.eventpass.orders.models.OrderStatus;
import com.seb.eventpass.orders.models.TicketOrder;
import com.seb.eventpass.orders.repositories.OrderRepository;
import com.seb.eventpass.orders.repositories.TicketOrderRepository;
import com.seb.eventpass.orders.rest.EventClient;
import com.seb.eventpass.orders.services.order.OrderServiceImpl;
import com.seb.eventpass.orders.sqs.SqsTicketPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceImplTest {
    @Mock
    private EventClient eventWebClient;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private TicketOrderRepository ticketOrderRepository;
    @Mock
    private SqsTicketPublisher sqsTicketPublisher;

    @InjectMocks
    private OrderServiceImpl orderService;

    @Test
    void approveOrder_shouldDiscountCapacityPublishSqsAndApproveOrder() {
        UUID orderUuid = UUID.randomUUID();
        UUID paymentUuid = UUID.randomUUID();
        UUID categoryUuid = UUID.randomUUID();

        Order order = Order.builder()
                .orderStatus(OrderStatus.ACCEPTED)
                .ticketsOrdered(2)
                .totalAmount(new BigDecimal("20000"))
                .eventUuid(UUID.randomUUID())
                .userUuid(UUID.randomUUID())
                .build();
        order.setId(1L);
        order.setUuid(orderUuid);

        TicketOrder ticketOrder = TicketOrder.builder()
                .ticketCategoryUuid(categoryUuid)
                .ticketCategoryName("VIP")
                .ticketQuantity(2)
                .ticketPrice(new BigDecimal("10000"))
                .build();
        ticketOrder.setUuid(UUID.randomUUID());

        when(orderRepository.findByUuid(orderUuid)).thenReturn(Mono.just(order));
        when(ticketOrderRepository.findByOrderId(1L)).thenReturn(Flux.just(ticketOrder));
        when(eventWebClient.discountTicketCapacity(categoryUuid, 2)).thenReturn(Mono.empty());
        when(sqsTicketPublisher.publishTicketCreation(any(TicketCreationEventDTO.class))).thenReturn(Mono.empty());
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(orderService.approveOrder(orderUuid, paymentUuid))
                .assertNext(dto -> {
                    assertEquals(orderUuid, dto.orderId());
                    assertEquals(OrderStatus.APPROVED, order.getOrderStatus());
                })
                .verifyComplete();

        verify(sqsTicketPublisher, times(1)).publishTicketCreation(any(TicketCreationEventDTO.class));
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    void approveOrder_whenConflict_shouldRejectOrderAndNotPublishSqs() {
        UUID orderUuid = UUID.randomUUID();
        UUID paymentUuid = UUID.randomUUID();
        UUID categoryUuid = UUID.randomUUID();

        Order order = Order.builder()
                .orderStatus(OrderStatus.ACCEPTED)
                .ticketsOrdered(5)
                .totalAmount(new BigDecimal("50000"))
                .eventUuid(UUID.randomUUID())
                .userUuid(UUID.randomUUID())
                .build();
        order.setId(2L);
        order.setUuid(orderUuid);

        TicketOrder ticketOrder = TicketOrder.builder()
                .ticketCategoryUuid(categoryUuid)
                .ticketCategoryName("PLATEA")
                .ticketQuantity(5)
                .ticketPrice(new BigDecimal("10000"))
                .build();

        WebClientResponseException conflictEx = WebClientResponseException.create(
                HttpStatus.CONFLICT.value(), "Conflict", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);

        when(orderRepository.findByUuid(orderUuid)).thenReturn(Mono.just(order));
        when(ticketOrderRepository.findByOrderId(2L)).thenReturn(Flux.just(ticketOrder));
        when(eventWebClient.discountTicketCapacity(categoryUuid, 5)).thenReturn(Mono.error(conflictEx));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(orderService.approveOrder(orderUuid, paymentUuid))
                .expectErrorMatches(err -> err instanceof ResponseStatusException ex
                        && ex.getStatusCode() == HttpStatus.CONFLICT)
                .verify();

        assertEquals(OrderStatus.REJECTED, order.getOrderStatus());
        verify(sqsTicketPublisher, never()).publishTicketCreation(any());
        verify(orderRepository, times(1)).save(order);
    }
}
