package net.hwyz.iov.cloud.edd.mdm.service.domain.service;

import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyColorOptionInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyColorUnresolvedException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyModelVariantInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOverlayConditionInvalidException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.Configuration;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.Model;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.OptionCode;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.Variant;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.ConfigurationStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.ModelStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.OptionCodeStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VariantStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyResolvedReference;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.ConfigurationOptionCodeBindingRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.ConfigurationRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.ModelRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.OptionCodeRepository;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VariantRepository;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.VehicleBodyOverlayProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 车体图引用解析领域服务单元测试（MDM-DSN-CR-042 §3.3、F31 / US-139）
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Configuration 与显式维度的车体图引用解析")
class VehicleBodyReferenceResolverTest {

    private static final String MODEL = "MODEL_A";
    private static final String VARIANT = "VARIANT_A";
    private static final String CONFIG = "CFG000001";
    private static final String COLOR = "OC_EXT_BODY_COLOR_BLACK";

    @Mock
    private ModelRepository modelRepository;
    @Mock
    private VariantRepository variantRepository;
    @Mock
    private OptionCodeRepository optionCodeRepository;
    @Mock
    private ConfigurationRepository configurationRepository;
    @Mock
    private ConfigurationOptionCodeBindingRepository configurationOptionCodeBindingRepository;

    private VehicleBodyReferenceResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new VehicleBodyReferenceResolver(modelRepository, variantRepository, optionCodeRepository,
                configurationRepository, configurationOptionCodeBindingRepository,
                new VehicleBodyOverlayProperties());
    }

    @Test
    @DisplayName("Configuration 路径解析出 Model、Variant 与唯一颜色")
    void resolveByConfiguration() {
        when(configurationRepository.findByCode(CONFIG)).thenReturn(Optional.of(configuration(CONFIG, VARIANT,
                ConfigurationStatus.ACTIVE)));
        when(variantRepository.findByCode(VARIANT)).thenReturn(Optional.of(variant(VARIANT, MODEL,
                VariantStatus.ACTIVE)));
        when(modelRepository.findByCode(MODEL)).thenReturn(Optional.of(model(MODEL, ModelStatus.ACTIVE)));
        when(configurationOptionCodeBindingRepository
                .findOptionCodesByConfigurationCodeAndFamily(CONFIG, "OF_EXT_BODY_COLOR"))
                .thenReturn(List.of(COLOR));
        when(optionCodeRepository.findByCode(COLOR)).thenReturn(Optional.of(optionCode(COLOR,
                "OF_EXT_BODY_COLOR", OptionCodeStatus.ACTIVE)));

        VehicleBodyResolvedReference reference = resolver.resolveByConfiguration(CONFIG);

        assertEquals(MODEL, reference.getModelCode());
        assertEquals(VARIANT, reference.getVariantCode());
        assertEquals(COLOR, reference.getBodyColorOptionCode());
        assertEquals(64, reference.scopeHash().length());
    }

    @Test
    @DisplayName("Configuration 不存在或非 ACTIVE 返回 812151")
    void configurationMissingOrInactive() {
        when(configurationRepository.findByCode("CFG404")).thenReturn(Optional.empty());
        assertThrows(VehicleBodyColorUnresolvedException.class, () -> resolver.resolveByConfiguration("CFG404"));

        when(configurationRepository.findByCode("CFG_DRAFT")).thenReturn(Optional.of(configuration("CFG_DRAFT",
                VARIANT, ConfigurationStatus.DRAFT)));
        assertThrows(VehicleBodyColorUnresolvedException.class, () -> resolver.resolveByConfiguration("CFG_DRAFT"));
    }

    @Test
    @DisplayName("Configuration 缺少车身颜色绑定返回 812151，且不猜测颜色")
    void configurationWithoutColorBinding() {
        when(configurationRepository.findByCode(CONFIG)).thenReturn(Optional.of(configuration(CONFIG, VARIANT,
                ConfigurationStatus.ACTIVE)));
        when(variantRepository.findByCode(VARIANT)).thenReturn(Optional.of(variant(VARIANT, MODEL,
                VariantStatus.ACTIVE)));
        when(configurationOptionCodeBindingRepository
                .findOptionCodesByConfigurationCodeAndFamily(CONFIG, "OF_EXT_BODY_COLOR"))
                .thenReturn(List.of());
        assertThrows(VehicleBodyColorUnresolvedException.class, () -> resolver.resolveByConfiguration(CONFIG));
    }

    @Test
    @DisplayName("Configuration 存在多个车身颜色绑定返回 812151")
    void configurationWithMultipleColors() {
        when(configurationRepository.findByCode(CONFIG)).thenReturn(Optional.of(configuration(CONFIG, VARIANT,
                ConfigurationStatus.ACTIVE)));
        when(variantRepository.findByCode(VARIANT)).thenReturn(Optional.of(variant(VARIANT, MODEL,
                VariantStatus.ACTIVE)));
        when(configurationOptionCodeBindingRepository
                .findOptionCodesByConfigurationCodeAndFamily(CONFIG, "OF_EXT_BODY_COLOR"))
                .thenReturn(List.of(COLOR, "OC_EXT_BODY_COLOR_WHITE"));
        assertThrows(VehicleBodyColorUnresolvedException.class, () -> resolver.resolveByConfiguration(CONFIG));
    }

    @Test
    @DisplayName("颜色 Option Code 不属于 OF_EXT_BODY_COLOR 返回 812146")
    void colorMustBelongToBodyColorFamily() {
        when(modelRepository.findByCode(MODEL)).thenReturn(Optional.of(model(MODEL, ModelStatus.ACTIVE)));
        when(optionCodeRepository.findByCode("OC_INT_SEAT_BLACK")).thenReturn(Optional.of(optionCode(
                "OC_INT_SEAT_BLACK", "OF_INT_SEAT", OptionCodeStatus.ACTIVE)));
        assertThrows(VehicleBodyColorOptionInvalidException.class,
                () -> resolver.resolveByExplicit(MODEL, null, "OC_INT_SEAT_BLACK"));
    }

    @Test
    @DisplayName("颜色 Option Code 非 ACTIVE 或缺省返回 812146 / 812151")
    void colorMustBeActiveAndPresent() {
        when(optionCodeRepository.findByCode(COLOR)).thenReturn(Optional.of(optionCode(COLOR, "OF_EXT_BODY_COLOR",
                OptionCodeStatus.INACTIVE)));
        when(modelRepository.findByCode(MODEL)).thenReturn(Optional.of(model(MODEL, ModelStatus.ACTIVE)));
        assertThrows(VehicleBodyColorOptionInvalidException.class,
                () -> resolver.resolveByExplicit(MODEL, null, COLOR));
        assertThrows(VehicleBodyColorUnresolvedException.class,
                () -> resolver.resolveByExplicit(MODEL, null, " "));
        assertThrows(VehicleBodyColorUnresolvedException.class,
                () -> resolver.resolveByExplicit(" ", null, COLOR));
    }

    @Test
    @DisplayName("Variant 归属错误或非 ACTIVE 返回 812145")
    void variantMustBelongToModelAndBeActive() {
        when(modelRepository.findByCode(MODEL)).thenReturn(Optional.of(model(MODEL, ModelStatus.ACTIVE)));
        when(variantRepository.findByCode(VARIANT)).thenReturn(Optional.of(variant(VARIANT, "MODEL_OTHER",
                VariantStatus.ACTIVE)));
        assertThrows(VehicleBodyModelVariantInvalidException.class,
                () -> resolver.resolveByExplicit(MODEL, VARIANT, COLOR));

        when(variantRepository.findByCode(VARIANT)).thenReturn(Optional.of(variant(VARIANT, MODEL,
                VariantStatus.DRAFT)));
        assertThrows(VehicleBodyModelVariantInvalidException.class,
                () -> resolver.resolveByExplicit(MODEL, VARIANT, COLOR));

        when(modelRepository.findByCode("MODEL_INACTIVE")).thenReturn(Optional.of(model("MODEL_INACTIVE",
                ModelStatus.INACTIVE)));
        assertThrows(VehicleBodyModelVariantInvalidException.class,
                () -> resolver.resolveByExplicit("MODEL_INACTIVE", null, COLOR));
    }

    @Test
    @DisplayName("显式路径与 Configuration 路径产出等价引用")
    void explicitPathMatchesConfigurationPath() {
        when(configurationRepository.findByCode(CONFIG)).thenReturn(Optional.of(configuration(CONFIG, VARIANT,
                ConfigurationStatus.ACTIVE)));
        when(variantRepository.findByCode(VARIANT)).thenReturn(Optional.of(variant(VARIANT, MODEL,
                VariantStatus.ACTIVE)));
        when(modelRepository.findByCode(MODEL)).thenReturn(Optional.of(model(MODEL, ModelStatus.ACTIVE)));
        when(configurationOptionCodeBindingRepository
                .findOptionCodesByConfigurationCodeAndFamily(CONFIG, "OF_EXT_BODY_COLOR"))
                .thenReturn(List.of(COLOR));
        when(optionCodeRepository.findByCode(COLOR)).thenReturn(Optional.of(optionCode(COLOR,
                "OF_EXT_BODY_COLOR", OptionCodeStatus.ACTIVE)));

        VehicleBodyResolvedReference byConfiguration = resolver.resolveByConfiguration(CONFIG);
        VehicleBodyResolvedReference byExplicit = resolver.resolveByExplicit(MODEL, VARIANT, COLOR);

        assertEquals(byConfiguration.getModelCode(), byExplicit.getModelCode());
        assertEquals(byConfiguration.getVariantCode(), byExplicit.getVariantCode());
        assertEquals(byConfiguration.getBodyColorOptionCode(), byExplicit.getBodyColorOptionCode());
        assertEquals(byConfiguration.scopeHash(), byExplicit.scopeHash());
    }

    @Test
    @DisplayName("显式路径 variantCode 为空时按无版本处理")
    void explicitWithoutVariant() {
        when(modelRepository.findByCode(MODEL)).thenReturn(Optional.of(model(MODEL, ModelStatus.ACTIVE)));
        when(optionCodeRepository.findByCode(COLOR)).thenReturn(Optional.of(optionCode(COLOR,
                "OF_EXT_BODY_COLOR", OptionCodeStatus.ACTIVE)));
        VehicleBodyResolvedReference reference = resolver.resolveByExplicit(MODEL, " ", COLOR);
        assertNull(reference.getVariantCode());
        assertEquals(MODEL, reference.getModelCode());
    }

    @Test
    @DisplayName("适用条件引用不允许的选项族时返回 812157")
    void overlayConditionRejectsNonWhitelistedFamily() {
        when(optionCodeRepository.findByCodes(List.of("OC_EXT_WHEEL_BLACK", "OC_EXT_BODY_COLOR_BLACK")))
                .thenReturn(List.of(optionCode("OC_EXT_WHEEL_BLACK", "OF_EXT_WHEEL", OptionCodeStatus.ACTIVE),
                        optionCode("OC_EXT_BODY_COLOR_BLACK", "OF_EXT_BODY_COLOR", OptionCodeStatus.ACTIVE)));
        VehicleBodyOverlayConditionInvalidException ex =
                assertThrows(VehicleBodyOverlayConditionInvalidException.class,
                        () -> resolver.validateOverlayConditions(
                                List.of("OC_EXT_WHEEL_BLACK", "OC_EXT_BODY_COLOR_BLACK")));
        assertTrue(ex.getMessage().contains("OF_EXT_BODY_COLOR"));
    }

    @Test
    @DisplayName("适用条件引用不存在或非 ACTIVE 的 Option Code 返回 812157")
    void overlayConditionRejectsMissingOrInactive() {
        when(optionCodeRepository.findByCodes(List.of("OC_MISSING"))).thenReturn(List.of());
        assertThrows(VehicleBodyOverlayConditionInvalidException.class,
                () -> resolver.validateOverlayConditions(List.of("OC_MISSING")));

        when(optionCodeRepository.findByCodes(List.of("OC_EXT_WHEEL_BLACK")))
                .thenReturn(List.of(optionCode("OC_EXT_WHEEL_BLACK", "OF_EXT_WHEEL", OptionCodeStatus.INACTIVE)));
        assertThrows(VehicleBodyOverlayConditionInvalidException.class,
                () -> resolver.validateOverlayConditions(List.of("OC_EXT_WHEEL_BLACK")));
    }

    @Test
    @DisplayName("适用条件为空时不做任何引用查询，命中白名单时放行")
    void overlayConditionAcceptsWhitelistedFamily() {
        resolver.validateOverlayConditions(null);
        resolver.validateOverlayConditions(List.of());
        verify(optionCodeRepository, never()).findByCodes(any());

        when(optionCodeRepository.findByCodes(List.of("OC_EXT_WHEEL_BLACK")))
                .thenReturn(List.of(optionCode("OC_EXT_WHEEL_BLACK", "OF_EXT_WHEEL", OptionCodeStatus.ACTIVE)));
        resolver.validateOverlayConditions(List.of("OC_EXT_WHEEL_BLACK"));
    }

    @Test
    @DisplayName("附件族（OF_ACC_SPARE_TIRE）在白名单内时可通过条件校验，不再按 OF_EXT_ 前缀判定")
    void overlayConditionAcceptsAccessoryFamilyInWhitelist() {
        when(optionCodeRepository.findByCodes(List.of("OC_ACC_SPARE_TIRE_EXTERNAL")))
                .thenReturn(List.of(optionCode("OC_ACC_SPARE_TIRE_EXTERNAL", "OF_ACC_SPARE_TIRE",
                        OptionCodeStatus.ACTIVE)));
        resolver.validateOverlayConditions(List.of("OC_ACC_SPARE_TIRE_EXTERNAL"));
    }

    @Test
    @DisplayName("选项族白名单可配置：只允许 OF_EXT_LIGHTING 时轮毂码被拒")
    void overlayFamilyWhitelistIsConfigurable() {
        VehicleBodyOverlayProperties custom = new VehicleBodyOverlayProperties();
        custom.setAllowedOptionFamilies(List.of("OF_EXT_LIGHTING"));
        VehicleBodyReferenceResolver customResolver = new VehicleBodyReferenceResolver(modelRepository,
                variantRepository, optionCodeRepository, configurationRepository,
                configurationOptionCodeBindingRepository, custom);
        when(optionCodeRepository.findByCodes(List.of("OC_EXT_WHEEL_BLACK")))
                .thenReturn(List.of(optionCode("OC_EXT_WHEEL_BLACK", "OF_EXT_WHEEL", OptionCodeStatus.ACTIVE)));
        assertThrows(VehicleBodyOverlayConditionInvalidException.class,
                () -> customResolver.validateOverlayConditions(List.of("OC_EXT_WHEEL_BLACK")));
    }

    private Configuration configuration(String code, String variantCode, ConfigurationStatus status) {
        return Configuration.builder().code(code).variantCode(variantCode).status(status).build();
    }

    private Variant variant(String code, String modelCode, VariantStatus status) {
        return Variant.builder().code(code).modelCode(modelCode).status(status).build();
    }

    private Model model(String code, ModelStatus status) {
        return Model.builder().code(code).status(status).build();
    }

    private OptionCode optionCode(String code, String optionFamilyCode, OptionCodeStatus status) {
        return OptionCode.builder().code(code).optionFamilyCode(optionFamilyCode).status(status).build();
    }

}
