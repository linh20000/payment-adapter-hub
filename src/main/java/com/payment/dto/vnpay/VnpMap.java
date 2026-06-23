package com.payment.dto.vnpay;

import lombok.Data;

@Data
public class VnpMap {
    private String vnpTmnCode;
    private String hashSecret;
    private String callbackUrl;
}
