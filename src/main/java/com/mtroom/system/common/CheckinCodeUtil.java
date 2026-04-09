package com.mtroom.system.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

public final class CheckinCodeUtil {

    private static final String CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 5;
    private static final Random RANDOM = new Random();
    private static final DateTimeFormatter MINUTE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static final String SECRET = "MTROOM_CHECKIN_SECRET_2026";

    private CheckinCodeUtil() {
    }

    /**
     * 生成5位随机签到码（基于时间段）
     * 相同时刻生成相同的码（1分钟为一个周期）
     */
    public static String generate(LocalDateTime minuteTime) {
        String minute = minuteTime.format(MINUTE_FORMATTER);
        return generateFromMinute(minute);
    }

    /**
     * 验证签到码（接受当前、前一分钟、后一分钟的码）
     */
    public static boolean verify(String code, LocalDateTime now) {
        if (code == null || code.isBlank()) {
            return false;
        }
        code = code.trim().toUpperCase();
        if (code.length() != CODE_LENGTH) {
            return false;
        }
        
        String currentMinute = now.format(MINUTE_FORMATTER);
        String previousMinute = now.minusMinutes(1).format(MINUTE_FORMATTER);
        String nextMinute = now.plusMinutes(1).format(MINUTE_FORMATTER);

        String currentCode = generateFromMinute(currentMinute);
        String previousCode = generateFromMinute(previousMinute);
        String nextCode = generateFromMinute(nextMinute);

        return code.equals(currentCode) || code.equals(previousCode) || code.equals(nextCode);
    }

    /**
     * 基于时间段生成确定性的随机码
     */
    private static String generateFromMinute(String minute) {
        // 使用 minute + SECRET 作为种子生成随机数
        int seed = (minute + SECRET).hashCode();
        Random random = new Random(seed);
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}