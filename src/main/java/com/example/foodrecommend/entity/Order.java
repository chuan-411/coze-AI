package com.example.foodrecommend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("orders")
public class Order {
    @TableId(type = IdType.AUTO)
    @Schema(description = "订单ID", example = "1")
    private Long id;

    @Schema(description = "订单编号", example = "ORD202607011234")
    private String orderNo;

    @Schema(description = "用户ID", example = "1")
    private Long userId;

    @Schema(description = "餐厅ID", example = "1")
    private Long restaurantId;

    @Schema(description = "总金额", example = "100.00")
    private BigDecimal totalAmount;

    @Schema(description = "订单状态：0-待处理，1-已接单，2-已完成，3-已取消", example = "0")
    private Integer status;

    @Schema(description = "创建时间", example = "2026-07-01T10:00:00")
    private LocalDateTime createTime;

    @Schema(description = "更新时间", example = "2026-07-01T12:00:00")
    private LocalDateTime updateTime;
}