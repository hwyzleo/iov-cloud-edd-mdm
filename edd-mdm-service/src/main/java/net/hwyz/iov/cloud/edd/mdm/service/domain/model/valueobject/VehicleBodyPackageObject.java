package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * EDD-OSS 已核验私有资源包对象（Product 子域，MDM-DSN-CR-042 F32）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackageObject {

    private String objectId;
    private String objectKey;
    private Long sizeBytes;
    /**
     * 服务端观察到的摘要（对象元数据声明值）
     */
    private String sha256Hex;
    private String etag;
    private String contentType;
    private String status;
    private String failureReason;

    /**
     * 判断是否核验通过。
     *
     * @return true 表示 UPLOADED
     */
    public boolean isUploaded() {
        return "UPLOADED".equalsIgnoreCase(status);
    }

}
