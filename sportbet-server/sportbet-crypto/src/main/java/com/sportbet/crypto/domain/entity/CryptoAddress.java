package com.sportbet.crypto.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("usdt_address")
public class CryptoAddress {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private String chainType;

    private String address;

    private String derivationPath;

    private Integer status;

    private LocalDateTime createdAt;
}
