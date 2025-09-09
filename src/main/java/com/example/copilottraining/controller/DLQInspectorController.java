package com.example.copilottraining.controller;

import com.azure.messaging.servicebus.*;
import com.azure.messaging.servicebus.models.SubQueue;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/dlq")
@RequiredArgsConstructor
public class DLQInspectorController {
    @Value("${spring.azure.servicebus.connection-string}")
    private String connectionString;
    @Value("${spring.azure.servicebus.queue-name}")
    private String queueName;

    // List dead-letter messages
    @GetMapping("/messages")
    public List<Map<String, Object>> listDeadLetterMessages() {
        List<Map<String, Object>> messages = new ArrayList<>();
    try (ServiceBusReceiverClient receiver = new ServiceBusClientBuilder()
        .connectionString(connectionString)
        .receiver()
        .queueName(queueName)
        .subQueue(SubQueue.DEAD_LETTER_QUEUE)
        .buildClient()) {
            receiver.receiveMessages(50).forEach(msg -> {
                Map<String, Object> m = new HashMap<>();
                m.put("messageId", msg.getMessageId());
                m.put("subject", msg.getSubject());
                m.put("body", msg.getBody().toString());
                m.put("enqueuedTime", msg.getEnqueuedTime());
                messages.add(m);
            });
        }
        return messages;
    }

    // Requeue by messageId
    @PostMapping("/requeue/{messageId}")
    public ResponseEntity<?> requeueMessage(@PathVariable String messageId) {
    try (ServiceBusReceiverClient receiver = new ServiceBusClientBuilder()
        .connectionString(connectionString)
        .receiver()
        .queueName(queueName)
        .subQueue(SubQueue.DEAD_LETTER_QUEUE)
        .buildClient();
         ServiceBusSenderClient sender = new ServiceBusClientBuilder()
        .connectionString(connectionString)
        .sender()
        .queueName(queueName)
        .buildClient()) {
            Iterable<ServiceBusReceivedMessage> msgs = receiver.receiveMessages(50);
            for (ServiceBusReceivedMessage msg : msgs) {
                if (msg.getMessageId().equals(messageId)) {
                    sender.sendMessage(new ServiceBusMessage(msg.getBody()).setSubject(msg.getSubject()));
                    receiver.complete(msg);
                    return ResponseEntity.ok().build();
                }
            }
            return ResponseEntity.notFound().build();
        }
    }
}
