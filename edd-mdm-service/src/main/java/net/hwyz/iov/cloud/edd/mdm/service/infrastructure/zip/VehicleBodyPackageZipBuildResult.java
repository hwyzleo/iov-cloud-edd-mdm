package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.zip;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.nio.file.Path;
import java.util.Map;

/**
 * 车型车体图资源包 ZIP 构建结果（Product 子域，MDM-DSN-CR-042 F32）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackageZipBuildResult {

    /**
     * 本地临时 ZIP 文件，调用方负责清理
     */
    private Path file;
    /**
     * 整包字节数
     */
    private Long sizeBytes;
    /**
     * 整包 SHA-256（小写十六进制），由打包过程实际计算
     */
    private String sha256;
    /**
     * manifest.json 的 SHA-256
     */
    private String manifestSha256;
    /**
     * 逐文件 SHA-256：assetId -> sha256
     */
    private Map<Long, String> fileSha256;

}
