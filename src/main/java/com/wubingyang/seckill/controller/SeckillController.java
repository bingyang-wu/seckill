package com.wubingyang.seckill.controller;

import com.wubingyang.seckill.service.SeckillService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/seckill")
public class SeckillController {

    @Resource
    private SeckillService seckillService;

    // 初始化库存接口
    @PostMapping("/init")
    public Map<String, Object> init(@RequestParam Long goodsId, @RequestParam Integer stock) {
        if (goodsId == null || goodsId <= 0) {
            return Map.of("code", -1, "msg", "商品ID不合法");
        }
        if (stock == null || stock <= 0) {
            return Map.of("code", -1, "msg", "库存数量不合法");
        }
        seckillService.initStock(goodsId, stock);
        return Map.of("code", 0, "msg", "库存初始化成功");
    }

    // 秒杀接口（写操作用 POST）
    @PostMapping("/do")
    public Map<String, Object> doSeckill(@RequestParam Long userId, @RequestParam Long goodsId) {
        if (userId == null || userId <= 0) {
            return Map.of("code", -1, "msg", "用户ID不合法");
        }
        if (goodsId == null || goodsId <= 0) {
            return Map.of("code", -1, "msg", "商品ID不合法");
        }

        int result = seckillService.seckill(userId, goodsId);

        return switch (result) {
            case 1 -> Map.of("code", 0, "msg", "秒杀成功，订单创建中");
            case 0 -> Map.of("code", 1, "msg", "库存不足");
            case -1 -> Map.of("code", 2, "msg", "重复下单");
            default -> Map.of("code", -1, "msg", "系统异常");
        };
    }
}
