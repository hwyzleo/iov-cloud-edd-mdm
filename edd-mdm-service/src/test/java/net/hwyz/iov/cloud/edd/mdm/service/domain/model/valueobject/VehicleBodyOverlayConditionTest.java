package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOverlayConditionInvalidException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 叠加层适用选装条件值对象单元测试（MDM-DSN-CR-043 §11.3、US-141）
 *
 * @author hwyz_leo
 */
@DisplayName("OVERLAY 适用选装条件：规范化、摘要与 AND 命中")
class VehicleBodyOverlayConditionTest {

    @Test
    @DisplayName("空集合与空 JSON 均表示无条件，返回 null")
    void emptyMeansNoCondition() {
        assertNull(VehicleBodyOverlayCondition.of(null, 5));
        assertNull(VehicleBodyOverlayCondition.of(List.of(), 5));
        assertNull(VehicleBodyOverlayCondition.restore(null));
        assertNull(VehicleBodyOverlayCondition.restore("  "));
        assertNull(VehicleBodyOverlayCondition.restore("[]"));
    }

    @Test
    @DisplayName("条件码去空白、按字典序升序规范化，JSON 与摘要稳定可复算")
    void normalizesDeterministically() {
        VehicleBodyOverlayCondition condition = VehicleBodyOverlayCondition.of(
                List.of(" OC_EXT_WHEEL_SILVER ", "OC_EXT_WHEEL_BLACK"), 5);
        assertEquals(List.of("OC_EXT_WHEEL_BLACK", "OC_EXT_WHEEL_SILVER"), condition.getOptionCodes());
        assertEquals("[\"OC_EXT_WHEEL_BLACK\",\"OC_EXT_WHEEL_SILVER\"]", condition.getJson());
        assertEquals(VehicleBodyDimensions.sha256Hex(condition.getJson()), condition.getHash());
        assertEquals(64, condition.getHash().length());

        // 输入顺序不影响规范化结果
        VehicleBodyOverlayCondition reversed = VehicleBodyOverlayCondition.of(
                List.of("OC_EXT_WHEEL_SILVER", "OC_EXT_WHEEL_BLACK"), 5);
        assertEquals(condition.getJson(), reversed.getJson());
        assertEquals(condition.getHash(), reversed.getHash());
    }

    @Test
    @DisplayName("请求内含重复 Option Code 视为非法（812157）")
    void rejectsDuplicates() {
        assertThrows(VehicleBodyOverlayConditionInvalidException.class,
                () -> VehicleBodyOverlayCondition.of(List.of("OC_A", "OC_A"), 5));
    }

    @Test
    @DisplayName("空白 Option Code 视为非法（812157）")
    void rejectsBlankElement() {
        assertThrows(VehicleBodyOverlayConditionInvalidException.class,
                () -> VehicleBodyOverlayCondition.of(List.of("OC_A", "  "), 5));
        assertThrows(VehicleBodyOverlayConditionInvalidException.class,
                () -> VehicleBodyOverlayCondition.of(java.util.Arrays.asList("OC_A", null), 5));
    }

    @Test
    @DisplayName("条件数量超过上限视为非法（812157）")
    void rejectsBeyondMaxSize() {
        assertThrows(VehicleBodyOverlayConditionInvalidException.class,
                () -> VehicleBodyOverlayCondition.of(List.of("OC_A", "OC_B", "OC_C"), 2));
        assertEquals(3, VehicleBodyOverlayCondition.of(List.of("OC_A", "OC_B", "OC_C"), 3).size());
    }

    @Test
    @DisplayName("库内 JSON 还原等价于首次构建，非法 JSON 视为非法（812157）")
    void restoresFromJson() {
        VehicleBodyOverlayCondition origin = VehicleBodyOverlayCondition.of(List.of("OC_B", "OC_A"), 5);
        VehicleBodyOverlayCondition restored = VehicleBodyOverlayCondition.restore(origin.getJson());
        assertEquals(origin.getOptionCodes(), restored.getOptionCodes());
        assertEquals(origin.getHash(), restored.getHash());
        assertThrows(VehicleBodyOverlayConditionInvalidException.class,
                () -> VehicleBodyOverlayCondition.restore("not-json"));
    }

    @Test
    @DisplayName("AND 语义：全部条件码命中才生效")
    void matchesRequiresAllCodes() {
        VehicleBodyOverlayCondition single = VehicleBodyOverlayCondition.of(List.of("OC_WHEEL_BLACK"), 5);
        assertTrue(single.matches(List.of("OC_WHEEL_BLACK", "OC_COLOR_WHITE")));
        assertFalse(single.matches(List.of("OC_WHEEL_SILVER")));
        assertFalse(single.matches(List.of()));
        assertFalse(single.matches(null));

        VehicleBodyOverlayCondition combined = VehicleBodyOverlayCondition.of(
                List.of("OC_STYLE_NIGHT", "OC_WHEEL_21"), 5);
        assertTrue(combined.matches(List.of("OC_WHEEL_21", "OC_STYLE_NIGHT", "OC_TIRE")));
        assertFalse(combined.matches(List.of("OC_WHEEL_21")));
    }

    @Test
    @DisplayName("条件不同则摘要不同，条件码集合相同则摘要相同")
    void hashReflectsCodes() {
        String black = VehicleBodyOverlayCondition.of(List.of("OC_WHEEL_BLACK"), 5).getHash();
        String silver = VehicleBodyOverlayCondition.of(List.of("OC_WHEEL_SILVER"), 5).getHash();
        assertNotEquals(black, silver);
        assertEquals(black, VehicleBodyOverlayCondition.of(List.of("OC_WHEEL_BLACK"), 5).getHash());
    }

}
