package com.payment.utils;

import com.payment.config.VnpayConfig;
import com.payment.dto.momo.MomoMap;
import com.payment.dto.vnpay.VnpMap;
import com.payment.dto.vnpay.VnpayRequest;
import com.payment.entity.Transaction;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

@Slf4j
public class SignatureUtil {
    public static String hmacSHA256(String secretKey, String data) {
        try {
            Mac sha256_HMAC = Mac.getInstance("HmacSHA256");
            SecretKeySpec secret_key = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            sha256_HMAC.init(secret_key);
            byte[] macData = sha256_HMAC.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(2 * macData.length);
            for (byte b : macData) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new RuntimeException("Failed to calculate HMAC SHA256", ex);
        }
    }

    public static String buildRawDataForCreate(String partnerCode, String accessKey, String requestId,
                                               String amount, String orderId, String orderInfo,
                                               String redirectUrl, String ipnUrl, String extraData, String requestType) {
        StringBuilder sb = new StringBuilder();
        sb.append(Parameter.ACCESS_KEY).append("=").append(accessKey).append("&");
        sb.append(Parameter.AMOUNT).append("=").append(amount).append("&");
        sb.append(Parameter.EXTRA_DATA).append("=").append(extraData).append("&");
        sb.append(Parameter.IPN_URL).append("=").append(ipnUrl).append("&");
        sb.append(Parameter.ORDER_ID).append("=").append(orderId).append("&");
        sb.append(Parameter.ORDER_INFO).append("=").append(orderInfo).append("&");
        sb.append(Parameter.PARTNER_CODE).append("=").append(partnerCode).append("&");
        sb.append(Parameter.REDIRECT_URL).append("=").append(redirectUrl).append("&");
        sb.append(Parameter.REQUEST_ID).append("=").append(requestId).append("&");
        sb.append(Parameter.REQUEST_TYPE).append("=").append(requestType);
        return sb.toString();
    }

    public static String buildRawDataForRefund(String accessKey, String amount, String description,String orderId,String partnerCode,
                                               String requestId, String transId) {
        String sb = new StringBuilder()
                .append(Parameter.ACCESS_KEY).append("=").append(accessKey).append("&")
                .append(Parameter.AMOUNT).append("=").append(amount).append("&")
                .append(Parameter.DESCRIPTION).append("=").append(description).append("&")
                .append(Parameter.ORDER_ID).append("=").append(orderId).append("&")
                .append(Parameter.PARTNER_CODE).append("=").append(partnerCode).append("&")
                .append(Parameter.REQUEST_ID).append("=").append(requestId).append("&")
                .append(Parameter.TRANS_ID).append("=").append(transId)
                .toString();
        LogUtils.info("[RefundRequest] rawData: " + sb);
        return sb;
    }


    public static String buildRawDataForIpn(
            long amount,
            String extraData,
            String message,
            String orderId,
            String orderInfo,
            String orderType,
            String partnerCode,
            String payType,
            String requestId,
            long responseTime,
            int resultCode,
            long transId
    ) {
        StringBuilder raw = new StringBuilder();
        raw.append(Parameter.AMOUNT).append("=").append(amount).append("&")
                .append(Parameter.EXTRA_DATA).append("=").append(extraData != null ? extraData : "").append("&")
                .append(Parameter.MESSAGE).append("=").append(message != null ? message : "").append("&")
                .append(Parameter.ORDER_ID).append("=").append(orderId).append("&")
                .append(Parameter.ORDER_INFO).append("=").append(orderInfo != null ? orderInfo : "").append("&")
                .append(Parameter.ORDER_TYPE).append("=").append(orderType != null ? orderType : "").append("&")
                .append(Parameter.PARTNER_CODE).append("=").append(partnerCode).append("&")
                .append(Parameter.PAY_TYPE).append("=").append(payType != null ? payType : "").append("&")
                .append(Parameter.REQUEST_ID).append("=").append(requestId).append("&")
                .append(Parameter.RESPONSE_TIME).append("=").append(responseTime).append("&")
                .append(Parameter.RESULT_CODE).append("=").append(resultCode).append("&")
                .append(Parameter.TRANS_ID).append("=").append(transId);
        return raw.toString();
    }
    public static Map<String, String> buildVnpParams(VnpayRequest vnpayRequest, VnpayConfig vnpayConfig, String txnRef, VnpMap vnpMap) {
        Map<String, String> params = new HashMap<>();

        params.put(Parameter.VNP_VERSION, Optional.ofNullable(vnpayConfig.getVersion()).orElse("2.1.0"));
        params.put(Parameter.VNP_COMMAND, Optional.ofNullable(vnpayRequest.getVnpCommand()).orElse("pay"));
        params.put(Parameter.VNP_TMN_CODE, vnpMap.getVnpTmnCode());

        long amount = Long.parseLong(vnpayRequest.getAmount()) * 100L;
        params.put(Parameter.VNP_AMOUNT, String.valueOf(amount));

        params.put(Parameter.VNP_CURR_CODE, Optional.ofNullable(vnpayConfig.getCurrentcode()).orElse("VND"));
        if (vnpayRequest.getBankCode() != null) params.put(Parameter.VNP_BANK_CODE, vnpayRequest.getBankCode());

        params.put(Parameter.VNP_TXN_REF, txnRef);
        params.put(Parameter.VNP_ORDER_INFO, vnpayRequest.getOrderInfo().replace("#", ""));
        params.put(Parameter.VNP_ORDER_TYPE, Optional.ofNullable(vnpayRequest.getOrderType()).orElse("other"));
        params.put(Parameter.VNP_LOCALE, Optional.ofNullable(vnpayRequest.getLocale()).orElse(vnpayConfig.getLocale()));
        params.put(Parameter.VNP_RETURN_URL, vnpMap.getCallbackUrl());
        params.put(Parameter.VNP_IP_ADDR, Optional.ofNullable(vnpayRequest.getIpAddress()).orElse(
                Optional.ofNullable(Utils.getClientIp()).orElse("")
        ));
        Calendar cld = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
        formatter.setTimeZone(cld.getTimeZone());
        params.put(Parameter.VNP_CREATE_DATE, formatter.format(cld.getTime()));
        cld.add(Calendar.MINUTE, 15);
        params.put(Parameter.VNP_EXPIRE_DATE, formatter.format(cld.getTime()));
        log.info("[Params]: " + params);
        return params;
    }
    public static Map<String, Object> buildRawHashStr(List<String> fieldNames, Map<String, String> params) {
        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        Iterator<String> itr = fieldNames.iterator();
        while (itr.hasNext()) {
            String fieldName = itr.next();
            String fieldValue = params.get(fieldName);
            if ((fieldValue != null) && (!fieldValue.isEmpty())) {

                hashData.append(fieldName);
                hashData.append('=');
                hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII));
                query.append('=');
                query.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                if (itr.hasNext()) {
                    query.append('&');
                    hashData.append('&');
                }
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("hashData", hashData.toString());
        result.put("query", query.toString());
        return result;
    }

    public static String hmacSHA512(final String key, final String data) {
        try {
            if (key == null || data == null) throw new NullPointerException();

            final Mac hmac512 = Mac.getInstance("HmacSHA512");

            final SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
            hmac512.init(secretKey);

            byte[] dataBytes = data.getBytes(StandardCharsets.UTF_8);
            byte[] result = hmac512.doFinal(dataBytes);

            StringBuilder sb = new StringBuilder(2 * result.length);
            for (byte b : result) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();

        } catch (Exception ex) {
            ex.printStackTrace();
            return "";
        }
    }

    public static String buildRawDataMomoForQuery(Transaction transaction, MomoMap provider) {
        Map<String, Object> metadata = transaction.getMetadata();
        String sb = new StringBuilder()
                .append(Parameter.ACCESS_KEY).append("=").append(provider.getAccessKey()).append("&")
                .append(Parameter.ORDER_ID).append("=").append(metadata.get(Parameter.ORDER_ID)).append("&")
                .append(Parameter.PARTNER_CODE).append("=").append(provider.getPartnerCode()).append("&")
                .append(Parameter.REQUEST_ID).append("=").append(transaction.getRequestId())
                .toString();
        return sb;
    }
}
