package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 解析后的车型车体图引用（Product 子域，MDM-DSN-CR-042 §3.3、F31）
 * <p>
 * 由 Configuration 路径或显式参数路径统一产出；三者均已通过存在性与 ACTIVE 校验。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleBodyResolvedReference {

    /**
     * 车型 code
     */
    private String modelCode;
    /**
     * 版本 code，可为空
     */
    private String variantCode;
    /**
     * 车身颜色 Option Code
     */
    private String bodyColorOptionCode;

    /**
     * 资源包作用域（Model + Color）规范化摘要。
     *
     * @return scopeHash
     */
    public String scopeHash() {
        return VehicleBodyDimensions.sha256Hex("modelCode=" + modelCode.length() + ":" + modelCode
                + ";bodyColorOptionCode=" + bodyColorOptionCode.length() + ":" + bodyColorOptionCode + ";");
    }

}
