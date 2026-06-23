package com.payment.utils;

import com.payment.entity.Transaction;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public class TransactionUtils {

    public static void addQueryAttempt(Transaction tx, String status, Map<String, Object> message) {
        if (tx.getQueryAttempts() == null) {
            tx.setQueryAttempts(new LinkedHashMap<>());
        }

        int attemptNumber = tx.getVerifyCount() + 1;

        Map<String, Object> attempt = new LinkedHashMap<>();
        attempt.put("attempt", attemptNumber);
        attempt.put("status", status);
        attempt.put("message", message);
        attempt.put("timestamp", LocalDateTime.now().toString());

        tx.getQueryAttempts().put("attempt_" + attemptNumber, attempt);

        tx.setVerifyCount(attemptNumber);
    }
}