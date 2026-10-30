package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CreateDeviceUseCase;
import org.dxy.cases.support.TransactionRunner;
import org.dxy.domain.command.device.CreateDeviceCommand;
import org.dxy.domain.model.DeviceComposition;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DeviceProvisionStore;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.model.DeviceCompositionFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreateDeviceUseCaseImpl implements CreateDeviceUseCase {

    private final DeviceExecution deviceExecution;
    private final DeviceCompositionFactory deviceCompositionFactory;
    private final DeviceProvisionStore provisionStore;
    private final DeviceRepository deviceRepository;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;
    private final TransactionRunner transactionRunner;

    @Override
    public DeviceId execute(CreateDeviceCommand command) {
        // 3. 生成 ID
        long deviceId = idGenerator.generateId();
        DeviceId id = DeviceId.builder().value(deviceId).build();

        // 4. 从 PLC 读取型号
        String modelCode = deviceExecution.readDeviceModel(command.ip(), command.port());
        if (modelCode == null || modelCode.isBlank()) {
            throw new IllegalStateException("未能从设备读取到型号: " );
        }
        DeviceModel model = DeviceModel.fromCode(modelCode);

        // 5. 领域工厂生成聚合集合
        DeviceComposition deviceComposition = deviceCompositionFactory.create(
                id, command.ip(), command.port(), model);

        // 6. 一次性保存；名称是应用层元数据，单独传给存储端口
        transactionRunner.run(() -> provisionStore.save(deviceComposition, command.deviceName()));

        // 7. 事务提交后发布事件
        publishAfterCommit(deviceComposition);

        log.info("[设备建档] 编排完成 | deviceId={}, model={}", deviceId, model.getCode());
        return id;
    }

    private void publishAfterCommit(DeviceComposition deviceComposition) {
        List<Object> events = new ArrayList<>();
        deviceComposition.device().pullEvents().forEach(events::add);
        if (events.isEmpty()) return;

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    events.forEach(eventBus::post);
                }
            });
        } else {
            events.forEach(eventBus::post);
        }
    }
}