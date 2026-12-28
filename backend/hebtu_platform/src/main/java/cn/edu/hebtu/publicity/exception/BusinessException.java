package cn.edu.hebtu.publicity.exception;

import cn.edu.hebtu.publicity.result.ResultCode;
import lombok.Getter;

/**
 * 业务异常，由全局异常处理器统一转换成接口响应。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(String message) {
        this(ResultCode.BAD_REQUEST.getCode(), message);
    }

    public BusinessException(ResultCode resultCode) {
        this(resultCode.getCode(), resultCode.getMessage());
    }

    public BusinessException(ResultCode resultCode, String message) {
        this(resultCode.getCode(), message);
    }

    public BusinessException(ResultCode resultCode, String message, Throwable cause) {
        this(resultCode.getCode(), message, cause);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(int code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }
}
