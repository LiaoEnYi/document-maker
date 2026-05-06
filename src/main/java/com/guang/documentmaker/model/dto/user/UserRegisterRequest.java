package com.guang.documentmaker.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * @Author L.
 * @Date 2026/5/1 15:19
 * @Description TODO
 * @Version 1.0
 */
@Data
public class UserRegisterRequest implements Serializable {
    private String userAccount;
    private String userPassword;
    private String checkPassword;
}
