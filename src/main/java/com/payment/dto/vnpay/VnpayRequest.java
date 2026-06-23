package com.payment.dto.vnpay;

import com.payment.dto.PaymentRequestDTO;
import lombok.Data;

@Data
public class VnpayRequest extends PaymentRequestDTO {
    private String vnpCommand;
    private String orderType;
    private String amount;
    private String bankCode;
    private String vnpTmnCode;
    private String orderInfo;
    private String vnpReturnUrl;
    private String ipAddress;
    private String locale;
    private String txnRef;
    private String requestId;
    private String orderId;
}
