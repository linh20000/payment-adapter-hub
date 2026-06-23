package com.payment.dto.momo;

import com.payment.dto.PaymentRequestDTO;
import lombok.Data;

@Data
public class MomoRequest extends PaymentRequestDTO {
    private String requestId;
    private String orderId;
    private String orderInfo;
    private String extraData;
    private String amount;
    private String requestType;
}
