package com.wubingyang.seckill.service;

import com.wubingyang.seckill.config.RabbitConfig;
import com.wubingyang.seckill.mq.SeckillMessage;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private RabbitTemplate rabbitTemplate;

    private static final String STOCK_KEY = "seckill:stock:";
    private static final String USER_SET_KEY = "seckill:users:";

    // 本地售罄标记，减少 Redis 访问
    private final ConcurrentHashMap<Long, Boolean> soldOutMap = new ConcurrentHashMap<>();

    // Lua脚本：nil 安全 + Set 存已购用户
    private static final String LUA_SCRIPT =
            "local stock = tonumber(redis.call('get', KEYS[1])) " +
            "if not stock or stock < 1 then return 0 end " +
            "if redis.call('sismember', KEYS[2], ARGV[1]) == 1 then return -1 end " +
            "redis.call('decr', KEYS[1]) " +
            "redis.call('sadd', KEYS[2], ARGV[1]) " +
            "return 1";

    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;

    static {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setScriptText(LUA_SCRIPT);
        SECKILL_SCRIPT.setResultType(Long.class);
    }

    public int seckill(Long userId, Long goodsId) {
        // 本地售罄快速拦截
        if (Boolean.TRUE.equals(soldOutMap.get(goodsId))) {
            return 0;
        }

        String stockKey = STOCK_KEY + goodsId;
        String userSetKey = USER_SET_KEY + goodsId;

        Long result = stringRedisTemplate.execute(
                SECKILL_SCRIPT,
                Arrays.asList(stockKey, userSetKey),
                String.valueOf(userId)
        );

        if (result == null) {
            return 0;
        }

        if (result == 0) {
            // 标记本地售罄
            soldOutMap.put(goodsId, true);
            return 0;
        }

        // 成功才进MQ
        if (result == 1) {
            SeckillMessage msg = new SeckillMessage(userId, goodsId);
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, msg);
        }

        return result.intValue();
    }

    // 初始化库存
    public void initStock(Long goodsId, int stock) {
        stringRedisTemplate.opsForValue().set(STOCK_KEY + goodsId, String.valueOf(stock));
        // 清除已购用户集合
        stringRedisTemplate.delete(USER_SET_KEY + goodsId);
        // 清除本地售罄标记
        soldOutMap.remove(goodsId);
        log.info("库存初始化完成: goodsId={}, stock={}", goodsId, stock);
    }
}
