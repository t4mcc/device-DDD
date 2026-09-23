package org.dxy.domain.command.magazine;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;

@Builder
public record CloseMagazineCommand(
        TaskId taskId,
        MagazineId magazineId
) implements Command {
}
