package org.dxy.domain.model.vo;

public record ResourceRequirement(
        int requiredBlankDiscs,
        int requiredDrives,
        int requiredRobots
) {
}
