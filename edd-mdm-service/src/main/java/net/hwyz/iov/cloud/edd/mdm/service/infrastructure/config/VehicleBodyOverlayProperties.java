package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 车型车体图叠加层适用选装条件参数（Product 子域，MDM-DSN-CR-043 §11.3）
 * <p>
 * 允许作为 OVERLAY 适用条件的外饰选项族白名单与单层条件码数量上限均由配置决定，
 * 禁止在代码中硬编码；默认值与 MDM-DSN-CR-043 §11.3 保持一致。
 *
 * @author hwyz_leo
 */
@Data
@Component
@ConfigurationProperties(prefix = "edd.mdm.vehicle-body.overlay")
public class VehicleBodyOverlayProperties {

    /**
     * 单个叠加层允许的适用选装 Option Code 数量上限，默认 5
     */
    private int maxOptionCodes = 5;

    /**
     * 允许作为适用条件的选项族白名单（不再按 OF_EXT_ 前缀判定，可包含附件等外观可见族）
     */
    private List<String> allowedOptionFamilies = new ArrayList<>(List.of(
            "OF_EXT_WHEEL",
            "OF_EXT_TWO_TONE_BODY",
            "OF_EXT_CALIPER_COLOR",
            "OF_EXT_TIRE",
            "OF_EXT_STYLE_PACKAGE",
            "OF_EXT_LIGHTING",
            "OF_ACC_SPARE_TIRE"));

    /**
     * 判断选项族是否允许作为适用条件。
     *
     * @param optionFamilyCode 选项族 code
     * @return true 表示命中白名单
     */
    public boolean isAllowedOptionFamily(String optionFamilyCode) {
        return optionFamilyCode != null && allowedOptionFamilies != null
                && allowedOptionFamilies.contains(optionFamilyCode);
    }

}
