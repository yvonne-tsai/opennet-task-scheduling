CREATE TABLE IF NOT EXISTS tasks (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_id         VARCHAR(20) NOT NULL,
    execute_at      TIMESTAMP NOT NULL,               -- 建議存 UTC
    status          VARCHAR(16) NOT NULL,             -- PENDING / TRIGGERED / CANCELLED / DONE / FAILED
    payload_type    VARCHAR(64) NOT NULL,
    payload         JSON NOT NULL,
    triggered_at    TIMESTAMP NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uk_task_task_id UNIQUE (task_id),
    INDEX idx_status_execute_at (status, execute_at)
    );