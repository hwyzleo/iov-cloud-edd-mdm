package net.hwyz.iov.cloud.edd.mdm.api.vo.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车型车体图资源包解析请求（MDM-DSN-CR-042 §6.2）
 * <p>
 * 两种输入形态互斥且完整：
 * 1) configurationCode；
 * 2) modelCode + bodyColorOptionCode（variantCode 可选）。
 * 不得从车型名称、VIN 或文件名推断颜色。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyPackageResolveRequest {

    /**
     * 配置 code，与显式维度二选一
     */
    private String configurationCode;
    /**
     * 车型 code（显式路径）
     */
    private String modelCode;
    /**
     * 版本 code（显式路径，可选）
     */
    private String variantCode;
    /**
     * 车身颜色 Option Code（显式路径）
     */
    private String bodyColorOptionCode;
    /**
     * 车辆完整选装 Option Code 集合（可选，MDM-DSN-CR-043 §11.6）
     * <p>
     * 本期不参与包定位（资源包仍按 Model+Color 发布），仅作为客户端契约预留位；
     * 条件筛选由客户端读取 manifest 的 appliesTo 完成。
     */
    private java.util.List<String> optionCodes;

}
