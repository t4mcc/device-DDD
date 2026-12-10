package org.dxy.trigger.http;

import org.dxy.domain.model.vo.DiscModel;
import org.dxy.type.vo.DiscModelVO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

/**
 * 光盘型号目录入口：供规格确认选择型号。
 */
@RestController
@RequestMapping("/api/discs")
public class DiscModelController {

    /**
     * 型号目录。
     *
     * @return 型号列表
     */
    @GetMapping("/models")
    public R<List<DiscModelVO>> listModels() {
        List<DiscModelVO> models = Arrays.stream(DiscModel.values())
                .map(model -> DiscModelVO.builder()
                        .model(model.getModel())
                        .capacityPerSide(model.capacityPerSide())
                        .usableCapacityPerSide(model.usableCapacityPerSide())
                        .sideCount(model.getSideCount())
                        .build())
                .toList();
        return R.ok(models);
    }
}
