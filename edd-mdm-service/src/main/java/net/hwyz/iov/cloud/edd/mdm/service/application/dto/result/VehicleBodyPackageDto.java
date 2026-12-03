package net.hwyz.iov.cloud.edd.mdm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 车型车体图资源包结果（MDM-DSN-CR-042 §3.5）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackageDto {

    /**
     * 资源包外部标识
     */
    private String packageId;
    /**
     * 车型 code
     */
    private String modelCode;
    /**
     * 车身颜色 Option Code
     */
    private String bodyColorOptionCode;
    /**
     * 作用域内版本号
     */
    private Long packageVersion;
    /**
     * GENERATING / READY / FAILED
     */
    private String status;
    /**
     * 稳定失败原因
     */
    private String failureReason;
    /**
     * 快照摘要
     */
    private String snapshotHash;
    /**
     * 私有资源包对象标识
     */
    private String ossObjectId;
    /**
     * 私有资源包对象键
     */
    private String ossObjectKey;
    /**
     * 整包字节数
     */
    private Long sizeBytes;
    /**
     * 整包 SHA-256
     */
    private String sha256;
    /**
     * manifest.json SHA-256
     */
    private String manifestSha256;
    /**
     * 发布时间
     */
    private java.util.Date publishedAt;
    /**
     * 创建人
     */
    private String createBy;
    /**
     * 创建时间
     */
    private java.util.Date createTime;
    /**
     * 快照项
     */
    private java.util.List<VehicleBodyPackageItemDto> items;

}
