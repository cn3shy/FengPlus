ALTER TABLE fp_meal
    ADD COLUMN is_backfill TINYINT(1) NOT NULL DEFAULT 0
        COMMENT '是否补录：1 是，0 否' AFTER remark;

UPDATE fp_meal
SET is_backfill = 1
WHERE DATE(created_at) > meal_date;

CREATE INDEX idx_fp_meal_user_backfill_date
    ON fp_meal (user_id, is_backfill, meal_date);

ALTER TABLE fp_task
    MODIFY COLUMN allow_backfill TINYINT NOT NULL DEFAULT 0
        COMMENT '补录记录是否计入任务：1 是，0 否';
