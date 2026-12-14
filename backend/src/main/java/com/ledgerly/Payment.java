package com.ledgerly;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="payments")
public class Payment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional=false,fetch=FetchType.EAGER) @JoinColumn(name="invoice_id")
    private Invoice invoice;
    @NotNull @DecimalMin("0.01") @Column(precision=12,scale=2,nullable=false)
    private BigDecimal amount;
    @NotNull private LocalDate paymentDate;
    @NotBlank private String method;
    private String reference;
    public Payment(){}
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public Invoice getInvoice(){return invoice;} public void setInvoice(Invoice v){invoice=v;}
    public BigDecimal getAmount(){return amount;} public void setAmount(BigDecimal v){amount=v;}
    public LocalDate getPaymentDate(){return paymentDate;} public void setPaymentDate(LocalDate v){paymentDate=v;}
    public String getMethod(){return method;} public void setMethod(String v){method=v;}
    public String getReference(){return reference;} public void setReference(String v){reference=v;}
}
