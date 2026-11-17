package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Bucket;
import org.dxy.domain.model.vo.BucketName;
import org.dxy.domain.model.vo.id.BucketId;

import java.util.List;

public interface BucketRepository extends BaseRepository<Bucket, BucketId> {

    Bucket getOneByName(BucketName bucketName);

    boolean existsByName(BucketName bucketName);

    List<Bucket> list();

}
