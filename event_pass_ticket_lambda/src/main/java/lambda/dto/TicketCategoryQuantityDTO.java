package lambda.dto;

import java.util.UUID;

public record TicketCategoryQuantityDTO(
        UUID ticketCategoryUuid,
        String ticketCategoryName,
        Integer quantity
) {
}
