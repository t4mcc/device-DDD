package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import org.dxy.domain.command.drive.EjectTrayCommand;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.type.dto.DeviceResult;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 手动控制同步语义：用例显式返回是否成功；硬件失败时不落库、不推事件（前端据此不执行动画）。
 */
class EjectTrayUseCaseImplTest {

    private static final DriveId DRIVE = DriveId.builder().value(1L).build();

    private final DriveRepository driveRepository = mock(DriveRepository.class);
    private final DeviceExecution deviceExecution = mock(DeviceExecution.class);
    private final EventBus eventBus = mock(EventBus.class);
    private final EjectTrayUseCaseImpl useCase =
            new EjectTrayUseCaseImpl(driveRepository, deviceExecution, eventBus);

    @Test
    void 硬件失败时返回失败结果且不落库不推事件() {
        when(driveRepository.getById(DRIVE)).thenReturn(Drive.create(DRIVE, 1L));
        when(deviceExecution.ejectTray(DRIVE)).thenReturn(DeviceResult.fail("E_TRAY", "抽片机构卡住"));

        DeviceResult result = useCase.execute(EjectTrayCommand.builder().driveId(DRIVE).build());

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorCode()).isEqualTo("E_TRAY");
        assertThat(result.getMessage()).contains("弹出抽片失败").contains("抽片机构卡住");
        verify(driveRepository, never()).save(any());
        verify(eventBus, never()).post(any());
    }

    @Test
    void 光驱不存在时返回失败且不下发硬件() {
        when(driveRepository.getById(DRIVE)).thenReturn(null);

        DeviceResult result = useCase.execute(EjectTrayCommand.builder().driveId(DRIVE).build());

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorCode()).isEqualTo("NOT_FOUND");
        verify(deviceExecution, never()).ejectTray(any());
        verify(driveRepository, never()).save(any());
    }

    @Test
    void 硬件成功时返回成功并落库推事件() {
        Drive drive = Drive.create(DRIVE, 1L);
        when(driveRepository.getById(DRIVE)).thenReturn(drive);
        when(deviceExecution.ejectTray(DRIVE)).thenReturn(DeviceResult.ok());

        DeviceResult result = useCase.execute(EjectTrayCommand.builder().driveId(DRIVE).build());

        assertThat(result.isSuccess()).isTrue();
        verify(driveRepository).save(drive);
        verify(eventBus).post(any());
    }
}
