package com.ledgerly;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

@Entity
@Table(name = "customers")
public class Customer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank private String name;
    @Email @NotBlank private String email;
    private String industry;
    private LocalDate createdAt = LocalDate.now();

    public Customer() {}
    public Customer(String name, String email, String industry) {
        this.name = name; this.email = email; this.industry = industry;
    }
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public String getName(){return name;} public void setName(String name){this.name=name;}
    public String getEmail(){return email;} public void setEmail(String email){this.email=email;}
    public String getIndustry(){return industry;} public void setIndustry(String industry){this.industry=industry;}
    public LocalDate getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDate createdAt){this.createdAt=createdAt;}
}
