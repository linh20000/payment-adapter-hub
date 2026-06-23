package com.payment.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PaymentQueryDTO {
    @NotBlank(message = "Provider cannot be null")
    protected String provider;
    @NotBlank(message = "MerchantId cannot be null")
    protected String merchantId;
    protected Object data;
}
