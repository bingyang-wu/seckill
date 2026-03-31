package com.wubingyang.seckill.service;

import com.wubingyang.seckill.config.RabbitConfig;
import com.wubingyang.seckill.mq.SeckillMessage;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
@RequiredArgsConstructor
public class SeckillService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private RabbitTemplate rabbitTemplate;

    private static final String STOCK_KEY = "seckill:stock:";
    private static final String USER_KEY = "seckill:user:";

    // Lua脚本（保证原子性）
    private static final String LUA_SCRIPT =
            "local stock = tonumber(redis.call('get', KEYS[1])) " +
                    "if stock <= 0 then return 0 end " +
                    "if redis.call('exists', KEYS[2]) == 1 then return -1 end " +
                    "redis.call('decr', KEYS[1]) " +
                    "redis.call('set', KEYS[2], 1) " +
                    "return 1";

    public int seckill(Long userId, Long goodsId) {

        String stockKey = STOCK_KEY + goodsId;
        String userKey = USER_KEY + userId + ":" + goodsId;

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(LUA_SCRIPT);
        script.setResultType(Long.class);

        Long result = stringRedisTemplate.execute(
                script,
                Arrays.asList(stockKey, userKey)
        );

        // 成功才进MQ
        if (result == 1) {
            SeckillMessage msg = new SeckillMessage(userId, goodsId);
            rabbitTemplate.convertAndSend(RabbitConfig.QUEUE, msg);
        }

        return result.intValue();
    }

    // 初始化库存
    public void initStock(Long goodsId, int stock) {
        stringRedisTemplate.opsForValue().set(STOCK_KEY + goodsId, String.valueOf(stock));
    }
}
