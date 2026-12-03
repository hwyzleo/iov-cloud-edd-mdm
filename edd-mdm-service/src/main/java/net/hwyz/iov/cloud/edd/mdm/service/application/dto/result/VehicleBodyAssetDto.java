package net.hwyz.iov.cloud.edd.mdm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车型车体图资源结果（MDM-DSN-CR-042 §3.1）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyAssetDto {

    /**
     * 资源主键
     */
    private Long id;
    /**
     * 维度摘要
     */
    private String dimensionHash;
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
     * 适用外饰选装条件 Option Code（升序，无条件为空列表），MDM-DSN-CR-043 §11.6
     */
    private java.util.List<String> appliesToOptionCodes;
    /**
     * 适用外饰选装条件码数量，无条件为 0
     */
    private Integer appliesToCount;
    /**
     * 上传状态
     */
    private String uploadStatus;
    /**
     * 生命周期状态
     */
    private String status;
    /**
     * 业务版本号
     */
    private Integer version;
    /**
     * 当前 EDD-OSS 对象标识
     */
    private String currentObjectId;
    /**
     * 当前 EDD-OSS 对象键
     */
    private String currentObjectKey;
    /**
     * 当前图片访问地址
     */
    private String currentAccessUrl;
    /**
     * 当前图片 MIME
     */
    private String currentContentType;
    /**
     * 当前图片字节数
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
     * 待上传原始文件名
     */
    private String pendingOriginalFilename;
    /**
     * 待上传声明字节数
     */
    private Long pendingDeclaredSizeBytes;
    /**
     * 上传凭证过期时间
     */
    private java.util.Date pendingExpiresAt;
    /**
     * 声明宽度
     */
    private Integer width;
    /**
     * 声明高度
     */
    private Integer height;
    /**
     * 资源说明
     */
    private String description;
    /**
     * 生效开始时间
     */
    private java.util.Date effectiveFrom;
    /**
     * 生效结束时间
     */
    private java.util.Date effectiveTo;
    /**
     * 创建人
     */
    private String createBy;
    /**
     * 创建时间
     */
    private java.util.Date createTime;
    /**
     * 修改人
     */
    private String modifyBy;
    /**
     * 修改时间
     */
    private java.util.Date modifyTime;

}
