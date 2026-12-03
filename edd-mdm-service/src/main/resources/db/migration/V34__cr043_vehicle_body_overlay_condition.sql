-- ============================================================
-- V34: CR-043 车体图 OVERLAY 外饰选装适用条件
-- 参考 MDM-DSN-CR-043 / MDM-REQ-CR-043（US-141）
-- 前向迁移：仅新增列，不修改既有迁移 V33、不回填存量、不改唯一键与既有索引
-- 存量记录 applies_to_option_codes / applies_to_hash 保持 NULL，dimension_hash 不重建、不漂移
-- ============================================================

-- 1. 车型车体图资源主表：适用选装条件三列
ALTER TABLE `mdm_vehicle_body_asset`
    ADD COLUMN `applies_to_option_codes` JSON NULL COMMENT '适用选装 Option Code 规范化数组（升序去重），空条件为 NULL' AFTER `sort_order`,
    ADD COLUMN `applies_to_hash` CHAR(64) NULL COMMENT '适用选装条件规范化摘要 SHA-256，非空时参与 dimension_hash 计算' AFTER `applies_to_option_codes`,
    ADD COLUMN `applies_to_count` INT NOT NULL DEFAULT 0 COMMENT '适用选装 Option Code 数量，空条件为 0' AFTER `applies_to_hash`;

-- 2. 车型车体图资源历史快照表：镜像主表三列，保证历史快照可完整复算
ALTER TABLE `mdm_vehicle_body_asset_history`
    ADD COLUMN `applies_to_option_codes` JSON NULL COMMENT '快照时刻适用选装 Option Code 规范化数组' AFTER `sort_order`,
    ADD COLUMN `applies_to_hash` CHAR(64) NULL COMMENT '快照时刻适用选装条件摘要' AFTER `applies_to_option_codes`,
    ADD COLUMN `applies_to_count` INT NOT NULL DEFAULT 0 COMMENT '快照时刻适用选装 Option Code 数量' AFTER `applies_to_hash`;

-- 3. 车型车体图资源包快照项表：发布时冻结适用选装条件
ALTER TABLE `mdm_vehicle_body_package_item`
    ADD COLUMN `applies_to_option_codes` JSON NULL COMMENT '发布时冻结的适用选装 Option Code 规范化数组' AFTER `sort_order`,
    ADD COLUMN `applies_to_hash` CHAR(64) NULL COMMENT '发布时冻结的适用选装条件摘要' AFTER `applies_to_option_codes`;
