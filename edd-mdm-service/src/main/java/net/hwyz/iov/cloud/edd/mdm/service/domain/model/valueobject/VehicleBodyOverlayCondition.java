package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOverlayConditionInvalidException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * 车体图叠加层适用选装条件值对象（Product 子域，MDM-DSN-CR-043 §11.3、US-141）
 * <p>
 * 语义为 AND：只有车辆的选装 Option Code 集合包含全部条件码时，该叠加层才参与渲染。
 * 规范化规则：去空白、去重（请求内重复视为非法）、字典序升序，规范化结果同时用于
 * applies_to_option_codes（JSON 数组）与 applies_to_hash（SHA-256 小写十六进制）。
 * 空集合等价于“无条件”，由调用方以 null 表达，本对象不接受空集合实例。
 *
 * @author hwyz_leo
 */
@Getter
public final class VehicleBodyOverlayCondition {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };

    /**
     * 规范化后的条件码：升序、去重、不可变
     */
    private final List<String> optionCodes;

    /**
     * 规范化 JSON 数组串，如 ["OC_EXT_WHEEL_21","OC_EXT_WHEEL_BLACK"]
     */
    private final String json;

    /**
     * 规范化 JSON 数组串的 SHA-256 摘要
     */
    private final String hash;

    private VehicleBodyOverlayCondition(List<String> normalizedCodes) {
        this.optionCodes = List.copyOf(normalizedCodes);
        this.json = toJson(this.optionCodes);
        this.hash = VehicleBodyDimensions.sha256Hex(this.json);
    }

    /**
     * 由请求条件码构建并校验。
     *
     * @param rawCodes 请求条件码集合，null 或空表示无条件
     * @param maxCodes 数量上限
     * @return 条件值对象；无条件时返回 null
     */
    public static VehicleBodyOverlayCondition of(Collection<String> rawCodes, int maxCodes) {
        if (rawCodes == null || rawCodes.isEmpty()) {
            return null;
        }
        Set<String> trimmed = new LinkedHashSet<>();
        for (String raw : rawCodes) {
            if (raw == null || raw.isBlank()) {
                throw new VehicleBodyOverlayConditionInvalidException("适用选装条件包含空白 Option Code");
            }
            String code = raw.trim();
            if (!trimmed.add(code)) {
                throw new VehicleBodyOverlayConditionInvalidException("适用选装条件存在重复 Option Code: " + code);
            }
        }
        if (maxCodes > 0 && trimmed.size() > maxCodes) {
            throw new VehicleBodyOverlayConditionInvalidException(
                    "适用选装条件数量 " + trimmed.size() + " 超过上限 " + maxCodes);
        }
        return new VehicleBodyOverlayCondition(new ArrayList<>(new TreeSet<>(trimmed)));
    }

    /**
     * 由库内规范化 JSON 还原（读取主表/快照项时使用）。
     *
     * @param json 规范化 JSON 数组串，null 或空白表示无条件
     * @return 条件值对象；无条件时返回 null
     */
    public static VehicleBodyOverlayCondition restore(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        List<String> codes;
        try {
            codes = OBJECT_MAPPER.readValue(json, STRING_LIST_TYPE);
        } catch (Exception e) {
            throw new VehicleBodyOverlayConditionInvalidException("库内适用选装条件不是合法 JSON 数组: " + json);
        }
        if (codes == null || codes.isEmpty()) {
            return null;
        }
        return new VehicleBodyOverlayCondition(new ArrayList<>(new TreeSet<>(codes)));
    }

    /**
     * 条件是否被车辆选装集合完全命中（AND 语义）。
     *
     * @param vehicleOptionCodes 车辆选装 Option Code 集合
     * @return true 表示全部条件码命中
     */
    public boolean matches(Collection<String> vehicleOptionCodes) {
        if (vehicleOptionCodes == null || vehicleOptionCodes.isEmpty()) {
            return false;
        }
        return vehicleOptionCodes.containsAll(optionCodes);
    }

    /**
     * 条件码数量。
     *
     * @return 数量
     */
    public int size() {
        return optionCodes.size();
    }

    private static String toJson(List<String> codes) {
        try {
            return OBJECT_MAPPER.writeValueAsString(codes);
        } catch (Exception e) {
            throw new IllegalStateException("适用选装条件序列化失败", e);
        }
    }

}
