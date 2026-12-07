package org.dxy.cases.disc;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DiscSideId;
import org.dxy.domain.port.repository.DiscSideRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 盘面创建：按光盘型号补齐缺失盘面，幂等且不覆盖已有盘面。
 */
@Component
@RequiredArgsConstructor
public class DiscSideProvisioner {

    private final DiscSideRepository discSideRepository;
    private final IdGenerator idGenerator;

    /**
     * 确保光盘拥有型号对应的全部盘面。
     *
     * @param disc 物理光盘
     * @return 全部盘面（已有 + 新建）
     */
    public List<DiscSide> ensureSides(Disc disc) {
        if (disc == null || !disc.hasRegisteredSpec()) {
            return List.of();
        }
        DiscModel model = disc.requireSpec();
        List<DiscSide> existing = discSideRepository.listByDiscId(disc.getDiscId());
        Set<SideType> existingSides = new HashSet<>();
        for (DiscSide side : existing) {
            existingSides.add(side.getSide());
        }
        List<DiscSide> result = new ArrayList<>(existing);
        for (SideType sideType : model.sides()) {
            if (existingSides.contains(sideType)) {
                continue;
            }
            DiscSide created = DiscSide.create(
                    DiscSideId.builder().value(idGenerator.generateId()).build(),
                    disc.getDiscId(),
                    sideType,
                    model);
            discSideRepository.save(created);
            result.add(created);
        }
        return result;
    }

    /**
     * 取当前朝上盘面；不存在时尝试补齐后重新读取。
     */
    public DiscSide requireFaceUpSide(Disc disc) {
        DiscSide side = discSideRepository.findByDiscIdAndSide(disc.getDiscId(), disc.getFaceUpSide());
        if (side != null) {
            return side;
        }
        ensureSides(disc);
        side = discSideRepository.findByDiscIdAndSide(disc.getDiscId(), disc.getFaceUpSide());
        if (side == null) {
            throw new IllegalStateException("光盘缺少当前朝上盘面: " + disc.getDiscId().value()
                    + " / " + disc.getFaceUpSide());
        }
        return side;
    }
}
