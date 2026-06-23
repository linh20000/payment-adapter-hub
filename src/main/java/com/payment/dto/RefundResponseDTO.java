package com.payment.dto;

import lombok.Data;

@Data
public class RefundResponseDTO {
    private String provider;
    private Object data;
}
