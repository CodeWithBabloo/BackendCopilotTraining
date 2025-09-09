package com.example.copilottraining.service;

import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class MessagingService {
    @Value("${spring.azure.servicebus.connection-string}")
    private String connectionString;
    @Value("${spring.azure.servicebus.queue-name}")
    private String queueName;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private ServiceBusSenderClient senderClient;

    @PostConstruct
    public void init() {
    senderClient = new ServiceBusClientBuilder()
        .connectionString(connectionString)
        .sender()
        .queueName(queueName)
        .buildClient();
    }

    @PreDestroy
    public void cleanup() {
        if (senderClient != null) senderClient.close();
    }

    public void sendUserEvent(String subject, Map<String, Object> payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            senderClient.sendMessage(new com.azure.messaging.servicebus.ServiceBusMessage(json).setSubject(subject));
        } catch (Exception e) {
            throw new RuntimeException("Failed to send message to Service Bus", e);
        }
    }
}
