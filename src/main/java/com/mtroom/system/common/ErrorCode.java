package com.mtroom.system.common;

import lombok.Getter;

@Getter
public enum ErrorCode {
    PARAM_INVALID(40001, "参数校验失败"),
    TIME_INVALID(40002, "时间范围非法"),
    UNAUTHORIZED(40101, "未登录或Token失效"),
    FORBIDDEN(40301, "无权限访问"),
    ACCOUNT_BLACKLISTED(40302, "账号已被拉黑"),
    NOT_FOUND(40401, "资源不存在"),
    CONFLICT_TIME(40901, "预约时间冲突"),
    ROOM_UNAVAILABLE(40902, "会议室不可预约"),
    CANNOT_CANCEL(40903, "会议开始后不可取消"),
    SYSTEM_ERROR(50000, "系统内部错误");

    private final Integer code;
    private final String message;

    ErrorCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
