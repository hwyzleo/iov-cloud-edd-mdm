package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * EDD-OSS 图片上传票据（Product 子域，MDM-DSN-CR-042 F30）
 * <p>
 * 预签名 uploadUrl 只在申请响应当次返回给 MPT，不落库、不进入历史或日志。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyImageUploadTicket {

    private String objectId;
    private String objectKey;
    private String uploadUrl;
    private String httpMethod;
    private String contentType;
    /**
     * 预签名过期时间，epoch milliseconds
     */
    private Long expiresAt;

}
