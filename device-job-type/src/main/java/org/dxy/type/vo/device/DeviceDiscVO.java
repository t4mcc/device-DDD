package org.dxy.type.vo.device;

import lombok.Builder;
import org.dxy.type.vo.DiscSideVO;

import java.util.List;

/**
 * 槽位上的光盘信息。
 *
 * @param discId     光盘标识
 * @param discCode   光盘编码
 * @param model      光盘型号
 * @param faceUpSide 当前朝上盘面
 * @param sides      盘面列表
 */
@Builder
public record DeviceDiscVO(
        Long discId,
        String discCode,
        String model,
        String faceUpSide,
        List<DiscSideVO> sides
) {
}
