package com.wubingyang.seckill.mq;

import com.rabbitmq.client.Channel;
import com.wubingyang.seckill.config.RabbitConfig;
import com.wubingyang.seckill.entity.SeckillOrder;
import com.wubingyang.seckill.repository.OrderRepository;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class SeckillConsumer {

    @Resource
    private OrderRepository orderRepository;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private static final String STOCK_KEY = "seckill:stock:";
    private static final String USER_SET_KEY = "seckill:users:";

    @RabbitListener(queues = RabbitConfig.QUEUE, ackMode = "MANUAL")
    public void handle(SeckillMessage msg, Channel channel,
                       @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            createOrder(msg);
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("订单创建失败，回补库存: userId={}, goodsId={}", msg.getUserId(), msg.getGoodsId(), e);
            // 回补库存 + 移除用户去重标记
            stringRedisTemplate.opsForValue().increment(STOCK_KEY + msg.getGoodsId());
            stringRedisTemplate.opsForSet().remove(USER_SET_KEY + msg.getGoodsId(), String.valueOf(msg.getUserId()));
            channel.basicNack(deliveryTag, false, false);
        }
    }

    private void createOrder(SeckillMessage msg) {
        // DB 层唯一索引兜底防重
        if (orderRepository.findByUserIdAndGoodsId(msg.getUserId(), msg.getGoodsId()).isPresent()) {
            log.warn("重复订单，跳过: userId={}, goodsId={}", msg.getUserId(), msg.getGoodsId());
            return;
        }

        SeckillOrder order = new SeckillOrder();
        order.setUserId(msg.getUserId());
        order.setGoodsId(msg.getGoodsId());
        orderRepository.save(order);

        log.info("订单创建成功: orderId={}, userId={}, goodsId={}", order.getId(), msg.getUserId(), msg.getGoodsId());
    }
}
