package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import java.util.Arrays;
import java.util.Optional;

/**
 * 车型车体图资源形态（Product 子域，MDM-DSN-CR-042 §3.2）
 * <p>
 * {@link #FULL_IMAGE} 为完整车体图，{@link #OVERLAY} 为透明叠加层。
 *
 * @author hwyz_leo
 */
public enum VehicleBodyAssetRole {

    /**
     * 完整整图
     */
    FULL_IMAGE,
    /**
     * 透明叠加层
     */
    OVERLAY;

    /**
     * 解析资源形态，精确匹配且区分大小写。
     *
     * @param value 形态取值
     * @return 资源形态枚举
     */
    public static Optional<VehicleBodyAssetRole> fromValue(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String normalized = value.trim();
        return Arrays.stream(values())
                .filter(role -> role.name().equals(normalized))
                .findFirst();
    }

}
