package net.hwyz.iov.cloud.edd.mdm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车型车体图资源历史快照结果（MDM-DSN-CR-042 §4.2）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyAssetHistoryDto {

    /**
     * 快照主键
     */
    private Long snapshotId;
    /**
     * 资源主键
     */
    private Long entityId;
    /**
     * 操作类型
     */
    private String operationType;
    /**
     * 快照时间
     */
    private java.util.Date snapshotTime;
    /**
     * 操作人
     */
    private String operator;
    /**
     * 快照时刻业务版本号
     */
    private Integer version;
    /**
     * 生命周期状态
     */
    private String status;
    /**
     * 上传状态
     */
    private String uploadStatus;
    /**
     * 车型 code
     */
    private String modelCode;
    /**
     * 版本 code
     */
    private String variantCode;
    /**
     * 车身颜色 Option Code
     */
    private String bodyColorOptionCode;
    /**
     * 视角
     */
    private String viewCode;
    /**
     * 车体状态
     */
    private String stateCode;
    /**
     * 资源形态
     */
    private String assetRole;
    /**
     * 排序
     */
    private Integer sortOrder;
    /**
     * 快照时刻适用外饰选装条件 Option Code（升序，无条件为空列表）
     */
    private java.util.List<String> appliesToOptionCodes;
    /**
     * 当前对象标识
     */
    private String currentObjectId;
    /**
     * 当前对象键
     */
    private String currentObjectKey;
    /**
     * 当前对象 MIME
     */
    private String currentContentType;
    /**
     * 当前对象字节数
     */
    private Long currentSizeBytes;
    /**
     * 当前对象 ETag
     */
    private String currentEtag;
    /**
     * 待确认对象标识
     */
    private String pendingObjectId;
    /**
     * 资源说明
     */
    private String description;

}
