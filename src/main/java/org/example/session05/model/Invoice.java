package org.example.session05.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Invoice {
    private String invoiceId;
    private String customerId;
    private double originalAmount;
    private boolean paid;
    private String appliedVoucher;
    private double finalAmount;
}
