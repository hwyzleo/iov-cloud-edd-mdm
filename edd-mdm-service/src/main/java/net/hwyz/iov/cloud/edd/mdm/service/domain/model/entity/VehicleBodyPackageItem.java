package net.hwyz.iov.cloud.edd.mdm.service.domain.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;

import java.util.Date;

/**
 * 车型车体图资源包快照项（Product 子域，MDM-DSN-CR-042 §3.5、§4.4）
 * <p>
 * 发布事务中冻结资源维度、assetId/version、源 OSS 对象、包内路径、MIME、大小与排序，之后不可变；
 * fileSha256 由打包过程实际计算后回填。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackageItem {

    private Long id;
    private String packageId;
    private Long assetId;
    private Integer assetVersion;
    private String modelCode;
    private String variantCode;
    private String bodyColorOptionCode;
    private VehicleBodyViewCode viewCode;
    private VehicleBodyState stateCode;
    private VehicleBodyAssetRole assetRole;
    private Integer sortOrder;
    /**
     * 发布时冻结的适用选装条件规范化 JSON 数组（MDM-DSN-CR-043 §11.2）
     */
    private String appliesToOptionCodes;
    /**
     * 发布时冻结的适用选装条件摘要
     */
    private String appliesToHash;
    private String sourceObjectId;
    private String sourceObjectKey;
    /**
     * 发布时冻结的源对象公有读地址，保证打包读取不被后续替换影响
     */
    private String sourceAccessUrl;
    private String packagePath;
    private String contentType;
    private Long sizeBytes;
    private Integer width;
    private Integer height;
    private String fileSha256;

    private String createBy;
    private Date createTime;
    private String modifyBy;
    private Date modifyTime;
    private Integer rowVersion;
    private Boolean rowValid;

}
