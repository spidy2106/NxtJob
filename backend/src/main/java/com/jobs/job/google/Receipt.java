package com.jobs.job.google;

import jakarta.persistence.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;

@Entity
@Table(name="gmail_receipt")
class Receipt {
    @Id String receiptId;
    Instant processedAt;
    protected Receipt(){}
    Receipt(String id){receiptId=id;processedAt=Instant.now();}
}
interface Receipts extends JpaRepository<Receipt,String> {
    void deleteByProcessedAtBefore(Instant before);
    void deleteByReceiptIdStartingWith(String prefix);
}
