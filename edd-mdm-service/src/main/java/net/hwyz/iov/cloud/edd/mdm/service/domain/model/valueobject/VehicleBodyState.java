package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * 固定车体状态（Product 子域，MDM-DSN-CR-042 §3.2 / MDM-REQ-CR-042 §4.2）
 * <p>
 * 本期仅接受以下 25 个固定值，不提供后台状态字典维护；组合状态通过 OVERLAY 图层表达。
 * {@link #NORMAL} 即默认资源，不维护第二套 isDefault 事实。
 *
 * @author hwyz_leo
 */
public enum VehicleBodyState {

    /**
     * 基础状态
     */
    NORMAL,
    LOCKED,
    UNLOCKED,
    /**
     * 车门开启
     */
    DOOR_FRONT_LEFT_OPEN,
    DOOR_FRONT_RIGHT_OPEN,
    DOOR_REAR_LEFT_OPEN,
    DOOR_REAR_RIGHT_OPEN,
    /**
     * 车窗开启
     */
    WINDOW_FRONT_LEFT_OPEN,
    WINDOW_FRONT_RIGHT_OPEN,
    WINDOW_REAR_LEFT_OPEN,
    WINDOW_REAR_RIGHT_OPEN,
    /**
     * 舱盖与活动部件
     */
    HOOD_OPEN,
    TRUNK_OPEN,
    SUNROOF_OPEN,
    MIRRORS_FOLDED,
    /**
     * 充电
     */
    CHARGE_PORT_OPEN,
    CHARGING,
    /**
     * 灯光
     */
    LOW_BEAM_ON,
    HIGH_BEAM_ON,
    FOG_LIGHT_ON,
    TURN_LEFT_ON,
    TURN_RIGHT_ON,
    HAZARD_ON,
    BRAKE_LIGHT_ON,
    REVERSE_LIGHT_ON;

    /**
     * 默认状态（默认资源使用该状态）
     */
    public static final VehicleBodyState DEFAULT_STATE = NORMAL;

    /**
     * 本期固定状态全集，供初始化校验与文档核对使用。
     *
     * @return 25 个固定状态
     */
    public static List<VehicleBodyState> allStates() {
        return List.of(values());
    }

    /**
     * 解析车体状态，精确匹配且区分大小写。
     *
     * @param value 状态取值
     * @return 车体状态枚举
     */
    public static Optional<VehicleBodyState> fromValue(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String normalized = value.trim();
        return Arrays.stream(values())
                .filter(state -> state.name().equals(normalized))
                .findFirst();
    }

}
