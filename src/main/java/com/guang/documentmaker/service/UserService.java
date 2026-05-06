package com.guang.documentmaker.service;

import com.guang.documentmaker.model.entity.User;
import com.guang.documentmaker.model.vo.LoginUserVO;
import com.mybatisflex.core.service.IService;
import jakarta.servlet.http.HttpServletRequest;

/**
 * @Author L.
 * @Date 2026/5/1 15:24
 * @Description TODO
 * @Version 1.0
 */
public interface UserService extends IService<User> {
    /**
     * 用户注册
     * @param userAccount 用户账户（唯一）
     * @param userPassword 密码
     * @param checkPassword check密码
     * @return 用户id
     */
    long userRegister(String userAccount, String userPassword, String checkPassword);

    /**
     * 用户登录
     * @param userAccount 用户账号
     * @param userPassword 用户密码
     * @param request HttpServletRequest
     * @return 脱敏后的用户登录信息
     */
    LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request);

    /**
     * 获取当前登录用户
     * @param request HttpServletRequest
     * @return 当前登录用户
     */
    User getLoginUser(HttpServletRequest request);

    /**
     * 退出登录
     * @param request HttpServletRequest
     * @return boolean
     */
    boolean userLogout(HttpServletRequest request);

    LoginUserVO getLoginUserVO(User user);
}
