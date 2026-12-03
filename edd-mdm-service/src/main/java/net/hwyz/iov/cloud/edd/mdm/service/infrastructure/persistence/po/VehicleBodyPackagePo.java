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
 * 车型车体图离线资源包持久化对象（Product 子域，MDM-DSN-CR-042 §4.3）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("mdm_vehicle_body_package")
public class VehicleBodyPackagePo {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String packageId;
    private String scopeHash;
    private String activeScopeHash;
    private String requestId;
    private String modelCode;
    private String bodyColorOptionCode;
    private Long packageVersion;
    private String snapshotHash;
    private String status;
    private String failureReason;
    private String ossObjectId;
    private String ossObjectKey;
    private Long sizeBytes;
    private String sha256;
    private String manifestSha256;
    private Date publishedAt;
    private String createBy;
    private Date createTime;
    private String modifyBy;
    private Date modifyTime;
    private Integer rowVersion;
    private Boolean rowValid;
}
