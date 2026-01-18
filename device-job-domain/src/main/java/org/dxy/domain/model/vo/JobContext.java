package org.dxy.domain.model.vo;

import org.dxy.domain.constant.BurnStrategy;
import org.dxy.domain.constant.Capability;
import org.dxy.domain.constant.JobType;
import org.dxy.domain.constant.ProcessStep;

import java.util.Set;

public record JobContext(
        /**
         * 任务唯一标识，通常对应工单或作业ID，用于追踪和关联调度任务
         */
        Long jobId,

        /**
         * 任务类型，定义该任务的业务性质，
         * 例如：刻录、放盘、翻盘、全流程等
         */
        JobType jobType,

        /**
         * 当前执行的工艺步骤，指示任务的进度和阶段，
         * 用于调度系统决策下一步操作
         */
        ProcessStep step,

        /**
         * 任务执行所需资源能力集合，
         * 调度系统根据该集合匹配具备相应能力的资源
         */
        Set<Capability> requiredCapabilities,

        /**
         * 是否必须使用机械手资源，
         * 机械手一般是高优先级且有限资源
         */
        boolean needManipulator,

        /**
         * 是否允许任务并行执行，
         * 用于调度时判断资源是否可以共享或排队等待
         */
        boolean allowParallel,

        /**
         * 是否允许任务跨多个光盘执行，
         * 影响任务拆分和资源分配策略
         */
        boolean crossDisc,

        /**
         * 是否为双面光盘任务，
         * 影响流程中翻盘及刻录步骤
         */
        boolean doubleSide,

        /**
         * 刻录策略，定义任务执行时的优先级、资源分配及校验方式等业务规则
         */
        BurnStrategy burnStrategy
) {
}
