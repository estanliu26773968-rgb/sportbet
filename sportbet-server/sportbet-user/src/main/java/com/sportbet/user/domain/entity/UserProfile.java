package com.sportbet.user.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("user_profile")
public class UserProfile {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private String role;

    private String nickname;

    private String avatarUrl;

    private Integer gender;

    private LocalDate birthday;

    private String bio;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
