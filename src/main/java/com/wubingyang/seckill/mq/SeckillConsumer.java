package com.wubingyang.seckill.mq;

import com.wubingyang.seckill.config.RabbitConfig;
import com.wubingyang.seckill.entity.SeckillOrder;
import com.wubingyang.seckill.repository.OrderRepository;
import jakarta.annotation.Resource;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class SeckillConsumer {

    @Resource
    private OrderRepository orderRepository;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void handle(SeckillMessage msg) {

        System.out.println("收到秒杀消息：" + msg);

        // 模拟订单创建
        try {
            createOrder(msg);
        } catch (Exception e) {
            stringRedisTemplate.opsForValue().increment("seckill:stock:" + msg.getGoodsId());
        }
    }

    private void createOrder(SeckillMessage msg) {
        System.out.println("创建订单：user=" + msg.getUserId() + ", goods=" + msg.getGoodsId());
        if (orderRepository.findByUserIdAndGoodsId(msg.getUserId(), msg.getGoodsId()).isPresent()) {
            return;
        }

        SeckillOrder order = new SeckillOrder();
        order.setUserId(msg.getUserId());
        order.setGoodsId(msg.getGoodsId());
        orderRepository.save(order);

        System.out.println("订单创建成功：" + order.getId());
    }
}
