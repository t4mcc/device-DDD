package org.dxy.cases.port.in.command;

import org.dxy.domain.command.bucket.CreateBucketCommand;
import org.dxy.domain.model.aggregate.Bucket;
import org.dxy.domain.model.vo.id.BucketId;

import java.util.List;

public interface BucketUseCase {

    BucketId create(CreateBucketCommand command);

    Bucket get(BucketId bucketId);

    List<Bucket> list();
}
