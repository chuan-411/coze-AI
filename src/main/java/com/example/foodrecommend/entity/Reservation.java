package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("reservation")
public class Reservation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String reserveNo;
    private Long userId;
    private Long restaurantId;
    private LocalDateTime reserveDate;
    private String reserveTime;
    private Integer peopleCount;
    private String contactName;
    private String contactPhone;
    private String remark;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableLogic
    private Integer isDeleted;
}