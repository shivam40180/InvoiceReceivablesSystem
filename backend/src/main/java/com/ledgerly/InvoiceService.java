package com.ledgerly;

import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class InvoiceService {
    private final InvoiceRepository invoices;
    private final CustomerRepository customers;
    private final PaymentRepository payments;
    public InvoiceService(InvoiceRepository invoices, CustomerRepository customers, PaymentRepository payments) {
        this.invoices=invoices; this.customers=customers; this.payments=payments;
    }
    public List<Invoice> allInvoices(){refreshStatuses();return invoices.findAllByOrderByDueDateAsc();}
    public Invoice getInvoice(Long id){return invoices.findById(id).orElseThrow(()->new NotFoundException("Invoice not found: "+id));}
    public Customer createCustomer(Customer c){
        if(customers.existsByEmailIgnoreCase(c.getEmail())) throw new IllegalArgumentException("A customer with this email already exists");
        return customers.save(c);
    }
    public Invoice createInvoice(Invoice invoice, Long customerId){
        Customer customer=customers.findById(customerId).orElseThrow(()->new NotFoundException("Customer not found: "+customerId));
        if(invoice.getDueDate().isBefore(invoice.getIssueDate())) throw new IllegalArgumentException("Due date cannot be before issue date");
        invoice.setCustomer(customer); invoice.setPaidAmount(BigDecimal.ZERO);
        invoice.setInvoiceNumber("INV-"+LocalDate.now().getYear()+"-"+(invoices.count()+1));
        invoice.setStatus(invoice.getDueDate().isBefore(LocalDate.now())?Invoice.InvoiceStatus.OVERDUE:Invoice.InvoiceStatus.PENDING);
        return invoices.save(invoice);
    }
    @Transactional
    public Payment recordPayment(Long invoiceId, Payment payment){
        Invoice invoice=invoices.findById(invoiceId).orElseThrow(()->new NotFoundException("Invoice not found: "+invoiceId));
        if(payment.getAmount()==null||payment.getAmount().signum()<=0)throw new IllegalArgumentException("Payment amount must be positive");
        if(payment.getAmount().compareTo(invoice.getBalance())>0)throw new IllegalArgumentException("Payment exceeds the outstanding balance");
        invoice.setPaidAmount(invoice.getPaidAmount().add(payment.getAmount()));
        invoice.setStatus(invoice.getBalance().signum()==0?Invoice.InvoiceStatus.PAID:Invoice.InvoiceStatus.PARTIALLY_PAID);
        payment.setInvoice(invoice);
        if(payment.getPaymentDate()==null)payment.setPaymentDate(LocalDate.now());
        Payment saved=payments.save(payment); invoices.save(invoice); return saved;
    }
    public void refreshStatuses(){
        for(Invoice i:invoices.findAll()){
            if(i.getPaidAmount().compareTo(i.getTotalAmount())>=0)i.setStatus(Invoice.InvoiceStatus.PAID);
            else if(i.getPaidAmount().signum()>0)i.setStatus(Invoice.InvoiceStatus.PARTIALLY_PAID);
            else if(i.getDueDate().isBefore(LocalDate.now()))i.setStatus(Invoice.InvoiceStatus.OVERDUE);
            else i.setStatus(Invoice.InvoiceStatus.PENDING);
        }
        invoices.flush();
    }
    public record DashboardSummary(BigDecimal totalInvoiced,BigDecimal outstanding,List<Invoice> overdue,int openInvoices,long customers){}
    public DashboardSummary dashboard(){
        refreshStatuses();
        return new DashboardSummary(invoices.totalInvoiced(),invoices.totalOutstanding(),invoices.findOverdue(),
            (int)invoices.findAll().stream().filter(i->i.getBalance().signum()>0).count(),customers.count());
    }
    public static class NotFoundException extends RuntimeException { public NotFoundException(String message){super(message);} }
}
