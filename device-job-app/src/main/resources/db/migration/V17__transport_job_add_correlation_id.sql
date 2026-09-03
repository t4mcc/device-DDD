ALTER TABLE transport_job ADD COLUMN correlation_id BIGINT DEFAULT NULL COMMENT '关联ID（BurnId / MigrateId / ScanId）' AFTER target_resource_id;

CREATE INDEX idx_transport_job_correlation_id ON transport_job (correlation_id);
