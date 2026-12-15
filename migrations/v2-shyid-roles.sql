-- FengPlus v2：保存 ShyID 应用内身份快照。
USE `fengplus`;

ALTER TABLE fp_user
  ADD COLUMN shyid_roles VARCHAR(255) NOT NULL DEFAULT 'USER'
    COMMENT 'ShyID 应用内身份，逗号分隔' AFTER email;

UPDATE fp_user SET shyid_roles = 'ADMIN' WHERE is_admin = 1;
