package net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车型车体图资源包发布命令（MDM-DSN-CR-042 §6.1）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackagePublishCmd {

    /**
     * 车型 code，必填
     */
    private String modelCode;
    /**
     * 车身颜色 Option Code，必填
     */
    private String bodyColorOptionCode;
    /**
     * 发布幂等键，必填
     */
    private String requestId;
    /**
     * 操作人
     */
    private String operator;

}
