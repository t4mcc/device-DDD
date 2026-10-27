package org.dxy.infrastructure.service;

import org.dxy.infrastructure.dao.service.DeviceService;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveService;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.dxy.type.vo.DeviceStatusVO;
import org.dxy.type.vo.DeviceSummaryVO;
import org.dxy.type.vo.DiscStatusVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DeviceStatusQueryServiceTest {

    private DeviceService deviceService;
    private DriveService driveService;
    private MagazineService magazineService;
    private DiscService discService;
    private DeviceStatusQueryService queryService;

    @BeforeEach
    void setUp() {
        deviceService = mock(DeviceService.class);
        driveService = mock(DriveService.class);
        magazineService = mock(MagazineService.class);
        discService = mock(DiscService.class);
        queryService = new DeviceStatusQueryService(deviceService, driveService, magazineService, discService);
    }

    @Test
    void 从写侧PO组装设备状态() {
        DevicePO device = DevicePO.builder()
                .id(1L).ip("10.0.0.1").port(9000).model("CDL-600-12")
                .status("ONLINE").activated(true).drumStatus("LOCKED").currentColumn(2)
                .columns(6).layers(12).magazines(5).slotsPerMagazine(12).drives(4)
                .robotStatus("IDLE").robotTargetLayer(2).robotTargetSlot(3)
                .build();
        when(deviceService.getById(1L)).thenReturn(device);
        when(driveService.list(any(Wrapper.class))).thenReturn(List.of(DrivePO.builder()
                .id(101L).deviceId(1L).status("IDLE").trayState("RETRACTED").build()));
        when(magazineService.list(any(Wrapper.class))).thenReturn(List.of(MagazinePO.builder()
                .id(201L).deviceId(1L).columnNo(1).layerNo(2).magazineNo(3)
                .openState("CLOSED").build()));
        when(discService.list(any(Wrapper.class))).thenReturn(List.of(
                DiscPO.builder().id(301L).deviceId(1L).currentType("IN_MAGAZINE_SLOT")
                        .currentMagazineId(201L).currentSlotIndex(1).build(),
                DiscPO.builder().id(302L).deviceId(1L).currentType("IN_MAGAZINE_SLOT")
                        .currentMagazineId(201L).currentSlotIndex(2).build()));

        DeviceStatusVO status = queryService.getStatus(1L);

        assertEquals(6, status.layout().columns());
        assertEquals(12, status.layout().layers());
        assertEquals(1, status.drives().size());
        assertEquals(101L, status.drives().get(0).driveId());
        assertEquals(201L, status.magazines().get(0).magazineId());
        assertEquals("1:301,2:302", status.magazines().get(0).slots());
        assertEquals(220, status.robots().get(0).zPosition());
    }

    @Test
    void 设备列表只返回摘要() {
        when(deviceService.list()).thenReturn(List.of(DevicePO.builder()
                .id(1L).model("CDL-600-12").status("ONLINE").activated(true).build()));

        List<DeviceSummaryVO> summaries = queryService.getSummaries();

        assertEquals(1, summaries.size());
        assertEquals(1L, summaries.get(0).deviceId());
        assertEquals("CDL-600-12", summaries.get(0).deviceName());
        assertEquals("CDL-600-12", summaries.get(0).model());
    }

    @Test
    void 光盘位置从写侧PO与magazine组装() {
        when(discService.list(any(Wrapper.class))).thenReturn(List.of(DiscPO.builder()
                .id(301L).discCode("DISC-301").status("IN_LIBRARY")
                .deviceId(1L).currentType("IN_MAGAZINE_SLOT")
                .currentMagazineId(201L).currentSlotIndex(3).build()));
        when(magazineService.getById(201L)).thenReturn(MagazinePO.builder()
                .id(201L).deviceId(1L).columnNo(1).layerNo(2).magazineNo(3).build());

        List<DiscStatusVO> discs = queryService.getDiscs(1L);

        assertEquals(1, discs.size());
        assertEquals("1-2-3-3", discs.get(0).currentLocation());
    }
}
