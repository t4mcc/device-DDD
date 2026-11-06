package org.dxy.infrastructure.mq.logicaldisc;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;

import java.util.HashMap;
import java.util.Map;

/**
 * 逻辑盘文件 MQ 声明：主队列 + 死信队列。
 */
@Configuration
@ConditionalOnProperty(prefix = "device-job.logical-disc.mq", name = "enabled", havingValue = "true")
public class LogicalDiscMqConfig {

    @Bean
    public DirectExchange logicalDiscExchange(
            @Value("${device-job.logical-disc.mq.exchange:device-job.logical-disc}") String exchange) {
        return new DirectExchange(exchange, true, false);
    }

    @Bean
    public DirectExchange logicalDiscDeadLetterExchange(
            @Value("${device-job.logical-disc.mq.dead-letter-exchange:device-job.logical-disc.dlx}") String exchange) {
        return new DirectExchange(exchange, true, false);
    }

    @Bean
    public Queue logicalDiscFileQueue(
            @Value("${device-job.logical-disc.mq.queue:device-job.logical-disc.file}") String queue,
            @Value("${device-job.logical-disc.mq.dead-letter-exchange:device-job.logical-disc.dlx}") String dlx,
            @Value("${device-job.logical-disc.mq.dead-letter-routing-key:logical-disc.file.dead}") String routingKey) {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", dlx);
        args.put("x-dead-letter-routing-key", routingKey);
        return QueueBuilder.durable(queue).withArguments(args).build();
    }

    @Bean
    public Queue logicalDiscDeadLetterQueue(
            @Value("${device-job.logical-disc.mq.dead-letter-queue:device-job.logical-disc.file.dlq}") String queue) {
        return QueueBuilder.durable(queue).build();
    }

    @Bean
    public Binding logicalDiscFileBinding(
            @Qualifier("logicalDiscFileQueue") Queue logicalDiscFileQueue,
            @Qualifier("logicalDiscExchange") DirectExchange logicalDiscExchange,
            @Value("${device-job.logical-disc.mq.routing-key:file.created}") String routingKey) {
        return BindingBuilder.bind(logicalDiscFileQueue).to(logicalDiscExchange).with(routingKey);
    }

    @Bean
    public Binding logicalDiscDeadLetterBinding(
            @Qualifier("logicalDiscDeadLetterQueue") Queue logicalDiscDeadLetterQueue,
            @Qualifier("logicalDiscDeadLetterExchange") DirectExchange logicalDiscDeadLetterExchange,
            @Value("${device-job.logical-disc.mq.dead-letter-routing-key:logical-disc.file.dead}") String routingKey) {
        return BindingBuilder.bind(logicalDiscDeadLetterQueue)
                .to(logicalDiscDeadLetterExchange)
                .with(routingKey);
    }

    @Bean
    public MessageConverter logicalDiscMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
