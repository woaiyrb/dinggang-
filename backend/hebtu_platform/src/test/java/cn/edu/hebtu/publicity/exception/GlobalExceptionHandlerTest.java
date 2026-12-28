package cn.edu.hebtu.publicity.exception;

import static org.assertj.core.api.Assertions.assertThat;

import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.result.ResultCode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler globalExceptionHandler = new GlobalExceptionHandler();

    @Test
    void handleBusinessExceptionShouldReturnBusinessCode() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/test");
        BusinessException exception = new BusinessException(ResultCode.FORBIDDEN, "无权限操作");

        ResponseEntity<Result<Void>> response =
            globalExceptionHandler.handleBusinessException(exception, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(ResultCode.FORBIDDEN.getCode());
        assertThat(response.getBody().getMessage()).isEqualTo("无权限操作");
    }
}
