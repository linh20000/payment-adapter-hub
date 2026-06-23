package com.payment.dto.momo;

import com.payment.dto.RefundResponseDTO;
import lombok.Data;

@Data
public class RefundMomoResponse extends RefundResponseDTO {
    protected long responseTime;
    protected String message;
    private String partnerCode;
    private String orderId;
    protected Integer resultCode;
    private String requestId;
    private Long amount;
    private Long transId;
}
