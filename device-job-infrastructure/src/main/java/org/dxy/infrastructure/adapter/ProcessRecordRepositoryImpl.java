package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.application.port.out.ProcessRecordRepository;
import org.dxy.infrastructure.dao.mapper.ProcessRecordMapper;
import org.dxy.type.constant.FlowType;
import org.dxy.type.po.ProcessRecordPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
@RequiredArgsConstructor
public class ProcessRecordRepositoryImpl implements ProcessRecordRepository {

    private final ProcessRecordMapper processRecordMapper;

    @Override
    public void save(Long flowId, FlowType flowType,
                     String step, String stepStatus,
                     String commandParams,
                     String errorCode, String errorMessage,
                     LocalDateTime startTime, LocalDateTime endTime) {
        ProcessRecordPO po = ProcessRecordPO.builder()
                .flowId(flowId)
                .flowType(flowType.name())
                .step(step)
                .stepStatus(stepStatus)
                .commandParams(commandParams)
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .startTime(startTime)
                .endTime(endTime)
                .createTime(LocalDateTime.now())
                .build();
        processRecordMapper.insert(po);
    }
}
