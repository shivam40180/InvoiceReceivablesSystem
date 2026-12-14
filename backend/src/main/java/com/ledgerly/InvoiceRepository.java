package com.ledgerly;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice,Long> {
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);
    List<Invoice> findAllByOrderByDueDateAsc();
    @Query("select coalesce(sum(i.totalAmount),0) from Invoice i") BigDecimal totalInvoiced();
    @Query("select coalesce(sum(i.totalAmount - i.paidAmount),0) from Invoice i where i.paidAmount < i.totalAmount") BigDecimal totalOutstanding();
    @Query("select i from Invoice i where i.paidAmount < i.totalAmount and i.dueDate < CURRENT_DATE order by i.dueDate asc") List<Invoice> findOverdue();
}
