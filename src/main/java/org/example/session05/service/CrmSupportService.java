package org.example.session05.service;

import org.example.session05.dto.ApplyVoucherResponse;
import org.example.session05.dto.CustomerVouchersResponse;
import org.example.session05.dto.Voucher;
import org.example.session05.model.Invoice;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CrmSupportService {

    // Mock CRM database for Customer Vouchers
    private final Map<String, List<Voucher>> customerVouchersDb = Map.of(
        "KH888", List.of(
            new Voucher("VIP20", "Giảm 20% cho khách hàng VIP", 20.0, true),
            new Voucher("WELCOME10", "Giảm 10% cho khách hàng mới", 10.0, true)
        ),
        "KH777", List.of(
            new Voucher("EXPIRED5", "Mã giảm giá hết hạn", 5.0, false)
        )
    );

    // Mock Travel system Database for Invoices
    private final Map<String, Invoice> invoiceDb = new ConcurrentHashMap<>();

    public CrmSupportService() {
        // Initialize mock invoices
        // HD999: customer KH888, original amount 1,000,000 VND, unpaid, no voucher applied yet
        invoiceDb.put("HD999", new Invoice("HD999", "KH888", 1000000.0, false, null, 1000000.0));
        // HD777: customer KH888, original amount 500,000 VND, already paid
        invoiceDb.put("HD777", new Invoice("HD777", "KH888", 500000.0, true, null, 500000.0));
        // HD555: customer KH777, original amount 200,000 VND, unpaid
        invoiceDb.put("HD555", new Invoice("HD555", "KH777", 200000.0, false, null, 200000.0));
    }

    @Tool(description = "Retrieve the list of active/valid vouchers for a specific customer ID from the CRM system")
    public CustomerVouchersResponse getCustomerVouchers(String customerId) {
        // Defensive Check: check for null or empty customer ID
        if (customerId == null || customerId.strip().isEmpty()) {
            return new CustomerVouchersResponse("", List.of(), "Lỗi nghiệp vụ: Mã khách hàng không hợp lệ (trống).");
        }

        String cleanedCustomerId = customerId.trim().toUpperCase();
        List<Voucher> vouchers = customerVouchersDb.get(cleanedCustomerId);

        // Defensive Check: customer not found in CRM
        if (vouchers == null || vouchers.isEmpty()) {
            return new CustomerVouchersResponse(cleanedCustomerId, List.of(), 
                "Lỗi nghiệp vụ: Không tìm thấy thông tin khách hàng hoặc không có mã giảm giá nào được đăng ký.");
        }

        return new CustomerVouchersResponse(cleanedCustomerId, vouchers, null);
    }

    @Tool(description = "Apply a valid CRM voucher code to update a specific travel invoice amount")
    public ApplyVoucherResponse applyVoucherToInvoice(String invoiceId, String voucherCode) {
        // Defensive Check: validate input parameters
        if (invoiceId == null || invoiceId.strip().isEmpty()) {
            return new ApplyVoucherResponse("", voucherCode, false, "Lỗi nghiệp vụ: Mã hóa đơn không hợp lệ.");
        }
        if (voucherCode == null || voucherCode.strip().isEmpty()) {
            return new ApplyVoucherResponse(invoiceId, "", false, "Lỗi nghiệp vụ: Mã giảm giá không hợp lệ.");
        }

        String cleanedInvoiceId = invoiceId.trim().toUpperCase();
        String cleanedVoucherCode = voucherCode.trim().toUpperCase();

        Invoice invoice = invoiceDb.get(cleanedInvoiceId);

        // Defensive Check: Invoice existence
        if (invoice == null) {
            return new ApplyVoucherResponse(cleanedInvoiceId, cleanedVoucherCode, false, 
                "Lỗi nghiệp vụ: Hóa đơn " + cleanedInvoiceId + " không tồn tại trên hệ thống.");
        }

        // Defensive Check: Already paid invoice
        if (invoice.isPaid()) {
            return new ApplyVoucherResponse(cleanedInvoiceId, cleanedVoucherCode, false, 
                "Lỗi nghiệp vụ: Hóa đơn " + cleanedInvoiceId + " đã thanh toán từ trước. Không thể áp dụng mã giảm giá.");
        }

        // Retrieve customer vouchers
        String customerId = invoice.getCustomerId();
        List<Voucher> customerVouchers = customerVouchersDb.get(customerId);

        if (customerVouchers == null || customerVouchers.isEmpty()) {
            return new ApplyVoucherResponse(cleanedInvoiceId, cleanedVoucherCode, false, 
                "Lỗi nghiệp vụ: Khách hàng " + customerId + " của hóa đơn này không sở hữu mã giảm giá nào trong CRM.");
        }

        // Defensive Check: Find the matching voucher in user's profile
        Voucher matchedVoucher = customerVouchers.stream()
            .filter(v -> v.code().equalsIgnoreCase(cleanedVoucherCode))
            .findFirst()
            .orElse(null);

        if (matchedVoucher == null) {
            return new ApplyVoucherResponse(cleanedInvoiceId, cleanedVoucherCode, false, 
                "Lỗi nghiệp vụ: Mã giảm giá " + cleanedVoucherCode + " không thuộc sở hữu của khách hàng " + customerId + ".");
        }

        // Defensive Check: Voucher validity
        if (!matchedVoucher.isValid()) {
            return new ApplyVoucherResponse(cleanedInvoiceId, cleanedVoucherCode, false, 
                "Lỗi nghiệp vụ: Mã giảm giá " + cleanedVoucherCode + " đã hết hạn hoặc không còn hiệu lực.");
        }

        // Apply discount: calculate final amount and save to DB
        double originalAmount = invoice.getOriginalAmount();
        double discountPercentage = matchedVoucher.discountPercentage();
        double discountAmount = originalAmount * (discountPercentage / 100.0);
        double finalAmount = originalAmount - discountAmount;

        invoice.setAppliedVoucher(matchedVoucher.code());
        invoice.setFinalAmount(finalAmount);

        return new ApplyVoucherResponse(
            cleanedInvoiceId,
            cleanedVoucherCode,
            true,
            String.format("Áp dụng thành công mã %s (%s). Tiền gốc: %,.0f VND, Số tiền giảm: %,.0f VND (giảm %s%%), Số tiền mới phải thanh toán: %,.0f VND.",
                matchedVoucher.code(), matchedVoucher.description(), originalAmount, discountAmount, discountPercentage, finalAmount)
        );
    }

    // Helper method for testing and verification
    public Invoice getInvoice(String invoiceId) {
        if (invoiceId == null) return null;
        return invoiceDb.get(invoiceId.trim().toUpperCase());
    }
}
