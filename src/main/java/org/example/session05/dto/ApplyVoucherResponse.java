package org.example.session05.dto;

public record ApplyVoucherResponse(
    String invoiceId,
    String voucherCode,
    boolean success,
    String message
) {}
