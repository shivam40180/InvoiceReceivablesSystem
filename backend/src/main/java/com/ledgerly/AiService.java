
package com.ledgerly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class AiService {
    private final ObjectMapper mapper;
    private final String apiKey;
    private final String model;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    public AiService(
            ObjectMapper mapper,
            @Value("${GEMINI_API_KEY:}") String apiKey,
            @Value("${GEMINI_MODEL:gemini-3.8-flash}") String model) {
        this.mapper = mapper;
        this.apiKey = apiKey;
        this.model = model;
    }

    public String collectionBrief(JsonNode invoices) {
        String prompt = "Create a concise collection brief for this invoice register:\n"
                + safeJson(invoices);
        return complete(
                "Analyze only supplied invoice facts. Identify collection priorities, respectful next actions and caveats. Use INR.",
                prompt,
                () -> localBrief(invoices));
    }

    public String reminder(JsonNode invoice) {
        return complete(
                "Write a polite professional invoice reminder email using only supplied facts. Use INR.",
                "Draft a payment reminder for this invoice:\n" + safeJson(invoice),
                () -> localReminder(invoice));
    }

    public String ask(JsonNode invoices, String question) {
        if (question == null || question.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Please enter a question.");
        }
        if (question.length() > 1000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question must be 1000 characters or fewer.");
        }

        return complete(
                "Answer using only supplied invoice data. If unavailable, say so. Use INR.",
                "Invoice register:\n" + safeJson(invoices)
                        + "\nUser question: " + question,
                () -> localAnswer(invoices, question));
    }

    private String complete(String system, String user,
                            java.util.function.Supplier<String> fallback) {
        if (apiKey == null || apiKey.isBlank()) {
            return fallback.get();
        }

        try {
            ObjectNode body = mapper.createObjectNode();

            body.putObject("systemInstruction")
                    .putArray("parts")
                    .addObject().put("text", system);

            ArrayNode contents = body.putArray("contents");
            contents.addObject().put("role", "user")
                    .putArray("parts").addObject().put("text", user);

            body.putObject("generationConfig").put("temperature", 0.3);

            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + model + ":generateContent";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(20))
                    .header("x-goog-api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = client.send(
                    request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode json = mapper.readTree(response.body());
                StringBuilder result = new StringBuilder();

                for (JsonNode part : json.path("candidates").path(0)
                        .path("content").path("parts")) {
                    if (part.has("text")) {
                        result.append(part.path("text").asText());
                    }
                }

                if (!result.toString().isBlank()) {
                    return result.toString().trim();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception ignored) {
            // Use the local fallback if the AI provider is unavailable.
        }

        return fallback.get();
    }

    private String localBrief(JsonNode invoices) {
        List<JsonNode> rows = rows(invoices);
        if (rows.isEmpty()) {
            return "## Collection Brief\n\nNo invoice data was supplied. Add invoices to generate collection priorities.";
        }

        BigDecimal total = BigDecimal.ZERO;
        BigDecimal outstanding = BigDecimal.ZERO;
        List<String> priorities = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (JsonNode row : rows) {
            BigDecimal amount = number(row, "totalAmount", "amount", "total");
            BigDecimal balance = number(row, "balance", "outstandingAmount", "dueAmount");
            total = total.add(amount);
            outstanding = outstanding.add(balance);

            String due = text(row, "dueDate", "due_date");
            String name = text(row, "invoiceNumber", "invoiceNo", "number");
            if (name.isBlank()) name = "Invoice";

            if (balance.signum() > 0) {
                String status = "Outstanding balance: ₹" + balance;
                try {
                    LocalDate date = LocalDate.parse(due);
                    if (date.isBefore(today)) {
                        status += "; overdue by " + java.time.temporal.ChronoUnit.DAYS
                                .between(date, today) + " days";
                    } else {
                        status += "; due on " + date;
                    }
                } catch (Exception ignored) {
                    status += "; check the due date";
                }
                priorities.add("- " + name + ": " + status + ".");
            }
        }

        return "## Collection Brief\n\n"
                + "- Invoices reviewed: " + rows.size() + "\n"
                + "- Total invoice amount (available fields): ₹" + total + "\n"
                + "- Outstanding balance (available fields): ₹" + outstanding
                + "\n\n## Collection Priorities\n"
                + (priorities.isEmpty()
                    ? "No outstanding balances were identified in the supplied fields."
                    : String.join("\n", priorities))
                + "\n\n## Recommended Next Actions\n"
                + "- Verify outstanding balances and due dates.\n"
                + "- Send a polite reminder for overdue invoices.\n"
                + "- Confirm payment status before contacting customers.\n"
                + "\nNote: This is a rule-based summary, not an AI-generated assessment.";
    }

    private String localReminder(JsonNode invoice) {
        String customer = text(invoice, "customerName", "customer", "clientName");
        String number = text(invoice, "invoiceNumber", "invoiceNo", "number");
        String balance = firstText(invoice, "balance", "outstandingAmount", "dueAmount");
        String due = text(invoice, "dueDate", "due_date");

        return "Subject: Payment reminder"
                + (number.isBlank() ? "" : " - " + number)
                + "\n\nDear " + (customer.isBlank() ? "Customer" : customer) + ",\n\n"
                + "I hope you are doing well. This is a polite reminder regarding "
                + (number.isBlank() ? "the outstanding invoice" : "invoice " + number)
                + (balance.isBlank() ? "" : ", with an outstanding balance of ₹" + balance)
                + (due.isBlank() ? "" : " and due date " + due)
                + ".\n\nCould you please confirm the expected payment date? "
                + "If payment has already been made, kindly disregard this reminder "
                + "and share the payment details for our records.\n\n"
                + "Thank you for your time and cooperation.\n\nRegards,\nAccounts Team"
                + "\n\nNote: This is a rule-based draft. Verify the invoice details before sending.";
    }

    private String localAnswer(JsonNode invoices, String question) {
        String q = question.toLowerCase();
        List<JsonNode> rows = rows(invoices);

        if (rows.isEmpty()) {
            return "No invoice data was supplied, so I cannot answer that question.";
        }

        BigDecimal outstanding = BigDecimal.ZERO;
        int overdue = 0;
        LocalDate today = LocalDate.now();

        for (JsonNode row : rows) {
            BigDecimal balance = number(row, "balance", "outstandingAmount", "dueAmount");
            outstanding = outstanding.add(balance);
            String due = text(row, "dueDate", "due_date");
            try {
                if (balance.signum() > 0 && LocalDate.parse(due).isBefore(today)) {
                    overdue++;
                }
            } catch (Exception ignored) {
                // Missing or invalid due date.
            }
        }

        if (q.contains("overdue") || q.contains("late")) {
            return "Based on the supplied invoice data, " + overdue
                    + " invoices with outstanding balances have past due dates. "
                    + "Please verify the dates and payment status.";
        }

        if (q.contains("outstanding") || q.contains("receivable") || q.contains("balance")) {
            return "The total outstanding balance from the available balance fields is ₹"
                    + outstanding + ". This result depends on the supplied invoice data.";
        }

        if (q.contains("how many") || q.contains("count") || q.contains("number of invoices")) {
            return "The supplied data contains " + rows.size() + " invoice records.";
        }

        return "I can provide basic rule-based answers from the supplied invoice data. "
                + "There are " + rows.size() + " invoice records, with total outstanding "
                + "balance ₹" + outstanding + " and " + overdue
                + " overdue invoices. This local fallback cannot interpret every question "
                + "like a generative AI model.";
    }

    private List<JsonNode> rows(JsonNode node) {
        List<JsonNode> result = new ArrayList<>();
        if (node == null || node.isNull()) return result;

        if (node.isArray()) {
            node.forEach(result::add);
        } else if (node.isObject()) {
            if (node.has("invoices") && node.path("invoices").isArray()) {
                node.path("invoices").forEach(result::add);
            } else {
                result.add(node);
            }
        }
        return result;
    }

    private BigDecimal number(JsonNode node, String... fields) {
        for (String field : fields) {
            JsonNode value = node.path(field);
            if (value.isNumber()) return value.decimalValue();
            if (value.isTextual()) {
                try {
                    return new BigDecimal(value.asText().replace(",", "").trim());
                } catch (Exception ignored) {
                    // Try the next possible field name.
                }
            }
        }
        return BigDecimal.ZERO;
    }

    private String text(JsonNode node, String... fields) {
        for (String field : fields) {
            JsonNode value = node.path(field);
            if (!value.isMissingNode() && !value.isNull()) {
                String result = value.asText("").trim();
                if (!result.isBlank()) return result;
            }
        }
        return "";
    }

    private String firstText(JsonNode node, String... fields) {
        for (String field : fields) {
            JsonNode value = node.path(field);
            if (!value.isMissingNode() && !value.isNull()) {
                String result = value.asText("").trim();
                if (!result.isBlank()) return result;
            }
        }
        return "";
    }

    private String safeJson(JsonNode node) {
        try {
            return node == null ? "[]" : mapper.writeValueAsString(node);
        } catch (Exception e) {
            return "[]";
        }
    }
}
