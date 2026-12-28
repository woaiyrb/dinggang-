package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.config.JwtProperties;
import cn.edu.hebtu.publicity.config.WechatMiniProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.AuthDTO;
import cn.edu.hebtu.publicity.entity.dto.WechatBindDTO;
import cn.edu.hebtu.publicity.entity.dto.WechatLoginDTO;
import cn.edu.hebtu.publicity.entity.dto.WechatRegisterDTO;
import cn.edu.hebtu.publicity.entity.enums.AuthClientType;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.entity.pojo.SysRole;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.pojo.SysUser;
import cn.edu.hebtu.publicity.entity.vo.LoginResponseVO;
import cn.edu.hebtu.publicity.entity.vo.LoginUserVO;
import cn.edu.hebtu.publicity.entity.vo.MiniWechatLoginVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.RoleMapper;
import cn.edu.hebtu.publicity.mapper.SystemSettingMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.security.PasswordAttemptLimiter;
import cn.edu.hebtu.publicity.security.SessionSecurityService;
import cn.edu.hebtu.publicity.service.IAuthService;
import cn.edu.hebtu.publicity.service.IMiniBindService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import lombok.Generated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AuthServiceImpl implements IAuthService {
   @Generated
   private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
   private static final String TOKEN_TYPE = "Bearer";
   private static final int ENABLED_STATUS = 1;
   private static final String STUDENT_ROLE_CODE = "STUDENT";
   private static final String WECHAT_CODE_TO_SESSION_URL = "https://api.weixin.qq.com/sns/jscode2session";
   private static final String CHANNEL_MINI = "mini";
   private static final String CHANNEL_KEY = "notification.channel";
   private static final String NON_USER_PASSWORD = (new BCryptPasswordEncoder()).encode(UUID.randomUUID().toString());
   private final AuthMapper authMapper;
   private final UserMapper userMapper;
   private final RoleMapper roleMapper;
   private final TeamMapper teamMapper;
   private final JwtProperties jwtProperties;
   private final BCryptPasswordEncoder passwordEncoder;
   private final WechatMiniProperties wechatMiniProperties;
   private final ObjectMapper objectMapper;
   private final IMiniBindService miniBindService;
   private final SystemSettingMapper systemSettingMapper;
   private final PasswordAttemptLimiter passwordAttemptLimiter;
   private final SessionSecurityService sessionSecurityService;
   private final AuthProperties authProperties;
   private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3L)).build();

   public void handleScanBind(String sceneId, String code) {
      WechatSessionInfo sessionInfo = this.resolveWechatSession(code);
      this.miniBindService.handleScanEvent(sceneId, sessionInfo.openid());
   }

   public LoginResponseVO login(AuthDTO authDTO, AuthClientType clientType) {
      this.validateLoginParam(authDTO);
      AuthUserPO authUser = this.authenticatePassword(authDTO.getUsername().trim(), authDTO.getPassword());
      this.validateEnabled(authUser);
      return this.issueLoginResponse(authUser, clientType);
   }

   public MiniWechatLoginVO wechatLogin(WechatLoginDTO wechatLoginDTO) {
      WechatSessionInfo sessionInfo = this.resolveWechatSession(wechatLoginDTO == null ? null : wechatLoginDTO.getCode());
      String openid = sessionInfo.openid();
      AuthUserPO authUser = this.authMapper.selectAuthUserByOpenid(openid);
      if (authUser == null) {
         return MiniWechatLoginVO.requireBind();
      } else {
         this.validateEnabled(authUser);
         return MiniWechatLoginVO.fromLoginResponse(this.issueLoginResponse(authUser, AuthClientType.MINI_APP));
      }
   }

   public MiniWechatLoginVO bindWechat(WechatBindDTO wechatBindDTO) {
      this.validateWechatBindParam(wechatBindDTO);
      WechatSessionInfo sessionInfo = this.resolveWechatSession(wechatBindDTO.getCode());
      String openid = sessionInfo.openid();
      String unionid = sessionInfo.unionid();
      AuthUserPO boundUser = this.authMapper.selectAuthUserByOpenid(openid);
      if (boundUser != null) {
         if (!boundUser.getUsername().equals(wechatBindDTO.getUsername().trim())) {
            throw new BusinessException(ResultCode.CONFLICT, "该微信已绑定其他账号");
         } else {
            this.validateEnabled(boundUser);
            return MiniWechatLoginVO.fromLoginResponse(this.issueLoginResponse(boundUser, AuthClientType.MINI_APP));
         }
      } else {
         AuthUserPO authUser = this.authenticatePassword(wechatBindDTO.getUsername().trim(), wechatBindDTO.getPassword());
         this.validateEnabled(authUser);

         try {
            int updated = this.authMapper.bindOpenid(authUser.getId(), openid, unionid);
            if (updated == 0) {
               throw new BusinessException(ResultCode.CONFLICT, "该账号已绑定其他微信");
            }
         } catch (DuplicateKeyException var8) {
            throw new BusinessException(ResultCode.CONFLICT, "该微信已绑定其他账号");
         }

         return MiniWechatLoginVO.fromLoginResponse(this.issueLoginResponse(authUser, AuthClientType.MINI_APP));
      }
   }

   public MiniWechatLoginVO bindCurrentWechat(WechatLoginDTO wechatLoginDTO) {
      Long currentUserId = UserContext.requireCurrentUser().getUserId();
      if (currentUserId == null) {
         throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录系统账号");
      } else {
         WechatSessionInfo sessionInfo = this.resolveWechatSession(wechatLoginDTO == null ? null : wechatLoginDTO.getCode());
         String openid = sessionInfo.openid();
         String unionid = sessionInfo.unionid();
         AuthUserPO boundUser = this.authMapper.selectAuthUserByOpenid(openid);
         if (boundUser != null && !boundUser.getId().equals(currentUserId)) {
            throw new BusinessException(ResultCode.CONFLICT, "该微信已绑定其他账号");
         } else if (boundUser != null) {
            this.validateEnabled(boundUser);
            return MiniWechatLoginVO.fromLoginResponse(this.issueLoginResponse(boundUser, AuthClientType.MINI_APP));
         } else {
            AuthUserPO currentUser = this.authMapper.selectAuthUserById(currentUserId);
            if (currentUser == null) {
               throw new BusinessException(ResultCode.UNAUTHORIZED, "当前用户不存在");
            } else {
               this.validateEnabled(currentUser);

               try {
                  int updated = this.authMapper.bindOpenid(currentUserId, openid, unionid);
                  if (updated == 0) {
                     throw new BusinessException(ResultCode.CONFLICT, "该账号已绑定其他微信");
                  }
               } catch (DuplicateKeyException var9) {
                  throw new BusinessException(ResultCode.CONFLICT, "该微信已绑定其他账号");
               }

               return MiniWechatLoginVO.fromLoginResponse(this.issueLoginResponse(currentUser, AuthClientType.MINI_APP));
            }
         }
      }
   }

   public MiniWechatLoginVO registerWechat(WechatRegisterDTO wechatRegisterDTO) {
      this.validateWechatRegisterParam(wechatRegisterDTO);
      WechatSessionInfo sessionInfo = this.resolveWechatSession(wechatRegisterDTO.getCode());
      String openid = sessionInfo.openid();
      String unionid = sessionInfo.unionid();
      if (this.authMapper.selectAuthUserByOpenid(openid) != null) {
         throw new BusinessException(ResultCode.CONFLICT, "该微信已绑定系统账号");
      } else {
         String username = wechatRegisterDTO.getUsername().trim();
         if (this.userMapper.countByUsername(username, (Long)null) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已存在");
         } else {
            String phone = this.normalizeText(wechatRegisterDTO.getPhone());
            if (phone != null && this.userMapper.countByPhone(phone, (Long)null) > 0) {
               throw new BusinessException(ResultCode.CONFLICT, "手机号已存在");
            } else {
               SysRole studentRole = this.roleMapper.selectByCode("STUDENT");
               if (studentRole == null) {
                  throw new BusinessException(ResultCode.INTERNAL_ERROR, "系统未配置实习生角色");
               } else {
                  Long teamId = wechatRegisterDTO.getTeamId();
                  Long regionId = null;
                  if (teamId != null) {
                     SysTeam team = this.teamMapper.selectById(teamId);
                     if (team == null || !Integer.valueOf(1).equals(team.getStatus())) {
                        throw new BusinessException(ResultCode.BAD_REQUEST, "分队不存在或不可用");
                     }

                     regionId = team.getRegionId();
                  }

                  SysUser user = new SysUser();
                  user.setUsername(username);
                  user.setPassword(this.passwordEncoder.encode(wechatRegisterDTO.getPassword().trim()));
                  user.setNickname(wechatRegisterDTO.getNickname().trim());
                  user.setPhone(phone);
                  user.setOpenid(openid);
                  user.setUnionid(unionid);
                  user.setRoleId(studentRole.getId());
                  user.setTeamId(teamId);
                  user.setRegionId(regionId);
                  user.setStatus(1);

                  try {
                     this.userMapper.insert(user);
                     this.userMapper.insertUserRole(user.getId(), studentRole.getId());
                  } catch (DuplicateKeyException var12) {
                     throw new BusinessException(ResultCode.CONFLICT, "用户名、手机号或微信已被使用");
                  }

                  AuthUserPO authUser = this.authMapper.selectAuthUserById(user.getId());
                  return MiniWechatLoginVO.fromLoginResponse(this.issueLoginResponse(authUser, AuthClientType.MINI_APP));
               }
            }
         }
      }
   }

   public void unbindWechat() {
      Long currentUserId = UserContext.requireCurrentUser().getUserId();
      if (currentUserId == null) {
         throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
      } else {
         this.authMapper.unbindOpenid(currentUserId);
      }
   }

   public LoginUserVO me(AuthClientType clientType) {
      CurrentUser currentUser = UserContext.requireCurrentUser();
      if (currentUser.getUserId() == null) {
         throw new BusinessException(ResultCode.UNAUTHORIZED);
      } else {
         AuthUserPO authUser = this.authMapper.selectAuthUserById(currentUser.getUserId());
         if (authUser == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "当前用户不存在");
         } else {
            this.validateEnabled(authUser);
            return this.buildLoginUser(authUser, clientType);
         }
      }
   }

   public void logout() {
      try {
         CurrentUser current = (CurrentUser)UserContext.getCurrentUser().orElse(null);
         if (current != null && StringUtils.hasText(current.getToken())) {
            this.sessionSecurityService.revoke(current.getToken());
         } else if (this.authProperties.isEnabled()) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
         }
      } finally {
         UserContext.clear();
      }

   }

   private void validateLoginParam(AuthDTO authDTO) {
      if (authDTO == null) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "登录参数不能为空");
      } else if (!StringUtils.hasText(authDTO.getUsername())) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "用户名不能为空");
      } else if (!StringUtils.hasText(authDTO.getPassword())) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "密码不能为空");
      }
   }

   private void validateWechatBindParam(WechatBindDTO wechatBindDTO) {
      if (wechatBindDTO == null) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "绑定参数不能为空");
      } else if (!StringUtils.hasText(wechatBindDTO.getUsername())) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "用户名不能为空");
      } else if (!StringUtils.hasText(wechatBindDTO.getPassword())) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "密码不能为空");
      }
   }

    private void validateWechatRegisterParam(WechatRegisterDTO wechatRegisterDTO) {
        if (wechatRegisterDTO == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "注册参数不能为空");
        }
        if (!StringUtils.hasText(wechatRegisterDTO.getUsername())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户名不能为空");
        }
        PasswordPolicy.validate(wechatRegisterDTO.getPassword());
        if (!StringUtils.hasText(wechatRegisterDTO.getNickname())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "昵称不能为空");
        }
    }

   private String normalizeText(String text) {
      return !StringUtils.hasText(text) ? null : text.trim();
   }

   private LoginResponseVO issueLoginResponse(AuthUserPO authUser, AuthClientType clientType) {
      this.authMapper.updateLastLoginTime(authUser.getId());
      Long expiresIn = this.jwtProperties.getExpiresIn();
      String token = this.sessionSecurityService.issueToken(authUser, Duration.ofSeconds(expiresIn));
      return LoginResponseVO.builder().token(token).tokenType("Bearer").expiresIn(expiresIn).user(this.buildLoginUser(authUser, clientType)).build();
   }

   private void validateEnabled(AuthUserPO authUser) {
      if (!Integer.valueOf(1).equals(authUser.getUserStatus())) {
         throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用");
      } else if (!Integer.valueOf(1).equals(authUser.getRoleStatus())) {
         throw new BusinessException(ResultCode.FORBIDDEN, "账号角色不可用");
      }
   }

    private WechatSessionInfo resolveWechatSession(String code) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "微信登录 code 不能为空");
        }
        if (!StringUtils.hasText(wechatMiniProperties.getAppId())
            || !StringUtils.hasText(wechatMiniProperties.getAppSecret())) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "微信小程序 AppID/AppSecret 未配置");
        }

        URI uri = URI.create(WECHAT_CODE_TO_SESSION_URL
            + "?appid=" + encode(wechatMiniProperties.getAppId())
            + "&secret=" + encode(wechatMiniProperties.getAppSecret())
            + "&js_code=" + encode(code.trim())
            + "&grant_type=authorization_code");
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(6)).GET().build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode body = objectMapper.readTree(response.body());
            if (body.hasNonNull("errcode") && body.get("errcode").asInt() != 0) {
                int errcode = body.get("errcode").asInt();
                String message = body.hasNonNull("errmsg") ? body.get("errmsg").asText() : "code2Session failed";
                log.warn("WeChat mini code2Session failed, errcode={}, errmsg={}", errcode, message);
                if (errcode == 40029 || errcode == 40163) {
                    throw new BusinessException(
                        ResultCode.UNAUTHORIZED,
                        "微信登录已失效，请重新登录"
                    );
                }
                if (errcode == -1) {
                    throw new BusinessException(ResultCode.UNAUTHORIZED, "微信登录失败：微信服务繁忙，请稍后重试");
                }
                throw new BusinessException(ResultCode.UNAUTHORIZED, "微信登录失败：" + message);
            }
            String openid = body.hasNonNull("openid") ? body.get("openid").asText() : "";
            if (!StringUtils.hasText(openid)) {
                throw new BusinessException(ResultCode.UNAUTHORIZED, "微信登录失败：未返回 openid");
            }
            String unionid = body.hasNonNull("unionid") ? body.get("unionid").asText() : null;
            return new WechatSessionInfo(openid, unionid);
        } catch (java.net.http.HttpTimeoutException ex) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR.getCode(), "微信登录超时，请稍后重试", ex);
        } catch (IOException ex) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR.getCode(), "微信服务暂时不可用，请稍后重试", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ResultCode.INTERNAL_ERROR.getCode(), "微信登录失败：请求中断", ex);
        }
    }

   private String encode(String value) {
      return URLEncoder.encode(value, StandardCharsets.UTF_8);
   }

   private AuthUserPO authenticatePassword(String username, String rawPassword) {
      AuthUserPO authUser = this.authMapper.selectAuthUserByUsername(username);

      try (PasswordAttemptLimiter.Attempt attempt = this.passwordAttemptLimiter.acquire(authUser == null ? null : authUser.getId(), username)) {
         if (authUser == null) {
            this.passwordEncoder.matches(rawPassword, NON_USER_PASSWORD);
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
         } else if (!this.matchPassword(rawPassword, authUser.getPassword())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
         } else {
            attempt.succeeded();
            return authUser;
         }
      }
   }

   private boolean matchPassword(String rawPassword, String storedPassword) {
      if (StringUtils.hasText(rawPassword) && StringUtils.hasText(storedPassword)) {
         String cleanStoredPassword = storedPassword.trim();
         if (!this.isBcryptPassword(cleanStoredPassword)) {
            log.warn("检测到非 bcrypt 格式密码，拒绝登录，请联系管理员重置密码");
            return false;
         } else {
            return this.passwordEncoder.matches(rawPassword, cleanStoredPassword);
         }
      } else {
         return false;
      }
   }

   private boolean isBcryptPassword(String storedPassword) {
      return storedPassword.startsWith("$2a$") || storedPassword.startsWith("$2b$") || storedPassword.startsWith("$2y$");
   }

   private LoginUserVO buildLoginUser(AuthUserPO authUser, AuthClientType clientType) {
      String channel = this.systemSettingMapper.selectValueByKey("notification.channel");
      boolean wechatBound;
      if ("mini".equals(channel)) {
         wechatBound = StringUtils.hasText(authUser.getOpenid());
      } else {
         wechatBound = StringUtils.hasText(authUser.getOaOpenid());
      }

      return LoginUserVO.builder().id(authUser.getId()).username(authUser.getUsername()).nickname(authUser.getNickname()).avatarUrl(authUser.getAvatarUrl()).roleCode(authUser.getRoleCode()).roleName(authUser.getRoleName()).teamId(authUser.getTeamId()).teamName(authUser.getTeamName()).defaultRoute(this.resolveDefaultRoute(authUser.getDefaultRoute(), clientType)).wechatBound(wechatBound).notificationChannel(channel).build();
   }

   private String resolveDefaultRoute(String defaultRoute, AuthClientType clientType) {
      if (StringUtils.hasText(defaultRoute)) {
         return defaultRoute.trim();
      } else {
         AuthClientType safeClientType = clientType == null ? AuthClientType.ADMIN_WEB : clientType;
         return safeClientType.getFallbackRoute();
      }
   }

   @Generated
   public AuthServiceImpl(final AuthMapper authMapper, final UserMapper userMapper, final RoleMapper roleMapper, final TeamMapper teamMapper, final JwtProperties jwtProperties, final BCryptPasswordEncoder passwordEncoder, final WechatMiniProperties wechatMiniProperties, final ObjectMapper objectMapper, final IMiniBindService miniBindService, final SystemSettingMapper systemSettingMapper, final PasswordAttemptLimiter passwordAttemptLimiter, final SessionSecurityService sessionSecurityService, final AuthProperties authProperties) {
      this.authMapper = authMapper;
      this.userMapper = userMapper;
      this.roleMapper = roleMapper;
      this.teamMapper = teamMapper;
      this.jwtProperties = jwtProperties;
      this.passwordEncoder = passwordEncoder;
      this.wechatMiniProperties = wechatMiniProperties;
      this.objectMapper = objectMapper;
      this.miniBindService = miniBindService;
      this.systemSettingMapper = systemSettingMapper;
      this.passwordAttemptLimiter = passwordAttemptLimiter;
      this.sessionSecurityService = sessionSecurityService;
      this.authProperties = authProperties;
   }

   private static record WechatSessionInfo(String openid, String unionid) {
   }
}
