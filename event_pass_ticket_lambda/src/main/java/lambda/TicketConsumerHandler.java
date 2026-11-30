package lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lambda.dto.CreateTicketDTO;
import lambda.dto.TicketCreationEventDTO;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

public class TicketConsumerHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
        var logger = context.getLogger();
        String ticketServiceUrl = System.getenv("TICKET_SERVICE_URL");
        String internalApiKey = System.getenv().getOrDefault("INTERNAL_API_KEY", "eventpass-internal-secret-2026");

        List<SQSBatchResponse.BatchItemFailure> failures = new ArrayList<>();

        for (SQSEvent.SQSMessage message : event.getRecords()) {
            try {
                logger.log("Procesando mensaje SQS: " + message.getMessageId() + "\n");

                TicketCreationEventDTO ticketEvent = OBJECT_MAPPER.readValue(
                        message.getBody(),
                        TicketCreationEventDTO.class
                );

                List<CreateTicketDTO> ticketsToCreate = ticketEvent.tickets().stream()
                        .flatMap(item -> IntStream.range(0, item.quantity()).mapToObj(i ->
                                new CreateTicketDTO(
                                        ticketEvent.paymentUuid(),
                                        ticketEvent.userUuid(),
                                        ticketEvent.orderUuid(),
                                        ticketEvent.eventUuid(),
                                        item.ticketCategoryUuid(),
                                        item.ticketCategoryName()
                                )
                        ))
                        .toList();

                String jsonBody = OBJECT_MAPPER.writeValueAsString(ticketsToCreate);

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(ticketServiceUrl + "/internal/ticket/saveall"))
                        .header("Content-Type", "application/json")
                        .header("X-Internal-Secret", internalApiKey)
                        .timeout(Duration.ofSeconds(20))
                        .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                        .build();

                HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    logger.log("Error al invocar eventpass_ticket. Status=" + response.statusCode()
                            + " Body=" + response.body() + "\n");
                    failures.add(SQSBatchResponse.BatchItemFailure.builder()
                            .withItemIdentifier(message.getMessageId())
                            .build());
                } else {
                    logger.log("Tickets creados exitosamente para orden " + ticketEvent.orderUuid()
                            + ". Cantidad=" + ticketsToCreate.size() + "\n");
                }
            } catch (Exception e) {
                logger.log("Excepción procesando mensaje " + message.getMessageId() + ": " + e.getMessage() + "\n");
                failures.add(SQSBatchResponse.BatchItemFailure.builder()
                        .withItemIdentifier(message.getMessageId())
                        .build());
            }
        }

        return SQSBatchResponse.builder()
                .withBatchItemFailures(failures)
                .build();
    }
}
