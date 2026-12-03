package net.hwyz.iov.cloud.edd.mdm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


/**
 * 车型车体图上传票据结果（MDM-DSN-CR-042 F30）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyAssetUploadResultDto {

    /**
     * 资源信息（不含预签名地址）
     */
    private VehicleBodyAssetDto asset;
    /**
     * EDD-OSS 对象标识
     */
    private String objectId;
    /**
     * EDD-OSS 对象键
     */
    private String objectKey;
    /**
     * 预签名 PUT 地址（短期凭证，不落库）
     */
    private String uploadUrl;
    /**
     * 上传方法，固定 PUT
     */
    private String httpMethod;
    /**
     * 上传时必须携带的 Content-Type
     */
    private String contentType;
    /**
     * 预签名过期时间，epoch milliseconds
     */
    private Long expiresAt;

}
