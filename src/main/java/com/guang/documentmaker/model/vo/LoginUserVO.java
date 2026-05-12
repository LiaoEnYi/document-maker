package com.guang.documentmaker.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @Author L.
 * @Date 2026/5/1 15:21
 * @Description TODO
 * @Version 1.0
 */
@Data
public class LoginUserVO implements Serializable {
    private Long id;
    private String userAccount;
    private String userName;
    private String userAvatar;
    private String userProfile;
    private String userRole;
    private LocalDateTime vipTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

