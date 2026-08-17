package com.flashsale.analytics.service;

import com.flashsale.analytics.dto.SupplierAlert;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SupplierAlertService {
    private static final Logger log = LoggerFactory.getLogger(SupplierAlertService.class);
    private final ChatClient chatClient;
    @Value("${spring.ai.openai.api-key}")
    private String apiKey;
    public SupplierAlertService(ChatClient chatClient){
        this.chatClient=chatClient;
    }
    public SupplierAlert generateSupplierAlert(Long productId,int currentStock,double ordersPerSec){
        log.warn("🚨 [CRITICAL STOCK ALERT] Product ID: {} reached low stock limit! Current stock: {}", productId, currentStock);
        String prompt = String.format("""
            SYSTEM INSTRUCTION: You are an Automated Inventory Supply Chain AI Agent.
            
            PRODUCT CONTEXT:
            - Product ID: %d
            - Remaining Stock: %d units
            - Current Sales Velocity: %.2f orders/second
            
            Task:
            1. Determine urgency level (CRITICAL, HIGH, MEDIUM).
            2. Recommend an immediate reorder quantity based on velocity.
            3. Write a concise, professional message to send to the supplier.
            
            Return a brief response outlining Urgency, Recommended Reorder Quantity, and Supplier Message.
            """, productId, currentStock, ordersPerSec);
        String aiMessage;
        if ("mock-key-for-development".equals(apiKey)) {
            aiMessage = String.format(
                    "[AUTOMATED AI ALERT] Product %d stock is critical (%d remaining). Velocity is %.2f orders/sec. Recommended reorder: 500 units.",
                    productId, currentStock, ordersPerSec
            );
        } else {
            aiMessage = chatClient.call(prompt);
        }
        SupplierAlert alert = new SupplierAlert(
                String.valueOf(productId),
                currentStock,
                ordersPerSec,
                currentStock < 20 ? "CRITICAL" : "HIGH",
                "500 units",
                aiMessage
        );
        log.info("🤖 [Spring AI] Supplier Alert Generated:\n{}", alert.generatedAlertMessage());
        return alert;
    }
}
