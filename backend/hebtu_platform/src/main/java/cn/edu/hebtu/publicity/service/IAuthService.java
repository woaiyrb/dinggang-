package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.AuthDTO;
import cn.edu.hebtu.publicity.entity.dto.WechatBindDTO;
import cn.edu.hebtu.publicity.entity.dto.WechatLoginDTO;
import cn.edu.hebtu.publicity.entity.dto.WechatRegisterDTO;
import cn.edu.hebtu.publicity.entity.enums.AuthClientType;
import cn.edu.hebtu.publicity.entity.vo.LoginResponseVO;
import cn.edu.hebtu.publicity.entity.vo.LoginUserVO;
import cn.edu.hebtu.publicity.entity.vo.MiniWechatLoginVO;

/**
 * Web 端认证服务。
 */
public interface IAuthService {

    /**
     * 账号密码登录。
     *
     * @param authDTO 登录请求参数
     * @param clientType 登录客户端
     * @return 登录成功后的 Token 与用户信息
     */
    LoginResponseVO login(AuthDTO authDTO, AuthClientType clientType);

    /**
     * WeChat mini program login by wx.login code.
     *
     * @param wechatLoginDTO login request containing wx.login code
     * @return token response or bind-required marker
     */
    MiniWechatLoginVO wechatLogin(WechatLoginDTO wechatLoginDTO);

    /**
     * Bind WeChat openid to an existing system account.
     *
     * @param wechatBindDTO bind request
     * @return login response after binding
     */
    MiniWechatLoginVO bindWechat(WechatBindDTO wechatBindDTO);

    /**
     * Bind current logged-in user to WeChat openid.
     *
     * @param wechatLoginDTO request containing wx.login code
     * @return login response after binding
     */
    MiniWechatLoginVO bindCurrentWechat(WechatLoginDTO wechatLoginDTO);

    /**
     * 注册实习生账号，并绑定当前微信。
     *
     * @param wechatRegisterDTO register request
     * @return login response after registration
     */
    MiniWechatLoginVO registerWechat(WechatRegisterDTO wechatRegisterDTO);

    /**
     * 解绑当前用户的微信 openid。
     */
    void unbindWechat();

    void handleScanBind(String sceneId, String code);

    /**
     * 获取当前登录用户信息。
     *
     * @param clientType 当前客户端
     * @return 当前用户信息
     */
    LoginUserVO me(AuthClientType clientType);

    /**
     * 退出登录。
     */
    void logout();
}
