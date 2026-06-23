package com.payment.service.impl;

import com.payment.config.MomoConfig;
import com.payment.dto.*;
import com.payment.dto.momo.*;
import com.payment.entity.Provider;
import com.payment.entity.Transaction;
import com.payment.repository.ProviderRepository;
import com.payment.repository.TransactionRepository;
import com.payment.service.PaymentGateway;
import com.payment.utils.Parameter;
import com.payment.utils.SignatureUtil;
import com.payment.utils.Status;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MomoService implements PaymentGateway {
    @Autowired
    private MomoConfig momoConfig;
    @Autowired
    private TransactionRepository transactionRepository;
    @Autowired
    private ProviderRepository providerRepository;
    @Autowired
    private ObjectMapper objectMapper;

    private final RestTemplate restTemplate;

    @Value("${spring.version}")
    private String version;


    @Override
    public String getName() {
        return "momo";
    }

    @Override
    public PaymentResponseDTO createPayment(PaymentRequestDTO requestDTO)
    {
        MomoRequest momoReq = mapToMomoRequest(requestDTO);
        Provider provider = loadProvider(requestDTO.getMerchantId(), requestDTO.getProvider());

        MomoMap momoMapConfig = objectMapper.convertValue(provider.getProviderExtra(), MomoMap.class);

        String orderId = generateOrderId(momoReq.getOrderId());
        String requestId = generateRequestId(momoReq.getRequestId());

        String rawSignature = buildRawSignature(momoReq, orderId, requestId, momoMapConfig);
        String signature = generateSignature(momoMapConfig.getSecretKey(), rawSignature);

        Map<String, Object> body = buildRequestBody(momoReq, orderId, requestId, signature, momoMapConfig);

        PaymentResponseDTO response = sendPaymentRequest(body);
        MomoResponse momoResData = objectMapper.convertValue(response.getDataOriginal(), MomoResponse.class);
        Transaction tx = new Transaction();
        tx.setMerchantId(requestDTO.getMerchantId());
        tx.setProvider(requestDTO.getProvider());
        tx.setRequestId(momoResData.getRequestId());
        tx.setAmount(momoResData.getAmount());
        tx.setStatus(Status.INIT);
        tx.setProviderType(momoReq.getRequestType());
        tx.setCallbackUrl(momoMapConfig.getCallbackUrl());
        tx.setSupportRefund(false);
        tx.setMessage(momoResData.getMessage());
        tx.setVerifyCount(0);
        tx.setNextVerifyAt(LocalDateTime.now().plusMinutes(5));
        tx.setNeedVerify(true);
        tx.setRefundStatus(false);
        tx.setMetadata(objectMapper.convertValue(momoResData, new TypeReference<Map<String, Object>>() {}));
        transactionRepository.save(tx);
//        scheduler.scheduleTransactionCheck(tx);
        return response;
    }

    @Override
    public PaymentResponseDTO refundPayment(RefundRequestDTO requestDTO)
    {

        RefundMoMoRequest momoReq = mapToRefundMomoRequest(requestDTO);
        String orderId = generateOrderId(momoReq.getOrderId());
        String requestId = generateRequestId(momoReq.getRequestId());

        Provider provider = loadProvider(requestDTO.getMerchantId(), requestDTO.getProvider());
        MomoMap momoMapconfig = objectMapper.convertValue(provider.getProviderExtra(), MomoMap.class);

        String signature = generateSignature(
                momoMapconfig.getSecretKey(),
                buildRawSignatureRefund(momoReq, orderId, requestId, momoMapconfig)
        );
        PaymentResponseDTO momoRes = sendRefundRequest(
                buildRefundRequestBody(momoReq, orderId, requestId, signature, momoMapconfig)
        );
        MomoResponse momoResData = objectMapper.convertValue(momoRes.getData(), MomoResponse.class);

        Transaction tx = new Transaction();
        tx.setMerchantId(requestDTO.getMerchantId());
        tx.setProvider(requestDTO.getProvider());
        tx.setRequestId(momoResData.getRequestId());
        tx.setAmount(momoResData.getAmount());
        tx.setStatus(Status.INIT);
        tx.setProviderType("refund");
        tx.setCallbackUrl(momoMapconfig.getCallbackUrl());
        tx.setSupportRefund(false);
        tx.setMessage(momoResData.getMessage());
        tx.setVerifyCount(0);
        tx.setNextVerifyAt(LocalDateTime.now().plusMinutes(5));
        tx.setNeedVerify(true);
        tx.setRefundStatus(false);
        tx.setRefundAmount(momoResData.getAmount());
        tx.setRefundStatus(true);
        tx.setReferenceId(String.valueOf(momoReq.getTransId()));
        tx.setMetadata(objectMapper.convertValue(momoResData, new TypeReference<Map<String, Object>>() {}));
        transactionRepository.save(tx);
        return momoRes;
    }

    @Override
    public void handleIpn(Map<String, Object> request)
    {
        MomoIpnRequest req = mapToMomoIpnRequest(request);

        if (!verifyIpnSignature(req)) {
            throw new IllegalArgumentException("Invalid MoMo signature");
        }

        Transaction transaction = transactionRepository.findByRequestId(req.getRequestId());
        if (transaction == null) {
            throw new EntityNotFoundException("Transaction not found");
        }

        int resultCode = req.getResultCode();

        if (resultCode == 0) {
            transaction.setStatus("SUCCESS");
            transaction.setMessage(req.getMessage());

        } else if (resultCode == 9000) {
            transaction.setStatus("PENDING");
            transaction.setMessage(req.getMessage());

        } else {
            transaction.setStatus("FAILED");
            transaction.setMessage(req.getMessage());
        }
        transaction.setMetadata(
                objectMapper.convertValue(req, new TypeReference<Map<String, Object>>() {})
        );

        transactionRepository.save(transaction);
    }

    @Override
    public PaymentResponseDTO query(PaymentQueryDTO reqDTO)
    {
        QueryRequest momoQueryRequest = objectMapper.convertValue(reqDTO.getData(), QueryRequest.class);
        Transaction transaction = Optional.ofNullable(transactionRepository.findByRequestId(momoQueryRequest.getRequestId()))
                .orElseThrow(() -> new EntityNotFoundException("Transaction not found"));
        Provider provider = loadProvider(reqDTO.getMerchantId(), reqDTO.getProvider());
        MomoMap momoMapConfig = objectMapper.convertValue(provider.getProviderExtra(), MomoMap.class);


        String rawStringData = SignatureUtil.buildRawDataMomoForQuery(transaction,momoMapConfig);
        String signature = generateSignature(momoMapConfig.getSecretKey(), rawStringData);
        Map<String, Object> buildParams = buildParamsQuery(transaction, signature, momoMapConfig);
        log.info("buildParams: {}", buildParams);
        return sendQueryTransacion(buildParams);
    }

    @Override
    public void handleIpnManual(IpnRequest reqDTO) {

        Transaction transaction = transactionRepository.findByRequestId(reqDTO.getRequestId());
        if (transaction == null) {
            throw new EntityNotFoundException("Transaction not found");
        }
        Map<String, Object> data = objectMapper.convertValue(reqDTO.getData(), new TypeReference<Map<String, Object>>() {});
        String message = String.valueOf(data.get("message"));
        String stt = generateStatus((String) data.get("resultCode"));
        transaction.setStatus(stt);
        transaction.setMessage(message);
        transaction.setNeedVerify(false);
        transaction.setErrors(message);
        transaction.setReturnData(objectMapper.convertValue(reqDTO.getData(), new TypeReference<Map<String, Object>>() {}));
        transactionRepository.save(transaction);
    }
    private String generateStatus(String resultCode)
    {
        if ("0".equals(resultCode)) {
            return Status.SUCCESS;
        }
        return Status.FAILED;
    }
    private Map<String, Object> buildParamsQuery(Transaction transaction, String signature, MomoMap momoMapConfig) {
        Map<String, Object> meta = transaction.getMetadata();
        Map<String, Object> buildParams = new HashMap<>();
        buildParams.put(Parameter.PARTNER_CODE, momoMapConfig.getPartnerCode());
        buildParams.put(Parameter.REQUEST_ID, meta.get(Parameter.REQUEST_ID));
        buildParams.put(Parameter.ORDER_ID, meta.get(Parameter.ORDER_ID));
        buildParams.put(Parameter.LANG, "en");
        buildParams.put(Parameter.SIGNATURE, signature);
        return buildParams;
    }

    public boolean verifyIpnSignature(MomoIpnRequest req)
    {
        return true;
    }


    private String generateOrderId(String orderId) {
        if (orderId == null) {
            return UUID.randomUUID().toString();
        }
        return orderId + "_" + UUID.randomUUID();
    }

    private String generateRequestId(String requestId) {
        if (requestId == null) {
            return UUID.randomUUID().toString();
        }
        return requestId + "_" + UUID.randomUUID();
    }

    private String buildRawSignatureRefund(RefundMoMoRequest momoReq, String orderId, String requestId, MomoMap momoMap) {
        String partnerCode = getPartnerCode(momoMap.getPartnerCode());
        String accessKey = getAccessKey(momoMap.getAccessKey());
        String amount = String.valueOf(momoReq.getAmount());
        String transId = String.valueOf(momoReq.getTransId());
        String description = String.valueOf(momoReq.getDescription());
        return SignatureUtil.buildRawDataForRefund(
                accessKey,
                amount,
                description,
                orderId,
                partnerCode,
                requestId,
                transId
        );
    }
    private String buildRawSignature(MomoRequest momoReq, String orderId, String requestId, MomoMap momoMap) {
        String partnerCode = getPartnerCode(momoMap.getPartnerCode());
        String accessKey = getAccessKey(momoMap.getAccessKey());
        String orderInfo = Optional.ofNullable(momoReq.getOrderInfo()).orElse("");
        String extraData = Optional.ofNullable(momoReq.getExtraData()).orElse("");
        String requestType = Optional.ofNullable(momoReq.getRequestType()).orElse("captureWallet");
        String callbackUrl = momoMap.getCallbackUrl();
        String ipnUrl = buildIpnUrl();
        String amount = String.valueOf(momoReq.getAmount());
        String rawSignature =  SignatureUtil.buildRawDataForCreate(
                partnerCode,
                accessKey,
                requestId,
                amount,
                orderId,
                orderInfo,
                callbackUrl,
                ipnUrl,
                extraData,
                requestType
        );
        log.info("[RawDataSignature][Signature={}]", rawSignature);
        return rawSignature;
    }

    private String generateSignature(String secret, String rawSignature) {
        String secretKey = getSecretKey(secret);
        return SignatureUtil.hmacSHA256(secretKey, rawSignature);
    }

    private Map<String, Object> buildRequestBody(MomoRequest momoReq, String orderId, String requestId, String signature, MomoMap momoMap) {
        Map<String, Object> body = new HashMap<>();
        body.put(Parameter.PARTNER_CODE, getPartnerCode(momoMap.getPartnerCode()));
        body.put(Parameter.ACCESS_KEY, getAccessKey(momoMap.getAccessKey()));
        body.put(Parameter.REQUEST_ID, requestId);
        body.put(Parameter.AMOUNT, String.valueOf(momoReq.getAmount()));
        body.put(Parameter.ORDER_ID, orderId);
        body.put(Parameter.ORDER_INFO, Optional.ofNullable(momoReq.getOrderInfo()).orElse(""));
        body.put(Parameter.REDIRECT_URL, momoMap.getCallbackUrl());
        body.put(Parameter.IPN_URL, buildIpnUrl());
        body.put(Parameter.EXTRA_DATA, Optional.ofNullable(momoReq.getExtraData()).orElse(""));
        body.put(Parameter.REQUEST_TYPE, Optional.ofNullable(momoReq.getRequestType()).orElse("captureWallet"));
        body.put(Parameter.SIGNATURE, signature);
        return body;
    }
    private Map<String, Object> buildRefundRequestBody(RefundMoMoRequest momoReq, String orderId, String requestId, String signature, MomoMap momoMap) {
        Map<String, Object> body = new HashMap<>();
        body.put(Parameter.ACCESS_KEY, getAccessKey(momoMap.getAccessKey()));
        body.put(Parameter.AMOUNT, String.valueOf(momoReq.getAmount()));
        body.put(Parameter.ORDER_ID, orderId);
        body.put(Parameter.PARTNER_CODE, getPartnerCode(momoMap.getPartnerCode()));
        body.put(Parameter.REQUEST_ID, requestId);
        body.put(Parameter.SIGNATURE, signature);
        body.put(Parameter.TRANS_ID, momoReq.getTransId());
        return body;
    }

    private PaymentResponseDTO sendPaymentRequest(Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> httpEntity = new HttpEntity<>(body, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                momoConfig.getCreate(),
                HttpMethod.POST,
                httpEntity,
                Map.class
        );

        Map<String, Object> res = response.getBody();
        PaymentResponseDTO dto = new PaymentResponseDTO();
        dto.setProvider(getName());
        dto.setDataOriginal(res);

        if (res != null) {
            Object resultCodeObj = res.get("resultCode");
            int resultCode = resultCodeObj != null ? Integer.parseInt(resultCodeObj.toString()) : -1;
            if (resultCode == 0) {
                Map<String, Object> dataConvert = new HashMap<>();
                dataConvert.put("amount", toString(res.get("amount")));
                dataConvert.put("requestId", toString(res.get("requestId")));
                dataConvert.put("payUrl", toString(res.get("payUrl")));
                dataConvert.put("message", toString(res.get("message")));
                dto.setData(dataConvert);
            }
        }
        return dto;
    }
    private String toString(Object object) {
        if (object == null) {
            return "";
        }
        return object.toString();
    }
    private PaymentResponseDTO sendQueryTransacion(Map<String, Object> buildParams) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> httpEntity = new HttpEntity<>(buildParams, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                momoConfig.getQuery(),
                HttpMethod.POST,
                httpEntity,
                Map.class
        );
        Map<String, Object> res = response.getBody();
        PaymentResponseDTO dto = new PaymentResponseDTO();
        dto.setProvider(getName());
        dto.setDataOriginal(res);
        if (res != null) {
            Object resultCodeObj = res.get("resultCode");
            int resultCode = resultCodeObj != null ? Integer.parseInt(resultCodeObj.toString()) : -1;
            if (resultCode == 0) {
                Map<String, Object> dataConvert = new HashMap<>();
                dataConvert.put("amount", toString(res.get("amount")));
                dataConvert.put("requestId", toString(res.get("requestId")));
                dataConvert.put("responseTime", toString(res.get("responseTime")));
                dto.setData(dataConvert);
            }
        }
        return dto;
    }
    private PaymentResponseDTO sendRefundRequest(Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> httpEntity = new HttpEntity<>(body, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                momoConfig.getRefund(),
                HttpMethod.POST,
                httpEntity,
                Map.class
        );

        Map<String, Object> res = response.getBody();
        PaymentResponseDTO dto = new PaymentResponseDTO();
        dto.setProvider(getName());
        dto.setData(res);
        return dto;
    }

    private String getPartnerCode(String value) {
        if (value != null) return value;
        throw new IllegalArgumentException("Missing partnerCode");
    }

    private String getAccessKey(String value) {
        if (value != null) return value;
        throw new IllegalArgumentException("Missing accessKey");
    }

    private String getSecretKey(String value) {
        if (value != null) return value;
        throw new IllegalArgumentException("Missing secretKey");
    }


    private MomoIpnRequest mapToMomoIpnRequest(Map<String, Object> reqDTO) {
        return objectMapper.convertValue(reqDTO, MomoIpnRequest.class);
    }
    private RefundMoMoRequest mapToRefundMomoRequest(RefundRequestDTO reqDTO) {
        return objectMapper.convertValue(reqDTO.getData(), RefundMoMoRequest.class);
    }
    private MomoRequest mapToMomoRequest(PaymentRequestDTO requestDTO) {
        return objectMapper.convertValue(requestDTO.getData(), MomoRequest.class);
    }


    private String buildIpnUrl() {
        return momoConfig.getBase() + "/api/" + version + "/payment/ipn/momo";
    }
    private Provider loadProvider(String merchantId, String provider) {
        Provider currentProvider =  providerRepository
                .findByMerchantIdAndProvider(merchantId, provider)
                .orElseThrow(() -> {
                    log.error("[Provider][Unregister] Provider not found: merchant={}, provider={}",
                            merchantId, provider);
                    return new EntityNotFoundException("Provider not found");
                });
        if (!currentProvider.isActive()) {
            throw new EntityNotFoundException("Provider not active");
        }
        return currentProvider;
    }

    public MomoResponse queryTransaction(String requestId) {
        return null;
    }
}