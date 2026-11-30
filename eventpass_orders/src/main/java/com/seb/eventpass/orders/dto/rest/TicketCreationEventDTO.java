package com.seb.eventpass.orders.dto.rest;

import java.util.List;
import java.util.UUID;

public record TicketCreationEventDTO(
        UUID paymentUuid,
        UUID userUuid,
        UUID orderUuid,
        UUID eventUuid,
        List<TicketCategoryQuantityDTO> tickets
) {
}
