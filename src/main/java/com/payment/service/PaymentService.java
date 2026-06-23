package com.payment.service;

import com.payment.dto.*;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@AllArgsConstructor
@RequiredArgsConstructor
public class PaymentService {
    @Autowired
    private PaymentFactory paymentFactory;

    public void handleIpn(Map<String, Object> request, String provider) {

        PaymentGateway service = paymentFactory.get(provider);
        service.handleIpn(request);
    }
    public PaymentResponseDTO createPayment(PaymentRequestDTO reqDTO) throws Exception {
        if (reqDTO.getProvider() == null) {
            throw new Exception("Provider cannot be null");
        }
        PaymentGateway service = paymentFactory.get(reqDTO.getProvider());
        return service.createPayment(reqDTO);
    }

    public PaymentResponseDTO refundPayment(RefundRequestDTO reqDTO) throws Exception {
        if (reqDTO.getProvider() == null) {
            throw new Exception("Provider cannot be null");
        }
        PaymentGateway service = paymentFactory.get(reqDTO.getProvider());
        return service.refundPayment(reqDTO);
    }


    public PaymentResponseDTO query(PaymentQueryDTO reqDTO) throws Exception {
        if (reqDTO.getProvider() == null) {
            throw new Exception("Provider cannot be null");
        }
        PaymentGateway service = paymentFactory.get(reqDTO.getProvider());

        return service.query(reqDTO);
    }

    public void handleIpnManual(IpnRequest reqDTO) throws Exception {
        if (reqDTO.getProvider() == null) {
            throw new Exception("Provider cannot be null");
        }
        PaymentGateway service = paymentFactory.get(reqDTO.getProvider());

        service.handleIpnManual(reqDTO);
    }
}
