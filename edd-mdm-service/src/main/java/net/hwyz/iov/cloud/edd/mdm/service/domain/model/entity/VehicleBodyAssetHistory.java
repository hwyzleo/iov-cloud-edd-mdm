package net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOperationType;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyUploadStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;

import java.util.Date;

/**
 * 车型车体图资源历史快照实体（Product 子域，MDM-DSN-CR-042 §4.2）
 * <p>
 * 快照体与主表同名字段保持快照时刻值，另含快照主键、原实体 id、操作类型、快照时间与操作人。
 * 任何快照均不保存预签名 URL。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyAssetHistory {

    private Long snapshotId;
    private Long entityId;
    private VehicleBodyOperationType operationType;
    private Date snapshotTime;
    private String operator;

    private Long id;
    private String dimensionHash;
    private String modelCode;
    private String variantCode;
    private String bodyColorOptionCode;
    private VehicleBodyViewCode viewCode;
    private VehicleBodyState stateCode;
    private VehicleBodyAssetRole assetRole;
    private Integer sortOrder;
    /**
     * 快照时刻适用选装条件规范化 JSON 数组（MDM-DSN-CR-043 §11.2）
     */
    private String appliesToOptionCodes;
    /**
     * 快照时刻适用选装条件摘要
     */
    private String appliesToHash;
    /**
     * 快照时刻适用选装条件码数量
     */
    private Integer appliesToCount;

    private String currentObjectId;
    private String currentObjectKey;
    private String currentAccessUrl;
    private String currentContentType;
    private Long currentSizeBytes;
    private String currentEtag;

    private String pendingObjectId;
    private String pendingObjectKey;
    private String pendingOriginalFilename;
    private String pendingContentType;
    private Long pendingDeclaredSizeBytes;
    private Date pendingExpiresAt;
    private VehicleBodyUploadStatus uploadStatus;

    private Integer width;
    private Integer height;
    private String description;

    private String sourceSystem;
    private String sourceId;
    private String sourceVersion;
    private String ingestionChannel;
    private Date ingestionTime;
    private String sourcePayloadHash;

    private Integer version;
    private Date effectiveFrom;
    private Date effectiveTo;
    private VehicleBodyAssetStatus status;

    private String createBy;
    private Date createTime;
    private String modifyBy;
    private Date modifyTime;
    private Integer rowVersion;
    private Boolean rowValid;

}
