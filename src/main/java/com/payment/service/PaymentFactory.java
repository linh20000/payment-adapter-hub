package com.payment.service;

import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PaymentFactory {

    private final Map<String, PaymentGateway> gateways = new HashMap<>();

    public PaymentFactory(List<PaymentGateway> gatewayList) {
        for (PaymentGateway g : gatewayList) {
            gateways.put(g.getName(), g);
        }
    }

    public PaymentGateway get(String name) {
        PaymentGateway gateway = gateways.get(name.toLowerCase());
        if (gateway == null) {
            throw new RuntimeException("Payment gateway not found: " + name);
        }
        return gateway;
    }
}
