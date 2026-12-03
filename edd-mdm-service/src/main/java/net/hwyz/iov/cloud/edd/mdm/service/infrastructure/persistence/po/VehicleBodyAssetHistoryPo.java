package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 车型车体图资源历史快照持久化对象（Product 子域，MDM-DSN-CR-042 §4.2）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("mdm_vehicle_body_asset_history")
public class VehicleBodyAssetHistoryPo {

    @TableId(type = IdType.AUTO)
    private Long snapshotId;
    private Long entityId;
    private String operationType;
    private Date snapshotTime;
    private String operator;
    private String dimensionHash;
    private String modelCode;
    private String variantCode;
    private String bodyColorOptionCode;
    private String viewCode;
    private String stateCode;
    private String assetRole;
    private Integer sortOrder;
    private String appliesToOptionCodes;
    private String appliesToHash;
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
    private String uploadStatus;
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
    private String status;
    private String createBy;
    private Date createTime;
    private String modifyBy;
    private Date modifyTime;
    private Integer rowVersion;
    private Boolean rowValid;
}
