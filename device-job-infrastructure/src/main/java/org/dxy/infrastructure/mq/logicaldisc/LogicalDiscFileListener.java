package org.dxy.infrastructure.mq.logicaldisc;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.logicaldisc.IngestLogicalDiscFileUseCase;
import org.dxy.cases.logicaldisc.LogicalDiscValidationException;
import org.dxy.type.dto.logicaldisc.LogicalDiscFileMessage;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 逻辑盘文件 MQ 监听器：只做反序列化和用例调用。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "device-job.logical-disc.mq", name = "enabled", havingValue = "true")
public class LogicalDiscFileListener {

    private final IngestLogicalDiscFileUseCase ingestLogicalDiscFileUseCase;

    @RabbitListener(queues = "${device-job.logical-disc.mq.queue:device-job.logical-disc.file}")
    public void onMessage(LogicalDiscFileMessage message) {
        try {
            ingestLogicalDiscFileUseCase.ingest(message);
        } catch (LogicalDiscValidationException ex) {
            log.warn("[逻辑盘] 文件消息被拒绝 | reason={}", ex.getMessage(), ex);
            throw new AmqpRejectAndDontRequeueException(ex.getMessage(), ex);
        }
    }
}
