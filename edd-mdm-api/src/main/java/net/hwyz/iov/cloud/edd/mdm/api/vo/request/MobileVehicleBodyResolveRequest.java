package net.hwyz.iov.cloud.edd.mdm.api.vo.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车体图移动端解析请求（MDM-DSN-CR-044 §2.1 / US-142）
 * <p>
 * 两种输入形态互斥且完整：
 * 1) configurationCode；
 * 2) modelCode + bodyColorOptionCode（variantCode 可选）。
 * 不接收、不解析 VIN；不得从名称、VIN 或文件名推断颜色。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MobileVehicleBodyResolveRequest {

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
     * 车辆完整选装 Option Code 集合（可选）
     * <p>
     * MDM 不做条件裁剪：资源包仍按 Model+Color 定位，客户端按 manifest 每项的 appliesTo 自行筛选与叠加。
     */
    private java.util.List<String> optionCodes;

}
