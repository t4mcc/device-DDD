package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;

@Getter
public class Magazine extends Aggregate {

    private MagazineId magazineId;
    private DeviceId deviceId;
    private String magazineCode;
    private String magazineName;
    private String status;

    public Magazine(MagazineId magazineId, DeviceId deviceId, String magazineCode, String magazineName, String status) {
        this.magazineId = magazineId;
        this.deviceId = deviceId;
        this.magazineCode = magazineCode;
        this.magazineName = magazineName;
        this.status = status;
    }
}
