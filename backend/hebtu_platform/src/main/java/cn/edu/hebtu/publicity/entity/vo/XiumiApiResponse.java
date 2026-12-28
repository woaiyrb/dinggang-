package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response shape required by Xiumi sync callbacks.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class XiumiApiResponse<T> {

    private Integer code;

    private String msg;

    private T data;

    public static XiumiApiResponse<Void> success() {
        return new XiumiApiResponse<>(0, "success", null);
    }

    public static <T> XiumiApiResponse<T> success(T data) {
        return new XiumiApiResponse<>(0, "success", data);
    }
}
