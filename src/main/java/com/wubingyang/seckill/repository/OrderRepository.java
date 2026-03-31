package com.wubingyang.seckill.repository;

import com.wubingyang.seckill.entity.SeckillOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<SeckillOrder, Long> {

    // 防重复（DB兜底）
    Optional<SeckillOrder> findByUserIdAndGoodsId(Long userId, Long goodsId);
}
