package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;

@Getter
public class Magazine extends Aggregate {

    private MagazineId magazineId;
    private DeviceId deviceId;
    private String status;

    public Magazine(MagazineId magazineId, DeviceId deviceId, String status) {
        this.magazineId = magazineId;
        this.deviceId = deviceId;
        this.status = status;
    }
}
