package org.example.session05;

import org.example.session05.dto.ApplyVoucherResponse;
import org.example.session05.dto.CustomerVouchersResponse;
import org.example.session05.model.Invoice;
import org.example.session05.service.CrmSupportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CrmSupportServiceTest {

    private CrmSupportService crmSupportService;

    @BeforeEach
    void setUp() {
        crmSupportService = new CrmSupportService();
    }

    @Test
    void testGetCustomerVouchers_Success() {
        CustomerVouchersResponse response = crmSupportService.getCustomerVouchers("KH888");
        assertNotNull(response);
        assertEquals("KH888", response.customerId());
        assertNull(response.errorMessage());
        assertEquals(2, response.vouchers().size());
        assertEquals("VIP20", response.vouchers().get(0).code());
        assertEquals("WELCOME10", response.vouchers().get(1).code());
        assertTrue(response.vouchers().get(0).isValid());
    }

    @Test
    void testGetCustomerVouchers_InvalidCustomerId() {
        CustomerVouchersResponse responseNull = crmSupportService.getCustomerVouchers(null);
        assertNotNull(responseNull);
        assertNotNull(responseNull.errorMessage());
        assertTrue(responseNull.errorMessage().contains("Mã khách hàng không hợp lệ"));

        CustomerVouchersResponse responseBlank = crmSupportService.getCustomerVouchers("   ");
        assertNotNull(responseBlank);
        assertNotNull(responseBlank.errorMessage());
        assertTrue(responseBlank.errorMessage().contains("Mã khách hàng không hợp lệ"));
    }

    @Test
    void testGetCustomerVouchers_NotFound() {
        CustomerVouchersResponse response = crmSupportService.getCustomerVouchers("KH999");
        assertNotNull(response);
        assertNotNull(response.errorMessage());
        assertTrue(response.errorMessage().contains("Không tìm thấy thông tin khách hàng"));
    }

    @Test
    void testApplyVoucherToInvoice_Success() {
        // HD999 is unpaid, original amount 1,000,000 VND
        ApplyVoucherResponse response = crmSupportService.applyVoucherToInvoice("HD999", "VIP20");
        assertNotNull(response);
        assertTrue(response.success());
        assertEquals("HD999", response.invoiceId());
        assertEquals("VIP20", response.voucherCode());
        assertTrue(response.message().contains("Áp dụng thành công"));

        // Verify state change in DB
        Invoice invoice = crmSupportService.getInvoice("HD999");
        assertNotNull(invoice);
        assertEquals("VIP20", invoice.getAppliedVoucher());
        assertEquals(800000.0, invoice.getFinalAmount());
    }

    @Test
    void testApplyVoucherToInvoice_PaidInvoice() {
        // HD777 is already paid
        ApplyVoucherResponse response = crmSupportService.applyVoucherToInvoice("HD777", "VIP20");
        assertNotNull(response);
        assertFalse(response.success());
        assertTrue(response.message().contains("đã thanh toán từ trước"));

        // Verify state remains unchanged
        Invoice invoice = crmSupportService.getInvoice("HD777");
        assertNotNull(invoice);
        assertNull(invoice.getAppliedVoucher());
        assertEquals(500000.0, invoice.getFinalAmount());
    }

    @Test
    void testApplyVoucherToInvoice_InvalidVoucher() {
        ApplyVoucherResponse response = crmSupportService.applyVoucherToInvoice("HD999", "INVALID_CODE");
        assertNotNull(response);
        assertFalse(response.success());
        assertTrue(response.message().contains("không thuộc sở hữu của khách hàng"));
    }

    @Test
    void testApplyVoucherToInvoice_ExpiredVoucher() {
        // HD555 is unpaid, customer KH777, who owns EXPIRED5 (isValid = false)
        ApplyVoucherResponse response = crmSupportService.applyVoucherToInvoice("HD555", "EXPIRED5");
        assertNotNull(response);
        assertFalse(response.success());
        assertTrue(response.message().contains("đã hết hạn hoặc không còn hiệu lực"));

        // Verify state remains unchanged
        Invoice invoice = crmSupportService.getInvoice("HD555");
        assertNotNull(invoice);
        assertNull(invoice.getAppliedVoucher());
        assertEquals(200000.0, invoice.getFinalAmount());
    }
}
