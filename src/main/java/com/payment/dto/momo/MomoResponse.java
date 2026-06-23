package com.payment.dto.momo;

import com.payment.dto.PaymentResponseDTO;
import lombok.Data;

@Data
public class MomoResponse extends PaymentResponseDTO {
    private int resultCode;
    private String message;
    private String payUrl;
    private String orderId;
    private String requestId;
    private String amount;
    private String responseTime;
}
