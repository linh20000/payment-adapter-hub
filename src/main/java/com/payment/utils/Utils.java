package com.payment.utils;

import java.util.Random;

public class Utils {
    public static String getRandomNumber(int len) {
        Random rnd = new Random();
        String chars = "0123456789";
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(rnd.nextInt(chars.length())));
        }
        return sb.toString();
    }
    private static final ThreadLocal<String> clientIp = new ThreadLocal<>();

    public static void setClientIp(String ip) {clientIp.set(ip);}

    public static String getClientIp() {return clientIp.get();}

    public static void clear() {clientIp.remove();}
}
