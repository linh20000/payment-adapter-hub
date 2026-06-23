package com.payment.dto.provider;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;

@Data
public class ProviderDTO {

    @NotBlank(message = "MerchantId cannot be null")
    private String merchantId;
    @NotBlank(message = "Provider cannot be null")
    private String provider;
    private Boolean status;
    @NotEmpty(message = "ProviderExtra cannot be null")
    private Map<String, Object> providerExtra;
}
