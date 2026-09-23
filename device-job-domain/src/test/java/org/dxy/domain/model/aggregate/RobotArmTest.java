package org.dxy.domain.model.aggregate;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.LocationType;
import org.dxy.type.constant.RobotStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RobotArmTest {

    private RobotId robotId() {
        return RobotId.builder().value(1L).build();
    }

    private DiscId discId() {
        return DiscId.builder().value(10L).build();
    }

    private DiscPosition position() {
        return DiscPosition.builder().column(1).layer(2).slot(3).discIndex(4).build();
    }

    @Test
    void pickThenPlaceClosesLoop() {
        RobotArm robot = RobotArm.create(robotId());
        TaskId taskId = TaskId.builder().value(100L).build();

        robot.pickDisc(taskId, discId(), position());
        assertEquals(RobotStatus.CARRYING, robot.getStatus());
        assertEquals(discId(), robot.getCarryingDiscId());

        robot.placeDisc(taskId, discId(), LocationType.DRIVE, 5L);
        assertEquals(RobotStatus.IDLE, robot.getStatus());
        assertNull(robot.getCarryingDiscId());

        List<DomainEvent> events = robot.pullEvents();
        assertTrue(events.stream().anyMatch(e -> e instanceof DiscPickedEvent));
        assertTrue(events.stream().anyMatch(e -> e instanceof DiscPlacedEvent));
    }

    @Test
    void cannotPickWhenCarrying() {
        RobotArm robot = RobotArm.create(robotId());
        TaskId taskId = TaskId.builder().value(100L).build();
        robot.pickDisc(taskId, discId(), position());

        assertThrows(IllegalStateException.class,
                () -> robot.pickDisc(taskId, DiscId.builder().value(11L).build(), position()));
    }

    @Test
    void dropAbnormalMarksFault() {
        RobotArm robot = RobotArm.create(robotId());
        TaskId taskId = TaskId.builder().value(100L).build();
        robot.pickDisc(taskId, discId(), position());

        robot.dropAbnormal(taskId, discId(), "Z-350", "DROP");

        assertEquals(RobotStatus.FAULT, robot.getStatus());
    }
}
