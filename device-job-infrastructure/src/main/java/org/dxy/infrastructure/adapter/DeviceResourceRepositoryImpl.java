package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.application.port.out.DeviceResourceRepository;
import org.dxy.infrastructure.dao.mapper.DeviceMapper;
import org.dxy.infrastructure.dao.mapper.DiscMapper;
import org.dxy.infrastructure.dao.mapper.DriveMapper;
import org.dxy.infrastructure.dao.mapper.MagazineMapper;
import org.dxy.infrastructure.dao.mapper.RobotMapper;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.dxy.type.po.RobotPO;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DeviceResourceRepositoryImpl implements DeviceResourceRepository {

    private final DeviceMapper deviceMapper;
    private final DriveMapper driveMapper;
    private final MagazineMapper magazineMapper;
    private final DiscMapper discMapper;
    private final RobotMapper robotMapper;

    @Override
    public UpsertResult upsertDevice(DevicePO device) {
        DevicePO existing = deviceMapper.selectOne(new LambdaQueryWrapper<DevicePO>()
                .eq(DevicePO::getDeviceCode, device.getDeviceCode())
                .last("LIMIT 1"));
        if (existing == null) {
            deviceMapper.insert(device);
            return new UpsertResult(true, device.getId());
        }
        existing.setDeviceName(device.getDeviceName());
        existing.setHost(device.getHost());
        existing.setPort(device.getPort());
        existing.setStatus(device.getStatus());
        deviceMapper.updateById(existing);
        return new UpsertResult(false, existing.getId());
    }

    @Override
    public UpsertResult upsertDrive(DrivePO drive) {
        DrivePO existing = driveMapper.selectOne(new LambdaQueryWrapper<DrivePO>()
                .eq(DrivePO::getDeviceId, drive.getDeviceId())
                .eq(DrivePO::getDriveCode, drive.getDriveCode())
                .last("LIMIT 1"));
        if (existing == null) {
            driveMapper.insert(drive);
            return new UpsertResult(true, drive.getId());
        }
        existing.setDriveName(drive.getDriveName());
        existing.setStatus(drive.getStatus());
        driveMapper.updateById(existing);
        return new UpsertResult(false, existing.getId());
    }

    @Override
    public UpsertResult upsertMagazine(MagazinePO magazine) {
        MagazinePO existing = magazineMapper.selectOne(new LambdaQueryWrapper<MagazinePO>()
                .eq(MagazinePO::getDeviceId, magazine.getDeviceId())
                .eq(MagazinePO::getMagazineCode, magazine.getMagazineCode())
                .last("LIMIT 1"));
        if (existing == null) {
            magazineMapper.insert(magazine);
            return new UpsertResult(true, magazine.getId());
        }
        existing.setMagazineName(magazine.getMagazineName());
        existing.setStatus(magazine.getStatus());
        magazineMapper.updateById(existing);
        return new UpsertResult(false, existing.getId());
    }

    @Override
    public UpsertResult upsertDisc(DiscPO disc) {
        DiscPO existing = discMapper.selectOne(new LambdaQueryWrapper<DiscPO>()
                .eq(DiscPO::getDeviceId, disc.getDeviceId())
                .eq(DiscPO::getDiscNo, disc.getDiscNo())
                .last("LIMIT 1"));
        if (existing == null) {
            discMapper.insert(disc);
            return new UpsertResult(true, disc.getId());
        }
        existing.setDiscType(disc.getDiscType());
        existing.setCapacity(disc.getCapacity());
        existing.setWritable(disc.getWritable());
        existing.setStatus(disc.getStatus());
        discMapper.updateById(existing);
        return new UpsertResult(false, existing.getId());
    }

    @Override
    public UpsertResult upsertRobot(RobotPO robot) {
        RobotPO existing = robotMapper.selectOne(new LambdaQueryWrapper<RobotPO>()
                .eq(RobotPO::getDeviceId, robot.getDeviceId())
                .eq(RobotPO::getRobotCode, robot.getRobotCode())
                .last("LIMIT 1"));
        if (existing == null) {
            robotMapper.insert(robot);
            return new UpsertResult(true, robot.getId());
        }
        existing.setRobotName(robot.getRobotName());
        existing.setStatus(robot.getStatus());
        robotMapper.updateById(existing);
        return new UpsertResult(false, existing.getId());
    }
}
