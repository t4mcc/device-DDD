package org.dxy.cases.process;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.process.Burn;
import org.dxy.domain.model.aggregate.process.Fetch;
import org.dxy.domain.model.aggregate.process.Flip;
import org.dxy.domain.model.aggregate.process.Move;
import org.dxy.domain.model.aggregate.process.ProcessRecord;
import org.dxy.domain.model.aggregate.process.Scan;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.ProcessRecordRepository;
import org.dxy.type.vo.ProcessRecordVO;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 统一流程只读查询。
 */
@Component
@RequiredArgsConstructor
public class ProcessQueryService {

    private final ProcessRecordRepository processRecordRepository;

    public List<ProcessRecordVO> findByTaskId(Long taskId) {
        if (taskId == null) {
            return List.of();
        }
        return processRecordRepository.findByTaskId(TaskId.builder().value(taskId).build()).stream()
                .map(this::toVO)
                .toList();
    }

    private ProcessRecordVO toVO(ProcessRecord record) {
        ProcessRecordVO.ProcessRecordVOBuilder builder = ProcessRecordVO.builder()
                .processId(record.getProcessId())
                .taskId(record.getTaskId().value())
                .processType(record.getProcessType().name())
                .status(record.getStatus() != null ? record.getStatus().name() : null);
        if (record instanceof Burn burn) {
            builder.discId(value(burn.getDiscId()))
                    .driveId(value(burn.getDriveId()))
                    .logicalDiscId(value(burn.getLogicalDiscId()));
        } else if (record instanceof Scan scan) {
            builder.discId(value(scan.getDiscId())).driveId(value(scan.getDriveId()));
        } else if (record instanceof Move move) {
            builder.discId(value(move.getDiscId())).deviceId(value(move.getDeviceId()));
        } else if (record instanceof Fetch fetch) {
            builder.discId(value(fetch.getDiscId()))
                    .driveId(value(fetch.getDriveId()))
                    .logicalDiscId(value(fetch.getLogicalDiscId()));
        } else if (record instanceof Flip flip) {
            builder.discId(value(flip.getDiscId()));
        }
        return builder.build();
    }

    private Long value(Object id) {
        if (id instanceof org.dxy.domain.model.vo.id.DiscId discId) {
            return discId.value();
        }
        if (id instanceof org.dxy.domain.model.vo.id.DriveId driveId) {
            return driveId.value();
        }
        if (id instanceof org.dxy.domain.model.vo.id.LogicalDiscId logicalDiscId) {
            return logicalDiscId.value();
        }
        if (id instanceof org.dxy.domain.model.vo.id.DeviceId deviceId) {
            return deviceId.value();
        }
        return null;
    }
}
