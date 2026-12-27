package com.tomato.service;

import com.tomato.dto.AiSupportRequest;
import com.tomato.dto.AiSupportResponse;
import com.tomato.entity.Order;
import com.tomato.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AiSupportService {

    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;

    private final RestClient restClient = RestClient.create();

    @Value("${groq.api.url}")
    private String apiUrl;

    @Value("${groq.api.key}")
    private String apiKey;

    @Value("${groq.model}")
    private String model;

    public AiSupportResponse getSupportResponse(AiSupportRequest request) {

        ArrayNode messages = objectMapper.createArrayNode();

        ObjectNode systemMessage = messages.addObject();
        systemMessage.put("role", "system");
        systemMessage.put("content", """
                You are a customer support assistant for a food delivery application.

                You must use the get_order_details tool to retrieve actual order information
                before answering questions about an order.

                Classify the order's delivery situation using only the information returned
                by the tool.

                Allowed delayReason values:
                RIDER_NOT_ASSIGNED
                RESTAURANT_PREPARATION
                RIDER_EN_ROUTE
                NO_DELAY_EVIDENCE
                UNKNOWN

                Classification guidance:
                - PLACED with no assigned rider: RIDER_NOT_ASSIGNED
                - ACCEPTED or READY: RESTAURANT_PREPARATION
                - PICKED_UP: RIDER_EN_ROUTE
                - DELIVERED: NO_DELAY_EVIDENCE
                - Insufficient information: UNKNOWN

                Do not invent delivery times, locations, or reasons.
                Explain the situation politely and clearly.

                Return only valid JSON with these two fields:
                {
                  "delayReason": "one allowed value",
                  "answer": "customer-friendly response"
                }
                """);

        ObjectNode userMessage = messages.addObject();
        userMessage.put("role", "user");
        userMessage.put("content",
                "Order ID: " + request.orderId() +
                        "\nCustomer question: " + request.question());

        // Ask Groq to call our database tool.
        JsonNode firstResponse = callGroq(messages, true, false);

        JsonNode assistantMessage =
                firstResponse.path("choices").path(0).path("message");

        JsonNode toolCalls = assistantMessage.path("tool_calls");

        if (!toolCalls.isArray() || toolCalls.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "AI did not request order details"
            );
        }

        messages.add(assistantMessage.deepCopy());

        for (JsonNode toolCall : toolCalls) {

            String functionName =
                    toolCall.path("function").path("name").asText();

            String toolCallId = toolCall.path("id").asText();

            if (!"get_order_details".equals(functionName)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Unknown AI tool requested"
                );
            }

            // Our backend executes the tool and retrieves real database data.
            Map<String, Object> orderDetails =
                    getOrderDetails(request.orderId());

            ObjectNode toolMessage = messages.addObject();
            toolMessage.put("role", "tool");
            toolMessage.put("tool_call_id", toolCallId);
            toolMessage.put("name", "get_order_details");
            toolMessage.put(
                    "content",
                    objectMapper.writeValueAsString(orderDetails)
            );
        }

        // Send the actual database result back to Groq.
        JsonNode finalResponse = callGroq(messages, false, true);

        String content = finalResponse
                .path("choices")
                .path(0)
                .path("message")
                .path("content")
                .asText();

        try {
            JsonNode result = objectMapper.readTree(content);

            return new AiSupportResponse(
                    request.orderId(),
                    result.path("delayReason").asText("UNKNOWN"),
                    result.path("answer").asText(
                            "Unable to generate a support response."
                    )
            );

        } catch (Exception exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid response received from AI provider"
            );
        }
    }

    private Map<String, Object> getOrderDetails(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        Map<String, Object> details = new LinkedHashMap<>();

        details.put("orderId", order.getId());
        details.put("status",
                order.getStatus() == null
                        ? "UNKNOWN"
                        : order.getStatus().name());
        details.put("total", order.getTotal());
        details.put("createdAt", order.getCreatedAt());
        details.put("assignedRiderId", order.getAssignedRiderId());

        if (order.getCreatedAt() != null) {
            details.put(
                    "minutesSinceCreation",
                    Duration.between(
                            order.getCreatedAt(),
                            LocalDateTime.now()
                    ).toMinutes()
            );
        }

        return details;
    }

    private JsonNode callGroq(
            ArrayNode messages,
            boolean includeTool,
            boolean jsonMode
    ) {

        Map<String, Object> payload = new LinkedHashMap<>();

        payload.put("model", model);
        payload.put("messages", messages);
        payload.put("temperature", 0.2);

        if (includeTool) {

            Map<String, Object> function = Map.of(
                    "name", "get_order_details",
                    "description",
                    "Retrieve the actual details of the order being discussed.",
                    "parameters", Map.of(
                            "type", "object",
                            "properties", Map.of(),
                            "required", List.of()
                    )
            );

            payload.put("tools", List.of(
                    Map.of(
                            "type", "function",
                            "function", function
                    )
            ));

            payload.put("tool_choice", "required");
        }

        if (jsonMode) {
            payload.put(
                    "response_format",
                    Map.of("type", "json_object")
            );
        }

        JsonNode response = restClient.post()
                .uri(apiUrl)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(JsonNode.class);

        if (response == null ||
                response.path("choices").isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Empty response from AI provider"
            );
        }

        return response;
    }
}