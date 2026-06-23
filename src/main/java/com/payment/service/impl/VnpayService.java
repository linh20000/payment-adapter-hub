package com.payment.service.impl;

import com.payment.config.VnpayConfig;
import com.payment.dto.*;
import com.payment.dto.vnpay.RefundVnpayRequest;
import com.payment.dto.vnpay.VnpMap;
import com.payment.dto.vnpay.VnpayRequest;
import com.payment.entity.Provider;
import com.payment.entity.Transaction;
import com.payment.repository.ProviderRepository;
import com.payment.repository.TransactionRepository;
import com.payment.service.PaymentGateway;
import com.payment.utils.Parameter;
import com.payment.utils.SignatureUtil;
import com.payment.utils.Status;
import com.payment.utils.Utils;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.UnsupportedEncodingException;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.*;
@Service
@RequiredArgsConstructor
@Slf4j
public class VnpayService implements PaymentGateway {

    @Autowired private VnpayConfig vnpayConfig;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TransactionRepository transactionRepository;
    @Autowired private ProviderRepository providerRepository;

    private final RestTemplate restTemplate;

    @Override
    public String getName() {
        return "vnpay";
    }

    @Override
    public PaymentResponseDTO createPayment(PaymentRequestDTO requestDTO) throws UnsupportedEncodingException
    {

        VnpayRequest vnpRequest = mapToVnpayRequest(requestDTO);
        validateCreatePayment(vnpRequest);

        Provider provider = loadProvider(requestDTO.getMerchantId(), requestDTO.getProvider());
        VnpMap vnpMapConfig = objectMapper.convertValue(provider.getProviderExtra(), VnpMap.class);

        String requestId = generateRequestId(vnpRequest.getRequestId());
        Map<String, String> params = SignatureUtil.buildVnpParams(vnpRequest, vnpayConfig, requestId, vnpMapConfig);

        String redirectUrl = buildPaymentUrl(params, vnpMapConfig);

        Map<String, Object> response = buildSuccessResponse(params,redirectUrl);

        Transaction tx = new Transaction();
        tx.setMerchantId(requestDTO.getMerchantId());
        tx.setProvider(requestDTO.getProvider());
        tx.setRequestId(requestId);
        tx.setAmount(vnpRequest.getAmount());
        tx.setStatus(Status.INIT);
        tx.setProviderType(Optional.ofNullable(vnpRequest.getVnpCommand()).orElse("other"));
        tx.setCallbackUrl(vnpMapConfig.getCallbackUrl());
        tx.setSupportRefund(false);
        tx.setMessage("successfully");
        tx.setVerifyCount(0);
        tx.setNextVerifyAt(LocalDateTime.now().plusMinutes(5));
        tx.setNeedVerify(true);
        tx.setRefundStatus(false);
        tx.setMetadata(objectMapper.convertValue(params, new TypeReference<Map<String, Object>>() {}));
        transactionRepository.save(tx);

        log.info("[Transaction][Pending] requestId={} saved", requestId);

        return objectMapper.convertValue(response, PaymentResponseDTO.class);
    }
    @Override
    public PaymentResponseDTO refundPayment(RefundRequestDTO reqDTO)
    {

        RefundVnpayRequest req = objectMapper.convertValue(reqDTO, RefundVnpayRequest.class);

        Provider provider = loadProvider(reqDTO.getMerchantId(), reqDTO.getProvider());
        VnpMap config = objectMapper.convertValue(provider.getProviderExtra(), VnpMap.class);

        String requestId = generateRequestId(req.getRequestId());
        Map<String, Object> params = buildRefundParams(req, requestId, config);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(params, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                vnpayConfig.getQuery(),
                HttpMethod.POST,
                entity,
                Map.class
        );

        PaymentResponseDTO res = new PaymentResponseDTO();
        res.setProvider(getName());
        res.setData(response.getBody());
        return res;
    }

    @Override
    public void handleIpn(Map<String, Object> fields)
    {
        String orderCode = (String) fields.get("vnp_TxnRef");
        String transId = (String) fields.get("vnp_TransactionNo");
        String responseCode = (String) fields.get("vnp_ResponseCode");
        String message = (String) fields.get("vnp_Message");

        Transaction tx = transactionRepository.findByRequestId(orderCode);
        if (tx == null)
            throw new IllegalArgumentException("Transaction not found");

        updateIpnTransaction(tx, transId, responseCode, message, fields);
        transactionRepository.save(tx);
    }

    @Override
    public PaymentResponseDTO query(PaymentQueryDTO reqDTO)
    {

        // Parse request
        QueryRequest queryRequest = objectMapper.convertValue(reqDTO.getData(), QueryRequest.class);

        Transaction transaction = Optional.ofNullable(
                transactionRepository.findByRequestId(queryRequest.getRequestId())
        ).orElseThrow(() -> new EntityNotFoundException("Transaction not found"));

        Provider provider = loadProvider(reqDTO.getMerchantId(), reqDTO.getProvider());
        VnpMap vnpMapConfig = objectMapper.convertValue(provider.getProviderExtra(), VnpMap.class);

        Map<String, Object> meta = transaction.getMetadata();

        //----------------------------------------------------------------------
        // 1. Lấy TransactionDate thật từ metadata giao dịch gốc
        //----------------------------------------------------------------------
        String transactionDate = String.valueOf(queryRequest.getPayDate());
        if (transactionDate == null)
            throw new IllegalStateException("Missing vnp_CreateDate from metadata");

        //----------------------------------------------------------------------
        // 2. Generate CreateDate + RequestId mới
        //----------------------------------------------------------------------
        Calendar cld = Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7"));
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
        String createDate = formatter.format(cld.getTime());
        String requestId = Utils.getRandomNumber(8);

        //----------------------------------------------------------------------
        // 3. Build OrderInfo
        //----------------------------------------------------------------------
        String orderInfo = "Kiem tra ket qua GD OrderId:" + queryRequest.getRequestId();

        //----------------------------------------------------------------------
        // 4. Build raw hashData (đúng thứ tự VNPAY)
        //----------------------------------------------------------------------
        String hashData = String.join("|",
                requestId,
                vnpayConfig.getVersion(),
                "querydr",
                vnpMapConfig.getVnpTmnCode(),
                queryRequest.getRequestId(),
                transactionDate,
                createDate,
                Utils.getClientIp(),
                orderInfo
        );

        //----------------------------------------------------------------------
        // 5. Tạo secure hash
        //----------------------------------------------------------------------
        String secureHash = SignatureUtil.hmacSHA512(vnpMapConfig.getHashSecret(), hashData);

        Map<String, String> body = new HashMap<>();
        body.put(Parameter.VNP_REQUEST_ID, requestId);
        body.put(Parameter.VNP_VERSION, vnpayConfig.getVersion());
        body.put(Parameter.VNP_COMMAND, "querydr");
        body.put(Parameter.VNP_TMN_CODE, vnpMapConfig.getVnpTmnCode());
        body.put(Parameter.VNP_TXN_REF, queryRequest.getRequestId());
        body.put(Parameter.VNP_ORDER_INFO, orderInfo);
        body.put(Parameter.VNP_TRANSACTION_DATE, transactionDate);
        body.put(Parameter.VNP_CREATE_DATE, createDate);
        body.put(Parameter.VNP_IP_ADDR, Utils.getClientIp());
        body.put(Parameter.VNP_SECURE_HASH, secureHash);

        //----------------------------------------------------------------------
        // 7. Gửi JSON request đến VNPAY
        //----------------------------------------------------------------------
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, String>> httpEntity = new HttpEntity<>(body, headers);

        ResponseEntity<Map> res = restTemplate.exchange(
                vnpayConfig.getQuery(),
                HttpMethod.POST,
                httpEntity,
                Map.class
        );

        //----------------------------------------------------------------------
        // 8. Build response trả về
        //----------------------------------------------------------------------
        PaymentResponseDTO dto = new PaymentResponseDTO();
        Map<String, Object> data = res.getBody();
        dto.setProvider(getName());
        dto.setDataOriginal(data);
        if (data.get("vnp_ResponseCode") != null && data.get("vnp_ResponseCode") != "00") {
            Map<String, Object> dataConvert = new HashMap<>();
            dataConvert.put("amount", data.get("vnp_Amount"));
            dataConvert.put("requestId", data.get("vnp_TxnRef"));
            dataConvert.put("responseTime", data.get("vnp_PayDate"));
            dto.setData(dataConvert);
        }
        return dto;
    }

    @Override
    public void handleIpnManual(IpnRequest reqDTO)
    {

        Transaction transaction = transactionRepository.findByRequestId(reqDTO.getRequestId());
        if (transaction == null) {
            throw new EntityNotFoundException("Transaction not found");
        }
        Map<String, Object> data = objectMapper.convertValue(reqDTO.getData(), new TypeReference<Map<String, Object>>() {});
        String message = String.valueOf(data.get("vnp_Message"));
        String stt = generateStatus((String) data.get("vnp_ResponseCode"));
        transaction.setStatus(stt);
        transaction.setMessage(message);
        transaction.setNeedVerify(false);
        transaction.setErrors(message);
        transaction.setStatus(stt);
        transaction.setReturnData(data);
        transactionRepository.save(transaction);
    }
    private String generateStatus(String resultCode)
    {
        if ("00".equals(resultCode)) {
            return Status.SUCCESS;
        }
        return Status.FAILED;
    }
    private Map<String, Object> buildRefundParams(
            RefundVnpayRequest req,
            String requestId,
            VnpMap config
    ) {
        Map<String, Object> params = new HashMap<>();

        String createDate = new SimpleDateFormat("yyyyMMddHHmmss")
                .format(Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7")).getTime());

        String orderInfo = "Hoan tien giao dich: " + req.getTxnRef();

        params.put(Parameter.VNP_REQUEST_ID, requestId);
        params.put(Parameter.VNP_VERSION, vnpayConfig.getVersion());
        params.put(Parameter.VNP_COMMAND, "refund");
        params.put(Parameter.VNP_TMN_CODE, req.getVnpTmnCode());
        params.put(Parameter.VNP_TRANSACTION_TYPE, req.getTranType());
        params.put(Parameter.VNP_TXN_REF, req.getTxnRef());
        params.put(Parameter.VNP_AMOUNT, req.getAmount());
        params.put(Parameter.VNP_ORDER_INFO, orderInfo);
        params.put(Parameter.VNP_TRANSACTION_DATE, req.getTransDate());
        params.put(Parameter.VNP_CREATE_BY, req.getUser());
        params.put(Parameter.VNP_CREATE_DATE, createDate);
        params.put(Parameter.VNP_IP_ADDR, Utils.getClientIp());
        params.put(Parameter.VNP_TRANSACTION_NO, req.getTransactionNo() != null ? req.getTransactionNo() : "");
        String hashData = String.join("|",
                requestId,
                vnpayConfig.getVersion(),
                "refund",
                req.getVnpTmnCode(),
                req.getTranType(),
                req.getTxnRef(),
                req.getAmount().toString(),
                req.getTransactionNo() != null ? req.getTransactionNo() : "",
                req.getTransDate(),
                req.getUser(),
                createDate,
                Utils.getClientIp(),
                orderInfo
        );

        params.put("vnp_SecureHash", SignatureUtil.hmacSHA512(config.getHashSecret(), hashData));

        return params;
    }
    private void validateCreatePayment(VnpayRequest req)
    {
        if (req.getAmount() == null)
            throw new IllegalArgumentException("Amount is required");
    }

    private Provider loadProvider(String merchantId, String provider)
    {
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

    private Map<String, Object> buildSuccessResponse(Map<String, String> params, String redirectUrl)
    {
        Map<String, Object> response = new HashMap<>();
        Map<String, Object> data = new HashMap<>();

        data.put("message", "Success");
        data.put("amount", params.get("amount"));
        data.put("payUrl", redirectUrl);
        data.put("requestId", params.get(Parameter.VNP_TXN_REF));
        response.put("provider", getName());
        response.put("data", data);
        response.put("dataOriginal", objectMapper.convertValue(data, new TypeReference<Map<String, Object>>() {}));

        return response;
    }

    private String buildPaymentUrl(Map<String, String> params, VnpMap config) throws UnsupportedEncodingException
    {
        List<String> fieldNames = new ArrayList<>(params.keySet());
        Collections.sort(fieldNames);

        Map<String, Object> raw = SignatureUtil.buildRawHashStr(fieldNames, params);
        String secureHash = SignatureUtil.hmacSHA512(config.getHashSecret(), raw.get("hashData").toString());

        return vnpayConfig.getCreate()
                + "?"
                + raw.get("query").toString()
                + "&vnp_SecureHash=" + secureHash;
    }

    private void updateIpnTransaction(
            Transaction tx,
            String transId,
            String responseCode,
            String message,
            Map<String, Object> metadata
    ) {
        tx.setStatus("00".equals(responseCode) ? "SUCCESS" : "FAILED");
        tx.setMessage(message);
        tx.setMetadata(metadata);
    }

    private String generateRequestId(String requestId)
    {
        return (requestId == null)
                ? Utils.getRandomNumber(8)
                : requestId + "_" + Utils.getRandomNumber(8);
    }

    private VnpayRequest mapToVnpayRequest(PaymentRequestDTO dto) {
        return objectMapper.convertValue(dto.getData(), VnpayRequest.class);
    }
}
