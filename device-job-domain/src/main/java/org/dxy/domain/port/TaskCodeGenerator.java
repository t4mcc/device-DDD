package org.dxy.domain.port;

import org.dxy.domain.model.vo.TaskCode;

/**
 * 任务编码生成端口：编码规则不属于领域模型。
 */
public interface TaskCodeGenerator {

    TaskCode generate();
}
