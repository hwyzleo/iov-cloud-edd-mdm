package net.hwyz.iov.cloud.edd.mdm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车型车体图资源包快照项结果（MDM-DSN-CR-042 §4.4）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackageItemDto {

    /**
     * 快照项主键
     */
    private Long id;
    /**
     * 来源资源主键
     */
    private Long assetId;
    /**
     * 发布时资源版本
     */
    private Integer assetVersion;
    /**
     * 版本维度
     */
    private String variantCode;
    /**
     * 颜色维度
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
     * 发布时冻结的适用外饰选装条件 Option Code（升序，无条件为空列表），MDM-DSN-CR-043 §11.6
     */
    private java.util.List<String> appliesToOptionCodes;
    /**
     * 源对象标识
     */
    private String sourceObjectId;
    /**
     * 源对象键
     */
    private String sourceObjectKey;
    /**
     * 包内路径
     */
    private String packagePath;
    /**
     * MIME
     */
    private String contentType;
    /**
     * 源图片字节数
     */
    private Long sizeBytes;
    /**
     * 声明宽度
     */
    private Integer width;
    /**
     * 声明高度
     */
    private Integer height;
    /**
     * 逐文件 SHA-256
     */
    private String fileSha256;

}
