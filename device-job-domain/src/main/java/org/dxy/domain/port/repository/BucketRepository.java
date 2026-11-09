package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Bucket;
import org.dxy.domain.model.vo.id.BucketId;

import java.util.List;
import java.util.Optional;

public interface BucketRepository {

    Optional<Bucket> findById(BucketId bucketId);

    Optional<Bucket> findByName(String bucketName);

    boolean existsByName(String bucketName);

    List<Bucket> findAll();

    void save(Bucket bucket);
}
