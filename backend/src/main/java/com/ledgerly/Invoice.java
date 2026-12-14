package com.ledgerly;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="invoices", indexes={@Index(name="idx_invoice_due_status", columnList="dueDate,status")})
public class Invoice {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, unique=true) private String invoiceNumber;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name="customer_id")
    private Customer customer;
    @NotBlank private String description;
    @NotNull private LocalDate issueDate;
    @NotNull private LocalDate dueDate;
    @DecimalMin("0.01") @Column(precision=12,scale=2,nullable=false) private BigDecimal totalAmount;
    @Column(precision=12,scale=2,nullable=false) private BigDecimal paidAmount=BigDecimal.ZERO;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private InvoiceStatus status=InvoiceStatus.PENDING;

    public enum InvoiceStatus { PENDING, PARTIALLY_PAID, PAID, OVERDUE }
    public Invoice(){}
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public String getInvoiceNumber(){return invoiceNumber;} public void setInvoiceNumber(String v){invoiceNumber=v;}
    public Customer getCustomer(){return customer;} public void setCustomer(Customer v){customer=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public LocalDate getIssueDate(){return issueDate;} public void setIssueDate(LocalDate v){issueDate=v;}
    public LocalDate getDueDate(){return dueDate;} public void setDueDate(LocalDate v){dueDate=v;}
    public BigDecimal getTotalAmount(){return totalAmount;} public void setTotalAmount(BigDecimal v){totalAmount=v;}
    public BigDecimal getPaidAmount(){return paidAmount;} public void setPaidAmount(BigDecimal v){paidAmount=v;}
    public InvoiceStatus getStatus(){return status;} public void setStatus(InvoiceStatus v){status=v;}
    @Transient public BigDecimal getBalance(){return totalAmount.subtract(paidAmount).max(BigDecimal.ZERO);}
}
