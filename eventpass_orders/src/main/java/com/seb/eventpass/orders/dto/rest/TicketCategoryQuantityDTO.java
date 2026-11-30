package com.seb.eventpass.orders.dto.rest;

import java.util.UUID;

public record TicketCategoryQuantityDTO(UUID ticketCategoryUuid,
                                        String ticketCategoryName,
                                        Integer quantity) {
}
