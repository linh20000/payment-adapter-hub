package com.payment.dto.vnpay;

import com.payment.dto.RefundRequestDTO;
import lombok.Data;

@Data
public class RefundVnpayRequest extends RefundRequestDTO {
    private String tranType;
    private String orderId;
    private Long amount;
    private String transDate;
    private String vnpTmnCode;
    private String user;
    private String command;
    private String txnRef;
    private String transactionNo;
    private String requestId;
}
