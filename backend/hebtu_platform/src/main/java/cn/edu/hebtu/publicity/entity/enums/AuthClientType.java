package cn.edu.hebtu.publicity.entity.enums;

import lombok.Getter;

/**
 * Web 登录客户端类型。
 */
@Getter
public enum AuthClientType {

    ADMIN_WEB("/web"),
    USER_WEB("/web"),
    MINI_APP("/mini/home");

    private final String fallbackRoute;

    AuthClientType(String fallbackRoute) {
        this.fallbackRoute = fallbackRoute;
    }
}
