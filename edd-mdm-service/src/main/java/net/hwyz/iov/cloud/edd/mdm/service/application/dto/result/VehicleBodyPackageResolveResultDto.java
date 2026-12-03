package net.hwyz.iov.cloud.edd.mdm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车型车体图资源包查询结果（MDM-DSN-CR-042 F33 / §6.2）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackageResolveResultDto {

    /**
     * 资源包外部标识
     */
    private String packageId;
    /**
     * 版本号
     */
    private Long packageVersion;
    /**
     * 车型 code
     */
    private String modelCode;
    /**
     * 车身颜色 Option Code
     */
    private String bodyColorOptionCode;
    /**
     * 解析得到的版本 code
     */
    private String resolvedVariantCode;
    /**
     * 固定 READY
     */
    private String status;
    /**
     * 整包字节数
     */
    private Long sizeBytes;
    /**
     * 整包 SHA-256
     */
    private String sha256;
    /**
     * manifest.json SHA-256
     */
    private String manifestSha256;
    /**
     * 发布时间
     */
    private java.util.Date publishedAt;
    /**
     * 短期下载地址（不落库、不写日志）
     */
    private String downloadUrl;
    /**
     * 下载地址过期时间，epoch milliseconds
     */
    private Long downloadExpiresAt;

}
