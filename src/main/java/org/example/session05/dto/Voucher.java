package org.example.session05.dto;

public record Voucher(
    String code,
    String description,
    double discountPercentage,
    boolean isValid
) {}
