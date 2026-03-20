package org.dxy.domain.model.entity;

import lombok.Getter;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/8 11:44
 */
@Getter
public class Disc {
    private DiscId discId;

    public void assignTo(TaskId taskId) {
    }

//    public boolean burn(disc, burnSpec)
}
