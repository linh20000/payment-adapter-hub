package com.payment.dto.momo;

import com.payment.dto.IpnRequest;
import lombok.Data;

@Data
public class MomoIpnRequest extends IpnRequest {
    private String partnerCode;
    private String orderId;
    private String requestId;

    private long amount;
    private long transId;           // Mã giao dịch MoMo
    private String orderInfo;

    private String orderType;
    private String extraData;

    private int resultCode;         // 0 = thành công
    private String message;

    private String payType;         // MOMO_WALLET / QR / ATM
    private long responseTime;

    private String signature;       // Dùng để verify

    // Optional fields nhưng MoMo có thể gửi
    private String storeId;
    private String userInfo;
    private long paymentOption;     // đôi khi momo gửi
}