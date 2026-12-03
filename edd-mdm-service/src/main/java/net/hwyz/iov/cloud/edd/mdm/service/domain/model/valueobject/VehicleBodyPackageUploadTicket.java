package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * EDD-OSS 私有资源包上传票据（Product 子域，MDM-DSN-CR-042 F32 / §7）
 * <p>
 * headers 为 PUT 时必须原样携带的强制头（Content-Type 与摘要元数据头）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackageUploadTicket {

    private String objectId;
    private String objectKey;
    private String uploadUrl;
    private String httpMethod;
    private Map<String, String> headers;
    /**
     * 预签名过期时间，epoch milliseconds
     */
    private Long expiresAt;
    /**
     * 服务端生效的单对象上限
     */
    private Long maxSizeBytes;

}
