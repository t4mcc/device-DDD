package org.dxy.application.service;

import lombok.RequiredArgsConstructor;
import org.dxy.api.dto.*;
import org.dxy.application.handler.resource.*;
import org.dxy.domain.command.resource.*;
import org.dxy.domain.constant.ResourceType;
import org.dxy.domain.model.vo.ResourceId;
import org.dxy.domain.model.vo.TaskId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * @description 资源应用服务
 * @author dxy
 * @createTime 2026/1/25 22:40
 */
@Service
@RequiredArgsConstructor
public class ResourceApplicationService {
    private final RegisterResourceCommandHandler registerResourceHandler;
    private final RemoveResourceCommandHandler removeResourceHandler;
    private final OccupyResourceCommandHandler occupyResourceHandler;
    private final ReleaseResourceCommandHandler releaseResourceHandler;
    private final MarkResourceFailedCommandHandler markResourceFailedHandler;
    private final RecoverResourceCommandHandler recoverResourceHandler;

    @Transactional
    public void registerResource(RegisterResourceDto dto) {
        RegisterResourceCommand cmd = RegisterResourceCommand.builder()
                .resourceId(ResourceId.of(dto.getResourceId()))
                .resourceType(ResourceType.valueOf(dto.getResourceType()))
                .build();
        registerResourceHandler.handle(cmd);
    }

    public void removeResource(RemoveResourceDto dto) {
        RemoveResourceCommand cmd = RemoveResourceCommand.builder()
                .resourceId(ResourceId.of(dto.getResourceId()))
                .build();
        removeResourceHandler.handle(cmd);
    }

    public void occupyResource(OccupyResourceDto dto) {
        OccupyResourceCommand cmd = OccupyResourceCommand.builder()
                .resourceId(ResourceId.of(dto.getResourceId()))
                .taskId(TaskId.of(dto.getTaskId()))
                .build();
        occupyResourceHandler.handle(cmd);
    }

    public void releaseResource(ReleaseResourceDto dto) {
        ReleaseResourceCommand cmd = ReleaseResourceCommand.builder()
                .resourceId(ResourceId.of(dto.getResourceId()))
                .build();
        releaseResourceHandler.handle(cmd);
    }

    public void markResourceFailed(MarkResourceFailedDto dto) {
        MarkResourceFailedCommand cmd = MarkResourceFailedCommand.builder()
                .resourceId(ResourceId.of(dto.getResourceId()))
                .failureReason(dto.getFailureReason())
                .build();
        markResourceFailedHandler.handle(cmd);
    }

    public void recoverResource(RecoverResourceDto dto) {
        RecoverResourceCommand cmd = RecoverResourceCommand.builder()
                .resourceId(ResourceId.of(dto.getResourceId()))
                .build();
        recoverResourceHandler.handle(cmd);
    }
}