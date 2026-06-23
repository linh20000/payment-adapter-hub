package com.payment.dto;

import lombok.Data;

@Data
public class RefundRequestDTO {
    private String provider;
    private String merchantId;
    private String data;
}
