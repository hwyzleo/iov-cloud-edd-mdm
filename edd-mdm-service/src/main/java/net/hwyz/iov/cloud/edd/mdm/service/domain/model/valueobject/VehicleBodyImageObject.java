package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * EDD-OSS 已核验图片对象（Product 子域，MDM-DSN-CR-042 F30）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyImageObject {

    private String objectId;
    private String objectKey;
    /**
     * 图片公有读访问地址（仅用于预览与打包读取）
     */
    private String accessUrl;
    private String contentType;
    private Long sizeBytes;
    private String etag;
    /**
     * EDD-OSS 对象状态，必须为 UPLOADED 才可写入 current
     */
    private String status;

    /**
     * 判断是否已核验上传完成。
     *
     * @return true 表示 UPLOADED
     */
    public boolean isUploaded() {
        return "UPLOADED".equalsIgnoreCase(status);
    }

}
