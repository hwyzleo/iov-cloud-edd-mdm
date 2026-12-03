package net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车型车体图资源替换上传任务命令（MDM-DSN-CR-042 F30）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyAssetReplaceCmd {

    /**
     * 原始文件名，仅元数据
     */
    private String originalFilename;
    /**
     * 声明 MIME
     */
    private String contentType;
    /**
     * 声明字节数
     */
    private Long sizeBytes;
    /**
     * 操作人
     */
    private String operator;

}
