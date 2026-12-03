package net.hwyz.iov.cloud.edd.mdm.service.adapter.web.vo.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MPT 车型车体图资源元数据修改请求（MDM-DSN-CR-042 §6.1）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyAssetUpdateRequest {

    private String modelCode;
    private String variantCode;
    private String bodyColorOptionCode;
    private String viewCode;
    private String stateCode;
    private String assetRole;
    private Integer sortOrder;
    private Integer width;
    private Integer height;
    private String description;

}
