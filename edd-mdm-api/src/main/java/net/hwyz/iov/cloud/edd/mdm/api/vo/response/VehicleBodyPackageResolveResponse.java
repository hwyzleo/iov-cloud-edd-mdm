package net.hwyz.iov.cloud.edd.mdm.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 车型车体图资源包解析响应（MDM-DSN-CR-042 §6.2）
 * <p>
 * downloadUrl 为短期凭证，不是资源永久标识；调用方以 packageId + packageVersion + sha256
 * 作为缓存键与完整性校验依据。无 READY 返回 812155，颜色未解析返回 812151，OSS 故障返回 812154。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackageResolveResponse {

    /**
     * 资源包外部标识
     */
    private String packageId;
    /**
     * 作用域内版本号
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
     * 解析得到的版本 code，供包内选择使用
     */
    private String resolvedVariantCode;
    /**
     * 状态，固定 READY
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
    private Date publishedAt;
    /**
     * 短期下载地址
     */
    private String downloadUrl;
    /**
     * 下载地址过期时间，epoch milliseconds
     */
    private Long downloadExpiresAt;

}
