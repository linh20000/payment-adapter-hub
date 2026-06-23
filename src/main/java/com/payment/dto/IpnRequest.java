package com.payment.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

@Data
public class IpnRequest {
    @NotBlank(message = "Provider cannot be null")
    protected String provider;
    @NotBlank(message = "MerchantId cannot be null")
    protected String merchantId;
    @NotBlank(message = "RequestId cannot be null")
    protected String requestId;
    protected Object data;
}
