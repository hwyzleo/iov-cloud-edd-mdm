package net.hwyz.iov.cloud.edd.mdm.service.application.dto.query;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车型车体图资源包列表查询条件（MDM-DSN-CR-042 §6.1）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackageQuery {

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
     * 车身颜色 Option Code
     */
    private String bodyColorOptionCode;
    /**
     * 资源包状态
     */
    private String status;

}
