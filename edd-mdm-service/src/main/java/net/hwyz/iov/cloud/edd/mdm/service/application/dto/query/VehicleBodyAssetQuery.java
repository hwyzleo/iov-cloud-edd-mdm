package net.hwyz.iov.cloud.edd.mdm.service.application.dto.query;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车型车体图资源列表查询条件（MDM-DSN-CR-042 §6.1）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyAssetQuery {

    /**
     * 页码，默认 1
     */
    private Integer page;
    /**
     * 每页条数，默认 10
     */
    private Integer size;
    /**
     * 车型 code
     */
    private String modelCode;
    /**
     * 版本 code
     */
    private String variantCode;
    /**
     * 车身颜色 Option Code
     */
    private String bodyColorOptionCode;
    /**
     * 车体状态
     */
    private String stateCode;
    /**
     * 资源形态
     */
    private String assetRole;
    /**
     * 生命周期状态
     */
    private String status;
    /**
     * 适用选装 Option Code 筛选（命中条件数组），MDM-DSN-CR-043 §11.6
     */
    private String optionCode;

}
