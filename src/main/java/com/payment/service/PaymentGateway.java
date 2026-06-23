package com.payment.service;

import com.payment.dto.*;

import java.io.UnsupportedEncodingException;
import java.util.Map;

public interface PaymentGateway {
    String getName();

    PaymentResponseDTO createPayment(PaymentRequestDTO reqDTO) throws UnsupportedEncodingException;

    PaymentResponseDTO refundPayment(RefundRequestDTO reqDTO);

    void handleIpn(Map<String, Object> request);

    PaymentResponseDTO query(PaymentQueryDTO reqDTO);

    void handleIpnManual(IpnRequest reqDTO);
}
