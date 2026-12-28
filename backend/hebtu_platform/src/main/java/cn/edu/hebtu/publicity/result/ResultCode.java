package cn.edu.hebtu.publicity.result;

import lombok.Getter;

/**
 * 全局统一响应码，和接口文档中的通用状态码保持一致。
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未认证或 Token 失效"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "资源状态冲突"),
    FILE_TOO_LARGE(413, "上传文件过大"),
    UNSUPPORTED_MEDIA_TYPE(415, "文件类型不支持"),
    INTERNAL_ERROR(500, "服务端异常");

    private final int code;

    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
