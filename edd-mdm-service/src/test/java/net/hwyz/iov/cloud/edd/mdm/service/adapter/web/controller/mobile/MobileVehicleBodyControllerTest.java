package net.hwyz.iov.cloud.edd.mdm.service.adapter.web.controller.mobile;

import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.MobileVehicleBodyAssetDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.dto.result.MobileVehicleBodyRenderDto;
import net.hwyz.iov.cloud.edd.mdm.service.application.service.MobileVehicleBodyQueryAppService;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyPackageNotReadyException;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 车体图移动端只读接口契约测试（MDM-DSN-CR-044 §2 / US-142）
 * <p>
 * 校验路径与方法、ApiResponse 包装、逐字段 JSON 契约、内部字段不外泄，
 * 以及平台约定：/api/mobile/** 方法级不声明 {@code @RequiresPermissions}。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("车体图移动端接口契约")
class MobileVehicleBodyControllerTest {

    private static final String PACKAGE_ID = "PKG-1";

    @Mock
    private MobileVehicleBodyQueryAppService mobileVehicleBodyQueryAppService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new MobileVehicleBodyController(mobileVehicleBodyQueryAppService)).build();
    }

    @Test
    @DisplayName("POST /resolve 返回 ApiResponse 包装的 package + manifest")
    void resolveReturnsPackageAndManifest() throws Exception {
        when(mobileVehicleBodyQueryAppService.resolve(eq("CFG000001"), isNull(), isNull(), isNull(), any()))
                .thenReturn(render());

        mockMvc.perform(post("/api/mobile/vehicleBody/v1/resolve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configurationCode\":\"CFG000001\",\"optionCodes\":[\"OC_EXT_WHEEL_BLACK\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("000000"))
                .andExpect(jsonPath("$.data.package.packageId").value(PACKAGE_ID))
                .andExpect(jsonPath("$.data.package.packageVersion").value(7))
                .andExpect(jsonPath("$.data.package.sha256").value("sha256-package"))
                .andExpect(jsonPath("$.data.package.manifestSha256").value("sha256-manifest"))
                .andExpect(jsonPath("$.data.package.downloadUrl").value("https://cos.example.com/pkg.zip"))
                .andExpect(jsonPath("$.data.package.downloadExpiresAt").value(1_900_000_000_000L))
                .andExpect(jsonPath("$.data.manifest.schemaVersion").value(2))
                .andExpect(jsonPath("$.data.manifest.assets.length()").value(2))
                .andExpect(jsonPath("$.data.manifest.assets[0].assetId").value(11))
                .andExpect(jsonPath("$.data.manifest.assets[0].assetVersion").value(3))
                .andExpect(jsonPath("$.data.manifest.assets[0].variantCode").value("VARIANT_A"))
                .andExpect(jsonPath("$.data.manifest.assets[0].viewCode").value("MAIN"))
                .andExpect(jsonPath("$.data.manifest.assets[0].stateCode").value("NORMAL"))
                .andExpect(jsonPath("$.data.manifest.assets[0].assetRole").value("FULL_IMAGE"))
                .andExpect(jsonPath("$.data.manifest.assets[0].sortOrder").value(0))
                .andExpect(jsonPath("$.data.manifest.assets[0].appliesTo.length()").value(0))
                .andExpect(jsonPath("$.data.manifest.assets[0].width").value(1080))
                .andExpect(jsonPath("$.data.manifest.assets[0].height").value(1920))
                .andExpect(jsonPath("$.data.manifest.assets[0].sizeBytes").value(1024))
                .andExpect(jsonPath("$.data.manifest.assets[0].sha256").value("sha-file-11"))
                .andExpect(jsonPath("$.data.manifest.assets[0].imageUrl")
                        .value("https://img.example.com/KEY-11"))
                .andExpect(jsonPath("$.data.manifest.assets[1].appliesTo[0]").value("OC_EXT_WHEEL_BLACK"));
    }

    @Test
    @DisplayName("GET /packages/{packageId} 重新签发地址并返回同一清单")
    void getPackageReturnsRender() throws Exception {
        when(mobileVehicleBodyQueryAppService.getReadyPackage(PACKAGE_ID)).thenReturn(render());

        mockMvc.perform(get("/api/mobile/vehicleBody/v1/packages/" + PACKAGE_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.package.packageId").value(PACKAGE_ID))
                .andExpect(jsonPath("$.data.manifest.assets.length()").value(2));
    }

    @Test
    @DisplayName("响应不下发内部字段（ossObjectId / sourceObjectKey / createBy / failureReason / 包内路径）")
    void responseHidesInternalFields() throws Exception {
        when(mobileVehicleBodyQueryAppService.resolve(eq("CFG000001"), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(render());

        String body = mockMvc.perform(post("/api/mobile/vehicleBody/v1/resolve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"configurationCode\":\"CFG000001\"}"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn().getResponse().getContentAsString();

        List<String> forbidden = List.of("ossObjectId", "ossObjectKey", "sourceObjectId", "sourceObjectKey",
                "createBy", "failureReason", "packagePath", "snapshotHash", "currentAccessUrl");
        for (String field : forbidden) {
            assertFalse(body.contains(field), "移动端响应不得包含内部字段: " + field);
        }
        assertTrue(body.contains("imageUrl"));
    }

    @Test
    @DisplayName("移动端接口方法级不声明 @RequiresPermissions（鉴权由 EDD-SGW 统一处理）")
    void mobileEndpointsCarryNoPermissionAnnotation() {
        for (Method method : MobileVehicleBodyController.class.getDeclaredMethods()) {
            assertFalse(method.isAnnotationPresent(RequiresPermissions.class),
                    "移动端接口不得声明 @RequiresPermissions: " + method.getName());
        }
        RequestMapping classMapping = MobileVehicleBodyController.class.getAnnotation(RequestMapping.class);
        assertTrue(Arrays.asList(classMapping.value()).contains("/api/mobile/vehicleBody/v1"));
    }

    @Test
    @DisplayName("路径与方法符合 /api/mobile/** 约定：POST /resolve、GET /packages/{packageId}")
    void endpointPathsFollowMobileConvention() throws Exception {
        Method resolve = MobileVehicleBodyController.class.getDeclaredMethod("resolve",
                net.hwyz.iov.cloud.edd.mdm.api.vo.request.MobileVehicleBodyResolveRequest.class);
        Method getPackage = MobileVehicleBodyController.class.getDeclaredMethod("getPackage", String.class);

        assertEquals(List.of("/resolve"),
                Arrays.asList(resolve.getAnnotation(org.springframework.web.bind.annotation.PostMapping.class).value()));
        assertEquals(List.of("/packages/{packageId}"),
                Arrays.asList(getPackage.getAnnotation(org.springframework.web.bind.annotation.GetMapping.class).value()));
    }

    @Test
    @DisplayName("无 READY 包时异常向网关透出 812155 语义（不吞异常、不返回伪造数据）")
    void notReadyPropagates() {
        when(mobileVehicleBodyQueryAppService.getReadyPackage("PKG-404"))
                .thenThrow(new VehicleBodyPackageNotReadyException("PKG-404"));

        assertThrows(VehicleBodyPackageNotReadyException.class,
                () -> new MobileVehicleBodyController(mobileVehicleBodyQueryAppService).getPackage("PKG-404"));
    }

    private MobileVehicleBodyRenderDto render() {
        return MobileVehicleBodyRenderDto.builder()
                .packageId(PACKAGE_ID)
                .packageVersion(7L)
                .sha256("sha256-package")
                .manifestSha256("sha256-manifest")
                .downloadUrl("https://cos.example.com/pkg.zip")
                .downloadExpiresAt(1_900_000_000_000L)
                .manifestSchemaVersion(2)
                .assets(List.of(
                        MobileVehicleBodyAssetDto.builder()
                                .assetId(11L).assetVersion(3).variantCode("VARIANT_A")
                                .viewCode("MAIN").stateCode("NORMAL").assetRole("FULL_IMAGE")
                                .sortOrder(0).appliesTo(List.of()).width(1080).height(1920)
                                .sizeBytes(1024L).sha256("sha-file-11")
                                .imageUrl("https://img.example.com/KEY-11").build(),
                        MobileVehicleBodyAssetDto.builder()
                                .assetId(12L).assetVersion(3).variantCode("VARIANT_A")
                                .viewCode("MAIN").stateCode("HOOD_OPEN").assetRole("OVERLAY")
                                .sortOrder(1).appliesTo(List.of("OC_EXT_WHEEL_BLACK")).width(1080).height(1920)
                                .sizeBytes(2048L).sha256("sha-file-12")
                                .imageUrl("https://img.example.com/KEY-12").build()))
                .build();
    }

}
