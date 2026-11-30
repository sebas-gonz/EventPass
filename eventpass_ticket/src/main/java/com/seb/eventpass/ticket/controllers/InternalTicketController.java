package com.seb.eventpass.ticket.controllers;

import com.seb.eventpass.ticket.dto.request.CreateTicketDTO;
import com.seb.eventpass.ticket.dto.response.TicketDTO;
import com.seb.eventpass.ticket.services.TicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/internal/ticket")
@RequiredArgsConstructor
public class InternalTicketController {
    private final TicketService ticketService;

    @Value("${internal.api-key:eventpass-internal-secret-2026}")
    private String internalApiKey;

    @PostMapping("/saveall")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<List<TicketDTO>> saveAll(
            @RequestHeader(value = "X-Internal-Secret", required = false) String apiKey,
            @Valid @RequestBody List<CreateTicketDTO> createTicketDTO) {
        if (!internalApiKey.equals(apiKey)) {
            return Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid internal secret"));
        }
        return ticketService.createTickets(createTicketDTO).collectList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public Mono<TicketDTO> createTicket(@Valid @RequestBody Mono<CreateTicketDTO> createTicketDTO) {
        return createTicketDTO.flatMap(ticketService::createTicket);
    }
}
