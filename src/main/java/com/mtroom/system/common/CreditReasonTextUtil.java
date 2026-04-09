package com.mtroom.system.common;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CreditReasonTextUtil {

    private static final Pattern BRACKET_CODE_PATTERN = Pattern.compile("【([A-Z_]+)】");

    private static final Map<String, String> REASON_MAP = Map.ofEntries(
            Map.entry("NO_SHOW", "未签到（爽约）"),
            Map.entry("LATE_CHECKIN", "超过签到时间签到"),
            Map.entry("OVERTIME_USE", "超时占用"),
            Map.entry("UNAUTHORIZED_USER", "非预约人员使用"),
            Map.entry("UNAPPROVED_USE", "未预约/未审批使用"),
            Map.entry("OVER_CAPACITY", "超人数使用"),
            Map.entry("GOOD_CREDIT", "良好守约"),
            Map.entry("ACTIVE_COOPERATION", "积极配合管理"),
            Map.entry("SPECIAL_REWARD", "特殊奖励"),
            Map.entry("WEEKLY_RECOVERY", "每周自动恢复"),
            Map.entry("OTHER", "其他")
    );

    private CreditReasonTextUtil() {
    }

    public static String toDisplayText(String reasonType) {
        if (reasonType == null || reasonType.isBlank()) {
            return "其他";
        }
        return REASON_MAP.getOrDefault(reasonType, reasonType);
    }

    public static String normalizeNotificationContent(String content) {
        if (content == null || content.isBlank()) {
            return content;
        }
        Matcher matcher = BRACKET_CODE_PATTERN.matcher(content);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String code = matcher.group(1);
            String replacement = "【" + toDisplayText(code) + "】";
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }
}
