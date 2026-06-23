package com.payment.dto.momo;

import com.payment.dto.RefundRequestDTO;
import lombok.Data;

@Data
public class RefundMoMoRequest extends RefundRequestDTO {
    private String partnerCode;
    private Long amount;
    private Long transId;
    private String description;
    private String requestId;
    private String orderId;
}