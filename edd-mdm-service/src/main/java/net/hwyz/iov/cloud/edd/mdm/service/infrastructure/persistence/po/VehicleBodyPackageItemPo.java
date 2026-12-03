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
 * 车型车体图资源包快照项持久化对象（Product 子域，MDM-DSN-CR-042 §4.4）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("mdm_vehicle_body_package_item")
public class VehicleBodyPackageItemPo {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String packageId;
    private Long assetId;
    private Integer assetVersion;
    private String modelCode;
    private String variantCode;
    private String bodyColorOptionCode;
    private String viewCode;
    private String stateCode;
    private String assetRole;
    private Integer sortOrder;
    private String appliesToOptionCodes;
    private String appliesToHash;
    private String sourceObjectId;
    private String sourceObjectKey;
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
