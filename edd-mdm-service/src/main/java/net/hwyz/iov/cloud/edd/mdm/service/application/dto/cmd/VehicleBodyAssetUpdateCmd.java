package net.hwyz.iov.cloud.edd.mdm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车型车体图资源元数据修改命令（MDM-DSN-CR-042 §6.1）
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyAssetUpdateCmd {

    /**
     * 车型 code，必填
     */
    private String modelCode;
    /**
     * 版本 code，可选；非空时须属于 modelCode
     */
    private String variantCode;
    /**
     * 车身颜色 Option Code；FULL_IMAGE 必填
     */
    private String bodyColorOptionCode;
    /**
     * 视角，本期仅 MAIN，缺省 MAIN
     */
    private String viewCode;
    /**
     * 固定车体状态，缺省 NORMAL
     */
    private String stateCode;
    /**
     * FULL_IMAGE / OVERLAY
     */
    private String assetRole;
    /**
     * 叠加层顺序；FULL_IMAGE 固定 0
     */
    private Integer sortOrder;
    /**
     * 适用外饰选装 Option Code 集合；null 表示不修改，空集合表示清空（MDM-DSN-CR-043 §11.6）
     */
    private java.util.List<String> appliesToOptionCodes;
    /**
     * 可选声明宽度
     */
    private Integer width;
    /**
     * 可选声明高度
     */
    private Integer height;
    /**
     * 资源说明
     */
    private String description;
    /**
     * 操作人
     */
    private String operator;

}
