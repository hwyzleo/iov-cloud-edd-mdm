-- ============================================================
-- V33: CR-042 车型 2D 车体图资源与离线资源包
-- 参考 MDM-DSN-CR-042 / MDM-REQ-CR-042（US-138 ~ US-140）
-- 新增五表：资源主表、资源历史快照表、资源包主表、资源包快照项表、资源包版本序列表
-- 约束：前向迁移，不修改既有迁移、不回填既有主表、不改 Kafka Topic 与事件契约
-- ============================================================

-- ============================================================
-- 1. 车型车体图资源主表
-- ============================================================
CREATE TABLE IF NOT EXISTS `mdm_vehicle_body_asset` (
    `id`                        BIGINT        NOT NULL AUTO_INCREMENT COMMENT '技术主键，自增',
    `dimension_hash`            CHAR(64)      NOT NULL COMMENT '规范化七元组 SHA-256（带长度前缀、空值显式 NULL 标记）',
    `model_code`                VARCHAR(64)   NOT NULL COMMENT '车型 code -> mdm_model.code（应用层松引用）',
    `variant_code`              VARCHAR(64)            DEFAULT NULL COMMENT '可选版本 code -> mdm_variant.code',
    `body_color_option_code`    VARCHAR(64)            DEFAULT NULL COMMENT '车身颜色 Option Code；FULL_IMAGE 业务必填',
    `view_code`                 VARCHAR(16)   NOT NULL COMMENT '视角，本期仅 MAIN',
    `state_code`                VARCHAR(32)   NOT NULL COMMENT '25 个固定车体状态之一',
    `asset_role`                VARCHAR(32)   NOT NULL COMMENT 'FULL_IMAGE / OVERLAY',
    `sort_order`                INT           NOT NULL DEFAULT 0 COMMENT '叠加层顺序；FULL_IMAGE 固定 0',
    `current_object_id`         VARCHAR(36)            DEFAULT NULL COMMENT '当前 EDD-OSS 图片对象 UUID',
    `current_object_key`        VARCHAR(512)           DEFAULT NULL COMMENT '当前 EDD-OSS 对象键',
    `current_access_url`        VARCHAR(1024)          DEFAULT NULL COMMENT '当前图片公有读地址',
    `current_content_type`      VARCHAR(64)            DEFAULT NULL COMMENT '当前图片实际 MIME',
    `current_size_bytes`        BIGINT                 DEFAULT NULL COMMENT '当前图片实际字节数',
    `current_etag`              VARCHAR(255)           DEFAULT NULL COMMENT '当前对象 ETag（不得作为 SHA-256 使用）',
    `pending_object_id`         VARCHAR(36)            DEFAULT NULL COMMENT '初次上传或替换的待确认对象 UUID',
    `pending_object_key`        VARCHAR(512)           DEFAULT NULL COMMENT '待确认对象键',
    `pending_original_filename` VARCHAR(255)           DEFAULT NULL COMMENT '原始文件名（仅元数据，不进入对象键与包内路径）',
    `pending_content_type`      VARCHAR(64)            DEFAULT NULL COMMENT '待上传声明 MIME',
    `pending_declared_size_bytes` BIGINT               DEFAULT NULL COMMENT '待上传声明字节数',
    `pending_expires_at`        DATETIME               DEFAULT NULL COMMENT '上传凭证过期时间',
    `upload_status`             VARCHAR(16)   NOT NULL COMMENT 'PENDING / UPLOADED / FAILED',
    `width`                     INT                    DEFAULT NULL COMMENT '可选声明图片宽度（不宣称已解码鉴定）',
    `height`                    INT                    DEFAULT NULL COMMENT '可选声明图片高度（不宣称已解码鉴定）',
    `description`               VARCHAR(512)           DEFAULT NULL COMMENT '资源说明',
    `source_system`             VARCHAR(32)   NOT NULL DEFAULT 'LOCAL' COMMENT '来源系统，固定 LOCAL',
    `source_id`                 VARCHAR(128)           DEFAULT NULL COMMENT '来源记录标识',
    `source_version`            VARCHAR(64)            DEFAULT NULL COMMENT '来源版本，预留',
    `ingestion_channel`         VARCHAR(16)   NOT NULL DEFAULT 'LOCAL' COMMENT '接入通道，固定 LOCAL',
    `ingestion_time`            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '本地维护时间',
    `source_payload_hash`       VARCHAR(64)            DEFAULT NULL COMMENT '来源消息摘要，预留',
    `version`                   INT           NOT NULL DEFAULT 1 COMMENT '资源业务版本号',
    `effective_from`            DATETIME               DEFAULT NULL COMMENT '生效开始时间',
    `effective_to`              DATETIME               DEFAULT NULL COMMENT '生效结束时间',
    `status`                    VARCHAR(16)   NOT NULL COMMENT 'DRAFT / ACTIVE / INACTIVE',
    `create_by`                 VARCHAR(64)            DEFAULT NULL COMMENT '创建人',
    `create_time`               DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `modify_by`                 VARCHAR(64)            DEFAULT NULL COMMENT '修改人',
    `modify_time`               DATETIME               DEFAULT NULL COMMENT '修改时间',
    `row_version`               INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `row_valid`                 TINYINT       NOT NULL DEFAULT 1 COMMENT '行有效标记：1-有效，0-无效',
    PRIMARY KEY (`id`),
    UNIQUE KEY `UK_VBA_DIMENSION` (`dimension_hash`),
    KEY `IDX_VBA_MODEL_COLOR` (`model_code`, `body_color_option_code`),
    KEY `IDX_VBA_VARIANT` (`variant_code`),
    KEY `IDX_VBA_QUERY` (`state_code`, `asset_role`, `status`),
    KEY `IDX_VBA_PENDING` (`pending_object_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车型 2D 车体图资源表（Product 子域）';

-- ============================================================
-- 2. 车型车体图资源历史快照表（主表 41 字段 + 5 快照字段）
-- ============================================================
CREATE TABLE IF NOT EXISTS `mdm_vehicle_body_asset_history` (
    `snapshot_id`               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '快照主键',
    `entity_id`                 BIGINT                 DEFAULT NULL COMMENT '原资源 id；DRAFT 物理删除后允许为空',
    `operation_type`            VARCHAR(16)   NOT NULL COMMENT 'CREATE/UPLOAD/REPLACE/UPDATE/ACTIVATE/DEACTIVATE/DELETE',
    `snapshot_time`             DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '快照时间',
    `operator`                  VARCHAR(64)            DEFAULT NULL COMMENT '操作人',
    `id`                        BIGINT                 DEFAULT NULL COMMENT '快照时刻的资源技术主键',
    `dimension_hash`            CHAR(64)      NOT NULL COMMENT '维度摘要',
    `model_code`                VARCHAR(64)   NOT NULL COMMENT '车型 code',
    `variant_code`              VARCHAR(64)            DEFAULT NULL COMMENT '版本 code',
    `body_color_option_code`    VARCHAR(64)            DEFAULT NULL COMMENT '车身颜色 Option Code',
    `view_code`                 VARCHAR(16)   NOT NULL COMMENT '视角',
    `state_code`                VARCHAR(32)   NOT NULL COMMENT '车体状态',
    `asset_role`                VARCHAR(32)   NOT NULL COMMENT '资源形态',
    `sort_order`                INT           NOT NULL DEFAULT 0 COMMENT '排序',
    `current_object_id`         VARCHAR(36)            DEFAULT NULL COMMENT '当前对象 UUID',
    `current_object_key`        VARCHAR(512)           DEFAULT NULL COMMENT '当前对象键',
    `current_access_url`        VARCHAR(1024)          DEFAULT NULL COMMENT '当前对象访问地址',
    `current_content_type`      VARCHAR(64)            DEFAULT NULL COMMENT '当前对象 MIME',
    `current_size_bytes`        BIGINT                 DEFAULT NULL COMMENT '当前对象字节数',
    `current_etag`              VARCHAR(255)           DEFAULT NULL COMMENT '当前对象 ETag',
    `pending_object_id`         VARCHAR(36)            DEFAULT NULL COMMENT '待确认对象 UUID',
    `pending_object_key`        VARCHAR(512)           DEFAULT NULL COMMENT '待确认对象键',
    `pending_original_filename` VARCHAR(255)           DEFAULT NULL COMMENT '待上传原始文件名',
    `pending_content_type`      VARCHAR(64)            DEFAULT NULL COMMENT '待上传声明 MIME',
    `pending_declared_size_bytes` BIGINT               DEFAULT NULL COMMENT '待上传声明字节数',
    `pending_expires_at`        DATETIME               DEFAULT NULL COMMENT '上传凭证过期时间',
    `upload_status`             VARCHAR(16)   NOT NULL COMMENT 'PENDING / UPLOADED / FAILED',
    `width`                     INT                    DEFAULT NULL COMMENT '声明宽度',
    `height`                    INT                    DEFAULT NULL COMMENT '声明高度',
    `description`               VARCHAR(512)           DEFAULT NULL COMMENT '资源说明',
    `source_system`             VARCHAR(32)   NOT NULL DEFAULT 'LOCAL' COMMENT '来源系统',
    `source_id`                 VARCHAR(128)           DEFAULT NULL COMMENT '来源记录标识',
    `source_version`            VARCHAR(64)            DEFAULT NULL COMMENT '来源版本',
    `ingestion_channel`         VARCHAR(16)   NOT NULL DEFAULT 'LOCAL' COMMENT '接入通道',
    `ingestion_time`            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '接入时间',
    `source_payload_hash`       VARCHAR(64)            DEFAULT NULL COMMENT '来源摘要',
    `version`                   INT           NOT NULL COMMENT '快照时刻业务版本号',
    `effective_from`            DATETIME               DEFAULT NULL COMMENT '生效开始时间',
    `effective_to`              DATETIME               DEFAULT NULL COMMENT '生效结束时间',
    `status`                    VARCHAR(16)   NOT NULL COMMENT 'DRAFT / ACTIVE / INACTIVE',
    `create_by`                 VARCHAR(64)            DEFAULT NULL COMMENT '创建人',
    `create_time`               DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `modify_by`                 VARCHAR(64)            DEFAULT NULL COMMENT '修改人',
    `modify_time`               DATETIME               DEFAULT NULL COMMENT '修改时间',
    `row_version`               INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `row_valid`                 TINYINT       NOT NULL DEFAULT 1 COMMENT '行有效标记',
    PRIMARY KEY (`snapshot_id`),
    KEY `IDX_VBAH_ENTITY_VERSION` (`entity_id`, `version`),
    KEY `IDX_VBAH_SNAPSHOT_TIME` (`entity_id`, `snapshot_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车型车体图资源历史快照表（Product 子域）';

-- ============================================================
-- 3. 车型车体图离线资源包主表
-- ============================================================
CREATE TABLE IF NOT EXISTS `mdm_vehicle_body_package` (
    `id`                     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '内部主键',
    `package_id`             VARCHAR(36)  NOT NULL COMMENT '资源包 UUID 外部标识',
    `scope_hash`             CHAR(64)     NOT NULL COMMENT 'Model+Color 规范化 SHA-256',
    `active_scope_hash`      CHAR(64)              DEFAULT NULL COMMENT 'GENERATING 时等于 scope_hash，终态置 NULL',
    `request_id`             VARCHAR(128) NOT NULL COMMENT '发布幂等键',
    `model_code`             VARCHAR(64)  NOT NULL COMMENT '车型 code',
    `body_color_option_code` VARCHAR(64)  NOT NULL COMMENT '车身颜色 Option Code',
    `package_version`        BIGINT       NOT NULL COMMENT '作用域内严格递增版本',
    `snapshot_hash`          CHAR(64)     NOT NULL COMMENT '冻结资源清单 SHA-256',
    `status`                 VARCHAR(16)  NOT NULL COMMENT 'GENERATING / READY / FAILED',
    `failure_reason`         VARCHAR(128)          DEFAULT NULL COMMENT '稳定失败原因（不保存异常堆栈）',
    `oss_object_id`          VARCHAR(36)           DEFAULT NULL COMMENT '私有资源包 OSS 对象 UUID，READY 必填',
    `oss_object_key`         VARCHAR(512)          DEFAULT NULL COMMENT '私有资源包对象键，READY 必填',
    `size_bytes`             BIGINT                DEFAULT NULL COMMENT '整包实际字节数',
    `sha256`                 CHAR(64)              DEFAULT NULL COMMENT '整包 SHA-256（小写十六进制）',
    `manifest_sha256`        CHAR(64)              DEFAULT NULL COMMENT 'manifest.json SHA-256',
    `published_at`           DATETIME              DEFAULT NULL COMMENT 'READY 发布时间',
    `create_by`              VARCHAR(64)           DEFAULT NULL COMMENT '创建人',
    `create_time`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `modify_by`              VARCHAR(64)           DEFAULT NULL COMMENT '修改人',
    `modify_time`            DATETIME              DEFAULT NULL COMMENT '修改时间',
    `row_version`            INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `row_valid`              TINYINT      NOT NULL DEFAULT 1 COMMENT '行有效标记',
    PRIMARY KEY (`id`),
    UNIQUE KEY `UK_VBP_PACKAGE_ID` (`package_id`),
    UNIQUE KEY `UK_VBP_REQUEST` (`scope_hash`, `request_id`),
    UNIQUE KEY `UK_VBP_VERSION` (`scope_hash`, `package_version`),
    UNIQUE KEY `UK_VBP_ACTIVE_SCOPE` (`active_scope_hash`),
    UNIQUE KEY `UK_VBP_OBJECT` (`oss_object_id`),
    KEY `IDX_VBP_CURRENT` (`scope_hash`, `status`, `package_version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车型车体图离线资源包表（Product 子域）';

-- ============================================================
-- 4. 车型车体图资源包快照项表
-- ============================================================
CREATE TABLE IF NOT EXISTS `mdm_vehicle_body_package_item` (
    `id`                     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '技术主键',
    `package_id`             VARCHAR(36)  NOT NULL COMMENT '所属资源包 UUID',
    `asset_id`               BIGINT       NOT NULL COMMENT '来源 VehicleBodyAsset.id',
    `asset_version`          INT          NOT NULL COMMENT '发布时资源业务版本',
    `model_code`             VARCHAR(64)  NOT NULL COMMENT '车型 code',
    `variant_code`           VARCHAR(64)           DEFAULT NULL COMMENT '可选 Variant 覆盖维度',
    `body_color_option_code` VARCHAR(64)           DEFAULT NULL COMMENT '颜色维度；颜色无关 OVERLAY 可为空',
    `view_code`              VARCHAR(16)  NOT NULL COMMENT '视角',
    `state_code`             VARCHAR(32)  NOT NULL COMMENT '固定车体状态',
    `asset_role`             VARCHAR(32)  NOT NULL COMMENT 'FULL_IMAGE / OVERLAY',
    `sort_order`             INT          NOT NULL DEFAULT 0 COMMENT '叠加层顺序',
    `source_object_id`       VARCHAR(36)  NOT NULL COMMENT '发布时 current OSS 对象 UUID',
    `source_object_key`      VARCHAR(512) NOT NULL COMMENT '发布时 current OSS 对象键',
    `source_access_url`      VARCHAR(1024) NOT NULL COMMENT '发布时冻结的源对象公有读地址（保证快照隔离）',
    `package_path`           VARCHAR(512) NOT NULL COMMENT '系统生成安全相对路径',
    `content_type`           VARCHAR(64)  NOT NULL COMMENT 'image/jpeg、image/png 或 image/webp',
    `size_bytes`             BIGINT       NOT NULL COMMENT '源图片字节数',
    `width`                  INT                   DEFAULT NULL COMMENT '可选声明宽度',
    `height`                 INT                   DEFAULT NULL COMMENT '可选声明高度',
    `file_sha256`            CHAR(64)              DEFAULT NULL COMMENT '打包时计算的逐文件 SHA-256',
    `create_by`              VARCHAR(64)           DEFAULT NULL COMMENT '创建人',
    `create_time`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `modify_by`              VARCHAR(64)           DEFAULT NULL COMMENT '修改人',
    `modify_time`            DATETIME              DEFAULT NULL COMMENT '修改时间',
    `row_version`            INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `row_valid`              TINYINT      NOT NULL DEFAULT 1 COMMENT '行有效标记',
    PRIMARY KEY (`id`),
    UNIQUE KEY `UK_VBPI_ASSET` (`package_id`, `asset_id`),
    UNIQUE KEY `UK_VBPI_PATH` (`package_id`, `package_path`),
    KEY `IDX_VBPI_PACKAGE` (`package_id`, `sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车型车体图资源包快照项表（Product 子域）';

-- ============================================================
-- 5. 车型车体图资源包版本序列表
-- ============================================================
CREATE TABLE IF NOT EXISTS `mdm_vehicle_body_package_seq` (
    `scope_hash`   CHAR(64)     NOT NULL COMMENT 'Model+Color 规范化 SHA-256，主键',
    `next_version` BIGINT       NOT NULL DEFAULT 1 COMMENT '下一可分配 package_version',
    `create_by`    VARCHAR(64)           DEFAULT NULL COMMENT '创建人',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `modify_by`    VARCHAR(64)           DEFAULT NULL COMMENT '修改人',
    `modify_time`  DATETIME              DEFAULT NULL COMMENT '修改时间',
    `row_version`  INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `row_valid`    TINYINT      NOT NULL DEFAULT 1 COMMENT '行有效标记',
    PRIMARY KEY (`scope_hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车型车体图资源包版本序列表（Product 子域）';
