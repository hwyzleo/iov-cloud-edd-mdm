package net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject;

import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOverlayConditionConflictException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 车型车体图固定值对象单元测试（MDM-DSN-CR-042 §3.2、§4.1、§10.1）
 *
 * @author hwyz_leo
 */
@DisplayName("车体图固定值对象与维度摘要")
class VehicleBodyDimensionsTest {

    @Test
    @DisplayName("车体状态固定 25 个且无重复")
    void stateEnumHasExactlyTwentyFiveValues() {
        assertEquals(25, VehicleBodyState.values().length);
        Set<String> names = new HashSet<>();
        for (VehicleBodyState state : VehicleBodyState.allStates()) {
            assertTrue(names.add(state.name()), "重复状态: " + state);
        }
    }

    @Test
    @DisplayName("默认状态固定为 NORMAL，不维护第二套 isDefault 事实")
    void defaultStateIsNormal() {
        assertEquals(VehicleBodyState.NORMAL, VehicleBodyState.DEFAULT_STATE);
    }

    @Test
    @DisplayName("状态与视角解析严格区分大小写并拒绝非法值")
    void parseStrictly() {
        assertEquals(VehicleBodyState.NORMAL, VehicleBodyState.fromValue("NORMAL").orElseThrow());
        assertTrue(VehicleBodyState.fromValue("normal").isEmpty());
        assertTrue(VehicleBodyState.fromValue("OFFLINE").isEmpty());
        assertTrue(VehicleBodyState.fromValue("STALE").isEmpty());
        assertEquals(VehicleBodyViewCode.MAIN, VehicleBodyViewCode.fromValue("MAIN").orElseThrow());
        assertTrue(VehicleBodyViewCode.fromValue("SIDE").isEmpty());
        assertTrue(VehicleBodyAssetRole.fromValue("full_image").isEmpty());
    }

    @Test
    @DisplayName("FULL_IMAGE 必须指定颜色且 sortOrder 固定 0")
    void fullImageRequiresColorAndZeroSortOrder() {
        assertThrows(RuntimeException.class, () -> VehicleBodyDimensions.of("M1", null, null,
                VehicleBodyViewCode.MAIN, VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE, 0));
        assertThrows(RuntimeException.class, () -> VehicleBodyDimensions.of("M1", null, "OC_COLOR",
                VehicleBodyViewCode.MAIN, VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE, 1));
        VehicleBodyDimensions dimensions = VehicleBodyDimensions.of("M1", null, "OC_COLOR",
                VehicleBodyViewCode.MAIN, VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE, 0);
        assertEquals(0, dimensions.getSortOrder());
    }

    @Test
    @DisplayName("OVERLAY 颜色可选且 sortOrder 必须非负")
    void overlayAllowsNullColorAndRequiresNonNegativeSortOrder() {
        assertThrows(RuntimeException.class, () -> VehicleBodyDimensions.of("M1", null, null,
                VehicleBodyViewCode.MAIN, VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.OVERLAY, -1));
        VehicleBodyDimensions noColor = VehicleBodyDimensions.of("M1", null, null, VehicleBodyViewCode.MAIN,
                VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.OVERLAY, 2);
        assertEquals(2, noColor.getSortOrder());
        VehicleBodyDimensions withColor = VehicleBodyDimensions.of("M1", "V1", "OC_COLOR", VehicleBodyViewCode.MAIN,
                VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.OVERLAY, 0);
        assertEquals("OC_COLOR", withColor.getBodyColorOptionCode());
    }

    @Test
    @DisplayName("Model 必填，空 Variant/Color 规范化后使用显式 NULL 标记")
    void canonicalUsesExplicitNullMarker() {
        assertThrows(RuntimeException.class, () -> VehicleBodyDimensions.of(" ", null, "OC_COLOR",
                VehicleBodyViewCode.MAIN, VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE, 0));
        VehicleBodyDimensions a = VehicleBodyDimensions.of("M1", null, "OC_COLOR", VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE, 0);
        VehicleBodyDimensions b = VehicleBodyDimensions.of("M1", "  ", "OC_COLOR", VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE, 0);
        assertEquals(a.hash(), b.hash());
        assertTrue(a.canonical().contains("variantCode=NULL"));
    }

    @Test
    @DisplayName("带长度前缀的规范化避免拼接歧义")
    void canonicalAvoidsConcatenationAmbiguity() {
        VehicleBodyDimensions first = VehicleBodyDimensions.of("AB", "C", "COLOR", VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.OVERLAY, 0);
        VehicleBodyDimensions second = VehicleBodyDimensions.of("A", "BC", "COLOR", VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.OVERLAY, 0);
        assertNotEquals(first.hash(), second.hash());
    }

    @Test
    @DisplayName("维度摘要为 64 位小写十六进制且稳定")
    void hashIsStableSha256() {
        VehicleBodyDimensions dimensions = VehicleBodyDimensions.of("MODEL_A", "VARIANT_A", "OC_EXT_BODY_COLOR_BLACK",
                VehicleBodyViewCode.MAIN, VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE, 0);
        String hash = dimensions.hash();
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]{64}"));
        assertEquals(hash, dimensions.hash());
        assertEquals(dimensions.hash(), VehicleBodyDimensions.sha256Hex(dimensions.canonical()));
    }

    @Test
    @DisplayName("七个维度任一变化都会改变摘要")
    void everyDimensionAffectsHash() {
        String base = VehicleBodyDimensions.of("M1", null, "COLOR", VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.OVERLAY, 0).hash();
        Set<String> hashes = new HashSet<>();
        hashes.add(base);
        hashes.add(VehicleBodyDimensions.of("M2", null, "COLOR", VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.OVERLAY, 0).hash());
        hashes.add(VehicleBodyDimensions.of("M1", "V1", "COLOR", VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.OVERLAY, 0).hash());
        hashes.add(VehicleBodyDimensions.of("M1", null, "COLOR2", VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.OVERLAY, 0).hash());
        hashes.add(VehicleBodyDimensions.of("M1", null, "COLOR", VehicleBodyViewCode.MAIN,
                VehicleBodyState.LOCKED, VehicleBodyAssetRole.OVERLAY, 0).hash());
        hashes.add(VehicleBodyDimensions.of("M1", null, "COLOR", VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.OVERLAY, 1).hash());
        assertEquals(6, hashes.size());
    }

    @Test
    @DisplayName("仅适用条件不同则维度不同，条件为空时 hash 与 CR-042 存量完全一致")
    void overlayConditionParticipatesInHash() {
        VehicleBodyOverlayCondition black = VehicleBodyOverlayCondition.of(List.of("OC_EXT_WHEEL_BLACK"), 5);
        VehicleBodyOverlayCondition silver = VehicleBodyOverlayCondition.of(List.of("OC_EXT_WHEEL_SILVER"), 5);
        VehicleBodyDimensions withBlack = VehicleBodyDimensions.of("M1", null, null, VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.OVERLAY, 1, black);
        VehicleBodyDimensions withSilver = VehicleBodyDimensions.of("M1", null, null, VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.OVERLAY, 1, silver);
        VehicleBodyDimensions withoutCondition = VehicleBodyDimensions.of("M1", null, null,
                VehicleBodyViewCode.MAIN, VehicleBodyState.NORMAL, VehicleBodyAssetRole.OVERLAY, 1);

        assertNotEquals(withBlack.hash(), withSilver.hash(), "仅条件不同必须视为不同资源");
        assertNotEquals(withBlack.hash(), withoutCondition.hash());
        assertEquals(List.of("OC_EXT_WHEEL_BLACK"), withBlack.getAppliesToOptionCodes());
        assertEquals(black.getHash(), withBlack.getAppliesToHash());
        assertEquals(1, withBlack.getAppliesToCount());
        assertTrue(withBlack.canonical().contains("appliesToHash="));
        assertTrue(withoutCondition.getAppliesToOptionCodes().isEmpty());
        assertNull(withoutCondition.getAppliesToHash());
        assertEquals(0, withoutCondition.getAppliesToCount());
        // 条件为空的条件串不得包含 appliesToHash，保证 CR-042 存量 hash 不漂移
        assertFalse(withoutCondition.canonical().contains("appliesToHash"));
    }

    @Test
    @DisplayName("CR-042 存量维度规范化串被冻结，不得因 CR-043 追加字段而漂移")
    void legacyCanonicalFormIsFrozen() {
        VehicleBodyDimensions legacy = VehicleBodyDimensions.of("MODEL_A", null, "OC_EXT_BODY_COLOR_BLACK",
                VehicleBodyViewCode.MAIN, VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE, 0);
        String expectedCanonical = "modelCode=7:MODEL_A;"
                + "variantCode=NULL;"
                + "bodyColorOptionCode=23:OC_EXT_BODY_COLOR_BLACK;"
                + "viewCode=4:MAIN;"
                + "stateCode=6:NORMAL;"
                + "assetRole=10:FULL_IMAGE;"
                + "sortOrder=1:0;";
        assertEquals(expectedCanonical, legacy.canonical());
        assertEquals(VehicleBodyDimensions.sha256Hex(expectedCanonical), legacy.hash());
    }

    @Test
    @DisplayName("FULL_IMAGE 携带适用条件返回 812158")
    void fullImageRejectsOverlayCondition() {
        VehicleBodyOverlayCondition condition = VehicleBodyOverlayCondition.of(List.of("OC_EXT_WHEEL_BLACK"), 5);
        assertThrows(VehicleBodyOverlayConditionConflictException.class,
                () -> VehicleBodyDimensions.of("M1", null, "OC_COLOR", VehicleBodyViewCode.MAIN,
                        VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE, 0, condition));
    }

}
