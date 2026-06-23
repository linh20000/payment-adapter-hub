package com.payment.dto.momo;

import lombok.Data;

import java.util.List;

@Data
public class MomoQueryResponse {
    private String partnerCode;
    private String orderId;
    private String requestId;
    private String extraData;
    private Long amount;
    private Long transId;
    private String payType;
    private Integer resultCode;
    private List<Object> refundTrans;
    private String message;
    private Long responseTime;
    private Long lastUpdated;
    private String signature;
}