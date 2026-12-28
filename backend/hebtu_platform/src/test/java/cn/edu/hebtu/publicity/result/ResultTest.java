package cn.edu.hebtu.publicity.result;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ResultTest {

    @Test
    void successShouldWrapData() {
        Result<String> result = Result.success("ok");

        assertThat(result.getCode()).isEqualTo(ResultCode.SUCCESS.getCode());
        assertThat(result.getMessage()).isEqualTo(ResultCode.SUCCESS.getMessage());
        assertThat(result.getData()).isEqualTo("ok");
        assertThat(result.getTimestamp()).isNotNull();
    }

    @Test
    void failShouldUseGivenCodeAndMessage() {
        Result<Void> result = Result.fail(ResultCode.UNAUTHORIZED);

        assertThat(result.getCode()).isEqualTo(ResultCode.UNAUTHORIZED.getCode());
        assertThat(result.getMessage()).isEqualTo(ResultCode.UNAUTHORIZED.getMessage());
        assertThat(result.getData()).isNull();
        assertThat(result.getTimestamp()).isNotNull();
    }
}
