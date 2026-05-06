package com.guang.documentmaker.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * @Author L.
 * @Date 2026/5/1 15:18
 * @Description TODO
 * @Version 1.0
 */
@Data
public class UserLoginRequest implements Serializable {
    private String userAccount;
    private String userPassword;
}
