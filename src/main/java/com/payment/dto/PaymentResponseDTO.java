package com.payment.dto;

import lombok.Data;

import java.util.Map;

@Data
public class PaymentResponseDTO {
    private String provider;
    private Map<String, Object> data;
    private Map<String, Object> dataOriginal;
}
