package com.payment.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PaymentRequestDTO {
    @NotBlank(message = "Provider cannot be null")
    protected String provider;
    @NotBlank(message = "MerchantId cannot be null")
    protected String merchantId;
    protected Object data;
}
