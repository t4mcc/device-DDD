package org.dxy.infrastructure.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.dxy.domain.model.aggregate.process.spec.BurnProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.FetchProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.FlipProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.MoveProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.ProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.ScanProcessSpec;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.type.vo.ProcessSpecVO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProcessSpecCodecTest {

    private final ProcessSpecCodec codec = new ProcessSpecCodec(new ObjectMapper());
    private final DiscId discId = DiscId.builder().value(1L).build();
    private final DriveId driveId = DriveId.builder().value(2L).build();
    private final DeviceId deviceId = DeviceId.builder().value(3L).build();
    private final LogicalDiscId logicalDiscId = LogicalDiscId.builder().value(4L).build();
    private final MagazineId magazineId = MagazineId.builder().value(5L).build();

    @Test
    void allSpecsRoundTrip() {
        List<ProcessSpec> specs = List.of(
                new BurnProcessSpec(discId, driveId, logicalDiscId),
                new ScanProcessSpec(discId, driveId),
                new MoveProcessSpec(discId, deviceId,
                        new DiscLocation.InMagazineSlot(magazineId, 2), new DiscLocation.InDrive(driveId)),
                new FetchProcessSpec(discId, driveId, logicalDiscId),
                new FlipProcessSpec(discId, "B")
        );

        for (ProcessSpec spec : specs) {
            ProcessSpec restored = codec.decode(codec.encode(spec), spec.type());
            assertEquals(spec, restored, spec.type().name());
        }
    }

    @Test
    void moveAllowsEmptyLocations() {
        MoveProcessSpec spec = new MoveProcessSpec(discId, deviceId, null, null);

        ProcessSpec restored = codec.decode(codec.encode(spec), ProcessType.MOVE);

        assertEquals(spec, restored);
    }

    @Test
    void viewExposesTypeAndFlatParams() {
        ProcessSpecVO view = codec.toView(codec.encode(new BurnProcessSpec(discId, driveId, logicalDiscId)),
                ProcessType.BURN.name());

        assertEquals("BURN", view.type());
        assertEquals(1, view.params().get("discId"));
        assertEquals(2, view.params().get("driveId"));
        assertEquals(4, view.params().get("logicalDiscId"));
    }

    @Test
    void emptySpecProducesEmptyView() {
        ProcessSpecVO view = codec.toView(null, ProcessType.SCAN.name());

        assertEquals("SCAN", view.type());
        assertTrue(view.params().isEmpty());
    }
}
