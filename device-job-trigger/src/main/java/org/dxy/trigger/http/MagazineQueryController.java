package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.QueryDeviceUseCase;
import org.dxy.type.dto.CommonDto;
import org.dxy.type.vo.R;
import org.dxy.type.vo.device.DeviceSlotVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 盘匣查询 HTTP 入口：按盘匣查询槽位与槽位内光盘。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/magazines")
public class MagazineQueryController {

    private final QueryDeviceUseCase queryDeviceUseCase;

    /**
     * 盘匣槽位：槽位按位置升序，槽位内嵌光盘。
     *
     * @param magazineId 盘匣标识
     * @return 槽位列表
     */
    @GetMapping("/{magazineId}/slots")
    public R<List<DeviceSlotVO>> listMagazineSlots(@PathVariable String magazineId) {
        CommonDto<List<DeviceSlotVO>> result = queryDeviceUseCase.listMagazineSlots(magazineId);
        return result.success() ? R.ok(result.data()) : R.fail(result.msg());
    }
}
