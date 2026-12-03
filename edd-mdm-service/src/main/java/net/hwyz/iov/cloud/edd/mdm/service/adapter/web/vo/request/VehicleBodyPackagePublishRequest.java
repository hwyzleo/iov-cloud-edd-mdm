package net.hwyz.iov.cloud.edd.mdm.service.adapter.web.vo.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MPT 车型车体图资源包发布请求（MDM-DSN-CR-042 §6.1）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackagePublishRequest {

    private String modelCode;
    private String bodyColorOptionCode;
    private String requestId;

}
