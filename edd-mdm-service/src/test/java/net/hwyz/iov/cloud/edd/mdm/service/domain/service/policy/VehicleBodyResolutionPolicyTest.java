package net.hwyz.iov.cloud.edd.mdm.service.domain.service.policy;

import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyAsset;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyAssetRole;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyState;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyViewCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyAssetRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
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
