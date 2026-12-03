package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import java.util.Arrays;
import java.util.Optional;

/**
 * 车型车体图视角（Product 子域，MDM-DSN-CR-042 §3.2）
 * <p>
 * 本期仅开放 {@link #MAIN}；视角与车体状态不得混用。
 *
 * @author hwyz_leo
 */
public enum VehicleBodyViewCode {

    /**
     * 主视角（本期唯一取值）
     */
    MAIN;

    /**
     * 解析视角，精确匹配且区分大小写。
     *
     * @param value 视角取值
     * @return 视角枚举
     */
    public static Optional<VehicleBodyViewCode> fromValue(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String normalized = value.trim();
        return Arrays.stream(values())
                .filter(code -> code.name().equals(normalized))
                .findFirst();
    }

}
