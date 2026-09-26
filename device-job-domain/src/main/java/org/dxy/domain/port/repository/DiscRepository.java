package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DiscId;

import java.util.List;

public interface DiscRepository {

    Disc getById(DiscId discId);

    void save(Disc disc);

    List<Disc> findAvailable();

    /**
     * 取指定列/层/盘匣内首个在库光盘（按匣内位置升序）。
     * <p>用于人工手动抓盘：UI 只给列/层/盘匣，具体盘片由后端解析。</p>
     *
     * @return 无在库光盘时返回 null
     */
    Disc findFirstInSlot(int column, int layer, int slot);
}
