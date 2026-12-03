package net.hwyz.iov.cloud.edd.mdm.service.domain.service.policy;

import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOverlayConditionConflictException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.OptionCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.OptionCodeStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyOverlayCondition;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.OptionCodeRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyAssetRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 完整整图四级回退解析策略单元测试（MDM-DSN-CR-042 §3.4 / US-139）
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("FULL_IMAGE 四级回退与禁止跨颜色")
class VehicleBodyResolutionPolicyTest {

    private static final String MODEL = "MODEL_A";
    private static final String VARIANT = "VARIANT_A";
    private static final String COLOR = "OC_EXT_BODY_COLOR_BLACK";

    @Mock
    private VehicleBodyAssetRepository vehicleBodyAssetRepository;

    @Mock
    private OptionCodeRepository optionCodeRepository;

    @InjectMocks
    private VehicleBodyResolutionPolicy policy;

    @Test
    @DisplayName("优先命中 Variant + 颜色 + 精确状态")
    void prefersVariantExactState() {
        VehicleBodyAsset hit = asset(1L, VARIANT, VehicleBodyState.HOOD_OPEN);
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, VARIANT, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.of(hit));

        assertSame(hit, policy.resolveFullImage(MODEL, VARIANT, COLOR, VehicleBodyState.HOOD_OPEN).orElseThrow());
        verify(vehicleBodyAssetRepository, never()).findFirstByDimension(eq(MODEL), isNull(), eq(COLOR), any(),
                any(), any());
    }

    @Test
    @DisplayName("Variant 精确状态缺失时回退到 Model + 颜色 + 精确状态")
    void fallsBackToModelExactState() {
        VehicleBodyAsset hit = asset(2L, null, VehicleBodyState.HOOD_OPEN);
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, VARIANT, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.empty());
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, null, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.of(hit));

        assertSame(hit, policy.resolveFullImage(MODEL, VARIANT, COLOR, VehicleBodyState.HOOD_OPEN).orElseThrow());
    }

    @Test
    @DisplayName("精确状态均缺失时回退到 Variant + 颜色 + NORMAL")
    void fallsBackToVariantNormal() {
        VehicleBodyAsset hit = asset(3L, VARIANT, VehicleBodyState.NORMAL);
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, VARIANT, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.empty());
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, null, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.empty());
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, VARIANT, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.of(hit));

        assertSame(hit, policy.resolveFullImage(MODEL, VARIANT, COLOR, VehicleBodyState.HOOD_OPEN).orElseThrow());
    }

    @Test
    @DisplayName("最终回退到 Model + 颜色 + NORMAL")
    void fallsBackToModelNormal() {
        VehicleBodyAsset hit = asset(4L, null, VehicleBodyState.NORMAL);
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, VARIANT, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.empty());
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, null, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.empty());
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, VARIANT, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.empty());
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, null, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.of(hit));

        assertSame(hit, policy.resolveFullImage(MODEL, VARIANT, COLOR, VehicleBodyState.HOOD_OPEN).orElseThrow());
    }

    @Test
    @DisplayName("四级全未命中返回未解析，不回退其他颜色")
    void returnsEmptyWithoutFallingBackToOtherColor() {
        when(vehicleBodyAssetRepository.findFirstByDimension(any(), any(), any(), any(), any(), any()))
                .thenReturn(Optional.empty());
        assertTrue(policy.resolveFullImage(MODEL, VARIANT, COLOR, VehicleBodyState.HOOD_OPEN).isEmpty());
        // 所有查询都锁定同一颜色
        verify(vehicleBodyAssetRepository, org.mockito.Mockito.atLeast(4))
                .findFirstByDimension(any(), any(), eq(COLOR), any(), any(), any());
    }

    @Test
    @DisplayName("NORMAL 状态只查一次，不重复四级回退")
    void normalStateQueriesOnce() {
        VehicleBodyAsset hit = asset(5L, VARIANT, VehicleBodyState.NORMAL);
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, VARIANT, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.of(hit));
        assertSame(hit, policy.resolveFullImage(MODEL, VARIANT, COLOR, VehicleBodyState.NORMAL).orElseThrow());
        verify(vehicleBodyAssetRepository, org.mockito.Mockito.times(1))
                .findFirstByDimension(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("无 Variant 时直接按 Model 精确状态与 NORMAL 回退")
    void withoutVariant() {
        VehicleBodyAsset hit = asset(6L, null, VehicleBodyState.NORMAL);
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, null, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.HOOD_OPEN, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.empty());
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, null, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.of(hit));
        assertSame(hit, policy.resolveFullImage(MODEL, null, COLOR, VehicleBodyState.HOOD_OPEN).orElseThrow());
        verify(vehicleBodyAssetRepository, org.mockito.Mockito.times(2))
                .findFirstByDimension(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("状态为空时按默认 NORMAL 解析")
    void nullStateUsesDefault() {
        VehicleBodyAsset hit = asset(7L, null, VehicleBodyState.NORMAL);
        when(vehicleBodyAssetRepository.findFirstByDimension(MODEL, null, COLOR, VehicleBodyViewCode.MAIN,
                VehicleBodyState.NORMAL, VehicleBodyAssetRole.FULL_IMAGE)).thenReturn(Optional.of(hit));
        assertEquals(VehicleBodyState.NORMAL,
                policy.resolveFullImage(MODEL, null, COLOR, null).orElseThrow().getStateCode());
    }

    @Test
    @DisplayName("叠加层：条件全命中才叠加，无条件层对任意配置生效")
    void resolveOverlayRequiresAllConditionCodes() {
        VehicleBodyAsset noCondition = overlay(1L, 1, null);
        VehicleBodyAsset blackWheel = overlay(2L, 2, conditionOf("OC_EXT_WHEEL_BLACK"));
        VehicleBodyAsset nightPackage = overlay(3L, 3, conditionOf("OC_EXT_STYLE_NIGHT", "OC_EXT_CALIPER_RED"));
        when(vehicleBodyAssetRepository.findActiveOverlays(MODEL, COLOR))
                .thenReturn(List.of(noCondition, blackWheel, nightPackage));
        when(optionCodeRepository.findByCodes(any())).thenReturn(List.of(
                optionCode("OC_EXT_WHEEL_BLACK", "OF_EXT_WHEEL"),
                optionCode("OC_EXT_STYLE_NIGHT", "OF_EXT_STYLE_PACKAGE"),
                optionCode("OC_EXT_CALIPER_RED", "OF_EXT_CALIPER_COLOR")));

        List<VehicleBodyAsset> matched = policy.resolveOverlay(MODEL, null, COLOR, VehicleBodyState.NORMAL,
                List.of("OC_EXT_WHEEL_BLACK", "OC_EXT_STYLE_NIGHT", "OC_EXT_CALIPER_RED"));
        assertEquals(List.of(1L, 2L, 3L), matched.stream().map(VehicleBodyAsset::getId).toList());

        List<VehicleBodyAsset> partial = policy.resolveOverlay(MODEL, null, COLOR, VehicleBodyState.NORMAL,
                List.of("OC_EXT_WHEEL_BLACK"));
        assertEquals(List.of(1L, 2L), partial.stream().map(VehicleBodyAsset::getId).toList(),
                "组合层未被完全命中时不得叠加");
    }

    @Test
    @DisplayName("叠加层：车辆选装集合为空时只叠加无条件层")
    void resolveOverlayWithoutVehicleOptionsKeepsOnlyUnconditional() {
        when(vehicleBodyAssetRepository.findActiveOverlays(MODEL, COLOR)).thenReturn(List.of(
                overlay(1L, 1, null), overlay(2L, 2, conditionOf("OC_EXT_WHEEL_BLACK"))));
        when(optionCodeRepository.findByCodes(any())).thenReturn(List.of(
                optionCode("OC_EXT_WHEEL_BLACK", "OF_EXT_WHEEL")));

        List<VehicleBodyAsset> matched = policy.resolveOverlay(MODEL, null, COLOR, VehicleBodyState.NORMAL, null);
        assertEquals(List.of(1L), matched.stream().map(VehicleBodyAsset::getId).toList());
    }

    @Test
    @DisplayName("叠加层：同族互斥只取 sortOrder 最小的一条")
    void resolveOverlayKeepsSmallestSortOrderWithinSameFamily() {
        VehicleBodyAsset silver = overlay(1L, 5, conditionOf("OC_EXT_WHEEL_SILVER"));
        VehicleBodyAsset black = overlay(2L, 1, conditionOf("OC_EXT_WHEEL_BLACK"));
        when(vehicleBodyAssetRepository.findActiveOverlays(MODEL, COLOR)).thenReturn(List.of(black, silver));
        when(optionCodeRepository.findByCodes(any())).thenReturn(List.of(
                optionCode("OC_EXT_WHEEL_SILVER", "OF_EXT_WHEEL"),
                optionCode("OC_EXT_WHEEL_BLACK", "OF_EXT_WHEEL")));

        List<VehicleBodyAsset> matched = policy.resolveOverlay(MODEL, null, COLOR, VehicleBodyState.NORMAL,
                List.of("OC_EXT_WHEEL_SILVER", "OC_EXT_WHEEL_BLACK"));
        assertEquals(1, matched.size());
        assertEquals(2L, matched.get(0).getId(), "同族互斥必须取 sortOrder 最小的层");
    }

    @Test
    @DisplayName("叠加层：同族且 sortOrder 相同无法判定时返回 812158")
    void resolveOverlayRejectsAmbiguousSameFamilyAndSortOrder() {
        VehicleBodyAsset silver = overlay(1L, 2, conditionOf("OC_EXT_WHEEL_SILVER"));
        VehicleBodyAsset black = overlay(2L, 2, conditionOf("OC_EXT_WHEEL_BLACK"));
        when(vehicleBodyAssetRepository.findActiveOverlays(MODEL, COLOR)).thenReturn(List.of(black, silver));
        when(optionCodeRepository.findByCodes(any())).thenReturn(List.of(
                optionCode("OC_EXT_WHEEL_SILVER", "OF_EXT_WHEEL"),
                optionCode("OC_EXT_WHEEL_BLACK", "OF_EXT_WHEEL")));

        assertThrows(VehicleBodyOverlayConditionConflictException.class,
                () -> policy.resolveOverlay(MODEL, null, COLOR, VehicleBodyState.NORMAL,
                        List.of("OC_EXT_WHEEL_SILVER", "OC_EXT_WHEEL_BLACK")));
    }

    @Test
    @DisplayName("叠加层：只解析目标状态与目标版本的层")
    void resolveOverlayFiltersByStateAndVariant() {
        VehicleBodyAsset variantLayer = overlay(1L, 1, null);
        variantLayer.setVariantCode(VARIANT);
        VehicleBodyAsset otherVariant = overlay(2L, 2, null);
        otherVariant.setVariantCode("VARIANT_OTHER");
        VehicleBodyAsset hoodOpen = overlay(3L, 3, null);
        hoodOpen.setStateCode(VehicleBodyState.HOOD_OPEN);
        when(vehicleBodyAssetRepository.findActiveOverlays(MODEL, COLOR))
                .thenReturn(List.of(variantLayer, otherVariant, hoodOpen));

        List<VehicleBodyAsset> matched = policy.resolveOverlay(MODEL, VARIANT, COLOR, VehicleBodyState.NORMAL,
                List.of());
        assertEquals(List.of(1L), matched.stream().map(VehicleBodyAsset::getId).toList());
    }

    private VehicleBodyOverlayCondition conditionOf(String... codes) {
        return VehicleBodyOverlayCondition.of(List.of(codes), 5);
    }

    private OptionCode optionCode(String code, String optionFamilyCode) {
        return OptionCode.builder().code(code).optionFamilyCode(optionFamilyCode)
                .status(OptionCodeStatus.ACTIVE).build();
    }

    private VehicleBodyAsset overlay(Long id, int sortOrder, VehicleBodyOverlayCondition condition) {
        VehicleBodyOverlayCondition actual = condition;
        return VehicleBodyAsset.builder()
                .id(id)
                .modelCode(MODEL)
                .bodyColorOptionCode(COLOR)
                .viewCode(VehicleBodyViewCode.MAIN)
                .stateCode(VehicleBodyState.NORMAL)
                .assetRole(VehicleBodyAssetRole.OVERLAY)
                .sortOrder(sortOrder)
                .appliesToOptionCodes(actual == null ? null : actual.getJson())
                .appliesToHash(actual == null ? null : actual.getHash())
                .appliesToCount(actual == null ? 0 : actual.size())
                .build();
    }

    private VehicleBodyAsset asset(Long id, String variantCode, VehicleBodyState state) {
        return VehicleBodyAsset.builder()
                .id(id)
                .modelCode(MODEL)
                .variantCode(variantCode)
                .bodyColorOptionCode(COLOR)
                .viewCode(VehicleBodyViewCode.MAIN)
                .stateCode(state)
                .assetRole(VehicleBodyAssetRole.FULL_IMAGE)
                .sortOrder(0)
                .build();
    }

}
