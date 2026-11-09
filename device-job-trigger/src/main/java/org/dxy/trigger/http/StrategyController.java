package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.OperationStrategyUseCase;
import org.dxy.domain.command.strategy.CreateOperationStrategyCommand;
import org.dxy.domain.command.strategy.UpdateOperationStrategyCommand;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.CleanMode;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.StrategyId;
import org.dxy.type.dto.strategy.CreateOperationStrategyRequest;
import org.dxy.type.dto.strategy.UpdateOperationStrategyRequest;
import org.dxy.type.vo.OperationStrategyVO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 作业策略配置接口。
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/strategies")
public class StrategyController {

    private final OperationStrategyUseCase useCase;

    @GetMapping
    public R<List<OperationStrategyVO>> list() {
        return R.ok(useCase.list().stream().map(this::toVO).toList());
    }

    @GetMapping("/{strategyId}")
    public R<OperationStrategyVO> detail(@PathVariable Long strategyId) {
        return R.ok(toVO(useCase.get(StrategyId.builder().value(strategyId).build())));
    }

    @PostMapping
    public R<Long> create(@RequestBody CreateOperationStrategyRequest request) {
        StrategyId id = useCase.create(CreateOperationStrategyCommand.builder()
                .deviceId(toDeviceId(request.deviceId()))
                .discModel(parseDiscModel(request.discModel()))
                .magazineIds(toMagazineIds(request.magazineIds()))
                .burnMode(parseBurnMode(request.burnMode()))
                .burnCron(request.burnCron())
                .cleanMode(parseCleanMode(request.cleanMode()))
                .cleanCron(request.cleanCron())
                .migrateReturnMode(parseMigrateReturnMode(request.migrateReturnMode()))
                .build());
        return R.ok(id.value());
    }

    @PutMapping("/{strategyId}")
    public R<Void> update(@PathVariable Long strategyId, @RequestBody UpdateOperationStrategyRequest request) {
        useCase.update(UpdateOperationStrategyCommand.builder()
                .strategyId(StrategyId.builder().value(strategyId).build())
                .burnMode(parseBurnMode(request.burnMode()))
                .burnCron(request.burnCron())
                .cleanMode(parseCleanMode(request.cleanMode()))
                .cleanCron(request.cleanCron())
                .migrateReturnMode(parseMigrateReturnMode(request.migrateReturnMode()))
                .build());
        return R.ok();
    }

    @GetMapping("/{strategyId}/magazines")
    public R<List<Long>> listMagazines(@PathVariable Long strategyId) {
        return R.ok(useCase.listMagazines(StrategyId.builder().value(strategyId).build()).stream()
                .map(MagazineId::value)
                .toList());
    }

    @PostMapping("/{strategyId}/magazines/{magazineId}")
    public R<Void> bindMagazine(@PathVariable Long strategyId, @PathVariable Long magazineId) {
        useCase.bindMagazine(StrategyId.builder().value(strategyId).build(),
                MagazineId.builder().value(magazineId).build());
        return R.ok();
    }

    @DeleteMapping("/{strategyId}/magazines/{magazineId}")
    public R<Void> unbindMagazine(@PathVariable Long strategyId, @PathVariable Long magazineId) {
        useCase.unbindMagazine(StrategyId.builder().value(strategyId).build(),
                MagazineId.builder().value(magazineId).build());
        return R.ok();
    }

    @ExceptionHandler(Exception.class)
    public R<Void> handle(Exception e) {
        log.error("[策略配置] 失败", e);
        return R.fail(e.getMessage());
    }

    private OperationStrategyVO toVO(OperationStrategy strategy) {
        return OperationStrategyVO.builder()
                .strategyId(strategy.getStrategyId().value())
                .deviceId(strategy.getDeviceId().value())
                .discModel(strategy.getDiscModel().getModel())
                .burnMode(strategy.getBurnMode() != null ? strategy.getBurnMode().name() : null)
                .burnCron(strategy.getBurnCron())
                .cleanMode(strategy.getCleanMode() != null ? strategy.getCleanMode().name() : null)
                .cleanCron(strategy.getCleanCron())
                .migrateReturnMode(strategy.getMigrateReturnMode() != null
                        ? strategy.getMigrateReturnMode().name() : null)
                .build();
    }

    private DeviceId toDeviceId(Long id) {
        return id == null ? null : DeviceId.builder().value(id).build();
    }

    private java.util.Set<MagazineId> toMagazineIds(java.util.Set<Long> ids) {
        if (ids == null) {
            return null;
        }
        return ids.stream()
                .map(id -> MagazineId.builder().value(id).build())
                .collect(java.util.stream.Collectors.toSet());
    }


    private DiscModel parseDiscModel(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return DiscModel.fromModel(value);
    }

    private BurnMode parseBurnMode(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return BurnMode.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("非法刻录模式: " + value);
        }
    }

    private CleanMode parseCleanMode(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return CleanMode.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("非法清理模式: " + value);
        }
    }

    private MigrateReturnMode parseMigrateReturnMode(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return MigrateReturnMode.valueOf(value);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("非法回迁模式: " + value);
        }
    }
}
