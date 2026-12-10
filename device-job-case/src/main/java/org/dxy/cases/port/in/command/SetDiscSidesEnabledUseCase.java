package org.dxy.cases.port.in.command;

import org.dxy.domain.command.disc.SetDiscSidesEnabledCommand;

/**
 * 批量启用/禁用盘面用例。
 */
public interface SetDiscSidesEnabledUseCase {

    /**
     * 批量设置盘面禁用状态。
     *
     * @param command 命令
     */
    void execute(SetDiscSidesEnabledCommand command);
}
