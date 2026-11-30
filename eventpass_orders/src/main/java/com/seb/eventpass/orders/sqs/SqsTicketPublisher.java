package com.seb.eventpass.orders.sqs;

import com.seb.eventpass.orders.dto.rest.TicketCreationEventDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.thirdparty.jackson.core.JsonProcessingException;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class SqsTicketPublisher {
    private final SqsAsyncClient sqsAsyncClient;
    private final ObjectMapper objectMapper;

    @Value("${aws.sqs.tickets-queue-url}")
    private String queueUrl;

    public Mono<Void> publishTicketCreation(TicketCreationEventDTO event) {
        return Mono.fromCallable(() -> objectMapper.writeValueAsString(event))
                .onErrorMap(JsonProcessingException.class, ex ->
                        new IllegalStateException("Error serializando evento SQS de tickets", ex))
                .flatMap(payload -> {
                    SendMessageRequest request = SendMessageRequest.builder()
                            .queueUrl(queueUrl)
                            .messageBody(payload)
                            .build();
                    return Mono.fromFuture(() -> sqsAsyncClient.sendMessage(request));
                })
                .then();
    }
}
