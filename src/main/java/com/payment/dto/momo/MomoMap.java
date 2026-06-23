package com.payment.dto.momo;

import lombok.Data;

@Data
public class MomoMap {
    private String partnerCode;
    private String accessKey;
    private String secretKey;
    private String callbackUrl;
}
