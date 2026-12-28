package cn.edu.hebtu.publicity.interceptor;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.security.SessionSecurityService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Principal;
import lombok.Generated;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

@Component
public class UserContextInterceptor implements AsyncHandlerInterceptor {
   private static final String BEARER_PREFIX = "Bearer ";
   private final AuthProperties authProperties;
   private final SessionSecurityService sessionSecurityService;

   public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
      UserContext.clear();
      if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
         return true;
      } else if (this.authProperties.isEnabled()) {
         String token = this.resolveBearerToken(request.getHeader("Authorization"));
         if (!StringUtils.hasText(token)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
         } else {
            UserContext.set(this.sessionSecurityService.authenticate(token));
            return true;
         }
      } else {
         CurrentUser currentUser = CurrentUser.builder().userId(this.resolveLong(request.getAttribute("currentUserId"))).username(this.resolveUsername(request)).roleCode(this.resolveString(request.getAttribute("currentRoleCode"))).teamId(this.resolveLong(request.getAttribute("currentTeamId"))).regionId(this.resolveLong(request.getAttribute("currentRegionId"))).build();
         if (!currentUser.hasIdentity()) {
            currentUser = this.buildDefaultUser();
         }

         UserContext.set(currentUser);
         return true;
      }
   }

   public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
      UserContext.clear();
   }

   public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response, Object handler) {
      UserContext.clear();
   }

   private String resolveBearerToken(String authorization) {
      if (!StringUtils.hasText(authorization)) {
         return null;
      } else {
         String value = authorization.trim();
         if (!value.startsWith("Bearer ")) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "Authorization 请求头格式错误");
         } else {
            String token = value.substring("Bearer ".length()).trim();
            if (!StringUtils.hasText(token)) {
               throw new BusinessException(ResultCode.UNAUTHORIZED, "Authorization Token 不能为空");
            } else {
               return token;
            }
         }
      }
   }

   private CurrentUser buildDefaultUser() {
      AuthProperties.DefaultUser defaultUser = this.authProperties.getDefaultUser();
      return defaultUser == null ? CurrentUser.builder().build() : CurrentUser.builder().userId(defaultUser.getUserId()).username(this.resolveString(defaultUser.getUsername())).roleCode(this.resolveString(defaultUser.getRoleCode())).teamId(defaultUser.getTeamId()).regionId(defaultUser.getRegionId()).build();
   }

   private String resolveUsername(HttpServletRequest request) {
      String username = this.resolveString(request.getAttribute("currentUsername"));
      if (username != null) {
         return username;
      } else {
         Principal principal = request.getUserPrincipal();
         return principal == null ? null : this.resolveString(principal.getName());
      }
   }

   private String resolveString(Object value) {
      if (value == null) {
         return null;
      } else {
         String text = value.toString().trim();
         return StringUtils.hasText(text) ? text : null;
      }
   }

   private Long resolveLong(Object value) {
      if (value == null) {
         return null;
      } else if (value instanceof Number) {
         Number number = (Number)value;
         return number.longValue();
      } else {
         String text = this.resolveString(value);
         if (text == null) {
            return null;
         } else {
            try {
               return Long.parseLong(text);
            } catch (NumberFormatException exception) {
               throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "用户身份信息格式错误", exception);
            }
         }
      }
   }

   @Generated
   public UserContextInterceptor(final AuthProperties authProperties, final SessionSecurityService sessionSecurityService) {
      this.authProperties = authProperties;
      this.sessionSecurityService = sessionSecurityService;
   }
}
