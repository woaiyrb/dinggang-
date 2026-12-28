package cn.edu.hebtu.publicity.exception;

import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Objects;
import lombok.Generated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {
   @Generated
   private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

   @ExceptionHandler({BusinessException.class})
   public ResponseEntity<Result<Void>> handleBusinessException(BusinessException exception, HttpServletRequest request) {
      log.warn("业务异常: uri={}, code={}, message={}", new Object[]{request.getRequestURI(), exception.getCode(), exception.getMessage()});
      return this.buildResponse(exception.getCode(), exception.getMessage());
   }

   @ExceptionHandler({MethodArgumentNotValidException.class})
   public ResponseEntity<Result<Void>> handleMethodArgumentNotValidException(MethodArgumentNotValidException exception, HttpServletRequest request) {
      String message = (String)exception.getBindingResult().getFieldErrors().stream().findFirst().map((error) -> {
         String var10000 = error.getField();
         return var10000 + ": " + error.getDefaultMessage();
      }).orElse(ResultCode.BAD_REQUEST.getMessage());
      log.warn("请求体参数校验失败: uri={}, message={}", request.getRequestURI(), message);
      return this.buildResponse(ResultCode.BAD_REQUEST, message);
   }

   @ExceptionHandler({BindException.class})
   public ResponseEntity<Result<Void>> handleBindException(BindException exception, HttpServletRequest request) {
      String message = (String)exception.getBindingResult().getFieldErrors().stream().findFirst().map((error) -> {
         String var10000 = error.getField();
         return var10000 + ": " + error.getDefaultMessage();
      }).orElse(ResultCode.BAD_REQUEST.getMessage());
      log.warn("请求参数绑定失败: uri={}, message={}", request.getRequestURI(), message);
      return this.buildResponse(ResultCode.BAD_REQUEST, message);
   }

   @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
   public ResponseEntity<Result<Void>> handleBadRequestException(Exception exception, HttpServletRequest request) {
      log.warn("请求参数错误: uri={}, message={}", request.getRequestURI(), exception.getMessage());
      return this.buildResponse(ResultCode.BAD_REQUEST);
   }

   @ExceptionHandler({HttpRequestMethodNotSupportedException.class})
   public ResponseEntity<Result<Void>> handleMethodNotSupportedException(HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
      String message = "请求方法不支持: " + exception.getMethod();
      log.warn("请求方法不支持: uri={}, method={}", request.getRequestURI(), exception.getMethod());
      return this.buildResponse(ResultCode.BAD_REQUEST, message);
   }

   @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
   public ResponseEntity<Result<Void>> handleNotFoundException(Exception exception, HttpServletRequest request) {
      log.warn("资源不存在: uri={}, message={}", request.getRequestURI(), exception.getMessage());
      return this.buildResponse(ResultCode.NOT_FOUND);
   }

   @ExceptionHandler({HttpMediaTypeNotSupportedException.class})
   public ResponseEntity<Result<Void>> handleMediaTypeNotSupportedException(HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
      log.warn("媒体类型不支持: uri={}, message={}", request.getRequestURI(), exception.getMessage());
      return this.buildResponse(ResultCode.UNSUPPORTED_MEDIA_TYPE);
   }

   @ExceptionHandler({MaxUploadSizeExceededException.class})
   public ResponseEntity<Result<Void>> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException exception, HttpServletRequest request) {
      log.warn("上传文件过大: uri={}, message={}", request.getRequestURI(), exception.getMessage());
      return this.buildResponse(ResultCode.FILE_TOO_LARGE);
   }

   @ExceptionHandler({Exception.class})
   public ResponseEntity<Result<Void>> handleException(Exception exception, HttpServletRequest request) {
      log.error("系统异常: uri={}", request.getRequestURI(), exception);
      return this.buildResponse(ResultCode.INTERNAL_ERROR, "服务端异常，请稍后重试");
   }

   private ResponseEntity<Result<Void>> buildResponse(ResultCode resultCode) {
      return this.buildResponse(resultCode.getCode(), resultCode.getMessage());
   }

   private ResponseEntity<Result<Void>> buildResponse(ResultCode resultCode, String message) {
      return this.buildResponse(resultCode.getCode(), message);
   }

   private ResponseEntity<Result<Void>> buildResponse(int code, String message) {
      return ResponseEntity.status(this.resolveHttpStatus(code)).body(Result.fail(code, (String)Objects.requireNonNullElse(message, ResultCode.INTERNAL_ERROR.getMessage())));
   }

   private HttpStatus resolveHttpStatus(int code) {
      HttpStatus var10000;
      switch (code) {
         case 400:
            var10000 = HttpStatus.BAD_REQUEST;
            break;
         case 401:
            var10000 = HttpStatus.UNAUTHORIZED;
            break;
         case 402:
         case 405:
         case 406:
         case 407:
         case 408:
         case 410:
         case 411:
         case 412:
         case 414:
         case 416:
         case 417:
         case 418:
         case 419:
         case 420:
         case 421:
         case 422:
         case 423:
         case 424:
         case 425:
         case 426:
         case 427:
         case 428:
         default:
            var10000 = HttpStatus.INTERNAL_SERVER_ERROR;
            break;
         case 403:
            var10000 = HttpStatus.FORBIDDEN;
            break;
         case 404:
            var10000 = HttpStatus.NOT_FOUND;
            break;
         case 409:
            var10000 = HttpStatus.CONFLICT;
            break;
         case 413:
            var10000 = HttpStatus.PAYLOAD_TOO_LARGE;
            break;
         case 415:
            var10000 = HttpStatus.UNSUPPORTED_MEDIA_TYPE;
            break;
         case 429:
            var10000 = HttpStatus.TOO_MANY_REQUESTS;
      }

      return var10000;
   }
}
