package com.wubingyang.seckill.controller;

import com.wubingyang.seckill.service.SeckillService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/seckill")
public class SeckillController {

    @Resource
    private SeckillService seckillService;

    // 初始化库存接口
    @GetMapping("/init")
    public String init(Long goodsId, Integer stock) {
        seckillService.initStock(goodsId, stock);
        return "库存初始化成功";
    }

    // 秒杀接口
    @GetMapping("/do")
    public String doSeckill(Long userId, Long goodsId) {

        int result = seckillService.seckill(userId, goodsId);

        if (result == 1) {
            return "秒杀成功 🎉";
        } else if (result == 0) {
            return "库存不足 ❌";
        } else {
            return "重复下单 ⚠️";
        }
    }
}
