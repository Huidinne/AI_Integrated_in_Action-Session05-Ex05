package org.example.session05.dto;

import java.util.List;

public record CustomerVouchersResponse(
    String customerId,
    List<Voucher> vouchers,
    String errorMessage
) {}
