package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.result.ResultCode;
import java.nio.charset.StandardCharsets;

final class PasswordPolicy {
    private PasswordPolicy() {}

    static String validate(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.codePointCount(0, value.length()) < 6 || value.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "密码至少 6 位且不能超过 72 字节");
        }
        return value;
    }
}
