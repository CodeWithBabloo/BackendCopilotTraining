package com.example.copilottraining.service;

import com.azure.messaging.servicebus.*;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Service
@ConditionalOnProperty(name = "azure.servicebus.consumer.enabled", havingValue = "true", matchIfMissing = true)
@Slf4j
public class ServiceBusConsumer {
    @Value("${spring.azure.servicebus.connection-string}")
    private String connectionString;
    @Value("${spring.azure.servicebus.queue-name}")
    private String queueName;

    private ServiceBusProcessorClient processorClient;
    private static final int MAX_RETRIES = 5;

    @PostConstruct
    public void start() {
    processorClient = new ServiceBusClientBuilder()
        .connectionString(connectionString)
        .processor()
        .queueName(queueName)
        .processMessage(this::processMessage)
        .processError(context -> log.error("Service Bus error", context.getException()))
        .buildProcessorClient();
        processorClient.start();
    }

    @PreDestroy
    public void stop() {
        if (processorClient != null) processorClient.close();
    }

    private void processMessage(ServiceBusReceivedMessageContext context) {
        ServiceBusReceivedMessage message = context.getMessage();
    long deliveryCount = message.getDeliveryCount();
        try {
            // TODO: handle message by subject and payload
            log.info("Received message: subject={}, body={}", message.getSubject(), message.getBody().toString());
            // Simulate processing logic here
            context.complete();
        } catch (Exception e) {
            log.error("Processing failed, deliveryCount={}", deliveryCount, e);
            if (deliveryCount >= MAX_RETRIES) {
                context.deadLetter();
            } else {
                context.abandon();
            }
        }
    }
}
