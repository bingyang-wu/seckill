package com.wubingyang.seckill.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.util.Date;

@Data
@Entity
@Table(name = "seckill_order",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "goods_id"}))
public class SeckillOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "goods_id", nullable = false)
    private Long goodsId;

    @Column(name = "create_time", nullable = false)
    private Date createTime = new Date();
}
