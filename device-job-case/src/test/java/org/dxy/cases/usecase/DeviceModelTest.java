package org.dxy.cases.usecase;

import org.dxy.domain.model.vo.DeviceModel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeviceModelTest {

    @Test
    void 目标型号为六列十二层五匣十二盘() {
        DeviceModel model = DeviceModel.CDL_600_12;

        assertEquals(6, model.getColumns());
        assertEquals(12, model.getLayers());
        assertEquals(5, model.getMagazinesPerLayer());
        assertEquals(12, model.getSlotsPerMagazine());
        assertEquals(360, model.magazineCount());
        assertEquals(4320, model.discCapacity());
    }
}
