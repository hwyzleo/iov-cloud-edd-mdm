package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 私有资源包短期下载地址（Product 子域，MDM-DSN-CR-042 F33）
 * <p>
 * 短期凭证，不落库、不写日志。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackageDownloadUrl {

    private String downloadUrl;
    /**
     * 过期时间，epoch milliseconds
     */
    private Long expiresAt;

}
