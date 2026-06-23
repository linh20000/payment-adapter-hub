package com.payment.controller;

import com.payment.dto.*;
import com.payment.service.PaymentService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/${spring.version}/payment")
@AllArgsConstructor
public class PaymentController {

    private PaymentService paymentService;

    @PostMapping("/create")
    public ResponseEntity<PaymentResponseDTO> createPayment(
            @Validated @RequestBody PaymentRequestDTO reqDTO
    ) throws Exception {
        return ResponseEntity.ok(paymentService.createPayment(reqDTO));
    }
    @PostMapping("/manual")
    public ResponseEntity<String> ipnManual(@RequestBody IpnRequest request) throws Exception {
        paymentService.handleIpnManual(request);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @PostMapping("/query")
    public ResponseEntity<PaymentResponseDTO> queryPayment(
            @Validated @RequestBody PaymentQueryDTO reqDTO
    ) throws Exception {
        return new ResponseEntity<>(paymentService.query(reqDTO), HttpStatus.OK);
    }

    @GetMapping("/refund")
    public PaymentResponseDTO refundPayment(@PathVariable RefundRequestDTO reqDTO) throws Exception {
        return paymentService.refundPayment(reqDTO);
    }

    @PostMapping(value = "/ipn/{provider}",
            consumes = {MediaType.APPLICATION_FORM_URLENCODED_VALUE})
    public ResponseEntity<String> ipnHandler(
            @RequestParam MultiValueMap<String,String> formData,
            @PathVariable String provider)
            throws Exception {
        Map<String,Object> payload = new HashMap<>();
        formData.forEach((k,v) -> payload.put(k, v.get(0)));
        paymentService.handleIpn(payload, provider);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}