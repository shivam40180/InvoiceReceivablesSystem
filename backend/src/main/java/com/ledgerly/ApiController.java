
package com.ledgerly;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {
    "http://localhost:5500",
    "http://127.0.0.1:5500",
    "http://localhost:3000",
    "http://localhost:5173",
    "http://127.0.0.1:5173"
})
public class ApiController {

    private final InvoiceService service;
    private final CustomerRepository customers;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final AiService ai;

    public ApiController(
            InvoiceService service,
            CustomerRepository customers,
            InvoiceRepository invoices,
            PaymentRepository payments,
            AiService ai) {
        this.service = service;
        this.customers = customers;
        this.invoices = invoices;
        this.payments = payments;
        this.ai = ai;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
            "status", "ok",
            "service", "ledgerly-invoice-api"
        );
    }

    @GetMapping("/dashboard")
    public InvoiceService.DashboardSummary dashboard() {
        return service.dashboard();
    }

    @GetMapping("/customers")
    public List<Customer> customers() {
        return customers.findAll();
    }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    public Customer createCustomer(
            @Valid @RequestBody Customer customer) {
        return service.createCustomer(customer);
    }

    @GetMapping("/invoices")
    public List<Invoice> invoices() {
        return service.allInvoices();
    }

    @GetMapping("/invoices/{id}")
    public Invoice invoice(@PathVariable Long id) {
        return service.getInvoice(id);
    }

    public record InvoiceRequest(
        @Valid Invoice invoice,
        Long customerId
    ) {}

    @PostMapping("/invoices")
    @ResponseStatus(HttpStatus.CREATED)
    public Invoice createInvoice(
            @Valid @RequestBody InvoiceRequest req) {
        return service.createInvoice(
            req.invoice(),
            req.customerId()
        );
    }

    @PostMapping("/invoices/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public Payment recordPayment(
            @PathVariable Long id,
            @Valid @RequestBody Payment payment) {
        return service.recordPayment(id, payment);
    }

    @GetMapping("/invoices/{id}/payments")
    public List<Payment> invoicePayments(@PathVariable Long id) {
        return payments.findByInvoiceIdOrderByPaymentDateDesc(id);
    }

    @GetMapping("/receivables/aging")
    public Map<String, Object> aging() {
        List<Invoice> open = service.allInvoices()
            .stream()
            .filter(i -> i.getBalance().signum() > 0)
            .toList();

        var today = java.time.LocalDate.now();

        var current = open.stream()
            .filter(i -> !i.getDueDate().isBefore(today))
            .toList();

        var overdue15 = open.stream()
            .filter(i -> i.getDueDate().isBefore(today)
                && !i.getDueDate().isBefore(today.minusDays(15)))
            .toList();

        var overdue30 = open.stream()
            .filter(i -> i.getDueDate().isBefore(today.minusDays(15))
                && !i.getDueDate().isBefore(today.minusDays(30)))
            .toList();

        var overdueOlder = open.stream()
            .filter(i -> i.getDueDate().isBefore(today.minusDays(30)))
            .toList();

        return Map.of(
            "current", current,
            "days1To15", overdue15,
            "days16To30", overdue30,
            "over30Days", overdueOlder
        );
    }

    public record AiBriefRequest(
        com.fasterxml.jackson.databind.JsonNode invoices
    ) {}

    public record AiReminderRequest(
        com.fasterxml.jackson.databind.JsonNode invoice
    ) {}

    public record AiAskRequest(
        com.fasterxml.jackson.databind.JsonNode invoices,
        String question
    ) {}

    public record AiResponse(
        String answer,
        String provider
    ) {}

    @PostMapping("/ai/collection-brief")
    public AiResponse aiBrief(@RequestBody AiBriefRequest req) {
        return new AiResponse(
            ai.collectionBrief(req.invoices()),
            "Gemini"
        );
    }

    @PostMapping("/ai/reminder")
    public AiResponse aiReminder(@RequestBody AiReminderRequest req) {
        return new AiResponse(
            ai.reminder(req.invoice()),
            "Gemini"
        );
    }

    @PostMapping("/ai/ask")
    public AiResponse aiAsk(@RequestBody AiAskRequest req) {
        return new AiResponse(
            ai.ask(req.invoices(), req.question()),
            "Gemini"
        );
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> aiError(
            ResponseStatusException ex) {
        String message = ex.getReason() == null
            ? "Request failed."
            : ex.getReason();

        return ResponseEntity
            .status(ex.getStatusCode())
            .body(Map.of(
                "error", message,
                "message", message
            ));
    }

    @ExceptionHandler(InvoiceService.NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> notFound(RuntimeException ex) {
        return Map.of("error", ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(RuntimeException ex) {
        return Map.of("error", ex.getMessage());
    }
}
