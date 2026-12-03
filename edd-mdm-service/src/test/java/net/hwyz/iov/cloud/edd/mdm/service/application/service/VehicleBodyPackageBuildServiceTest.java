package net.hwyz.iov.cloud.edd.mdm.service.application.service;

import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyObjectTransferGateway;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyPackageStorageGateway;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.aggregate.VehicleBodyPackage;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageStatus;
import net.hwyz.iov.cloud.edd.mdm.service.domain.repository.VehicleBodyPackageRepository;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.VehicleBodyPackageProperties;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.zip.VehicleBodyPackageZipBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 资源包构建 Worker 认领与恢复单元测试（MDM-DSN-CR-042 F32 / §10.4）
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("资源包构建任务认领、跳过与恢复")
class VehicleBodyPackageBuildServiceTest {

    @Mock
    private VehicleBodyPackageRepository vehicleBodyPackageRepository;
    @Mock
    private VehicleBodyPackageZipBuilder vehicleBodyPackageZipBuilder;
    @Mock
    private VehicleBodyPackageStorageGateway vehicleBodyPackageStorageGateway;
    @Mock
    private VehicleBodyObjectTransferGateway vehicleBodyObjectTransferGateway;

    private VehicleBodyPackageBuildService buildService;

    @BeforeEach
    void setUp() {
        VehicleBodyPackageProperties properties = new VehicleBodyPackageProperties();
        buildService = new VehicleBodyPackageBuildService(vehicleBodyPackageRepository, vehicleBodyPackageZipBuilder,
                vehicleBodyPackageStorageGateway, vehicleBodyObjectTransferGateway, properties);
    }

    @Test
    @DisplayName("认领失败（其他实例持有）时跳过，不读取快照也不调用 OSS")
    void skipsWhenClaimFails() throws Exception {
        VehicleBodyPackage candidate = generating();
        when(vehicleBodyPackageRepository.claimForBuild(eq("PKG-1"), anyInt(), anyString())).thenReturn(false);

        assertFalse(buildService.buildOne(candidate));
        verify(vehicleBodyPackageRepository, never()).findByPackageId(anyString());
        verify(vehicleBodyPackageStorageGateway, never()).authorizeUpload(anyString(), any(), anyString());
    }

    @Test
    @DisplayName("认领成功但任务已被他人置为终态时不再构建")
    void skipsWhenTaskAlreadyTerminal() throws Exception {
        VehicleBodyPackage candidate = generating();
        when(vehicleBodyPackageRepository.claimForBuild(eq("PKG-1"), anyInt(), anyString())).thenReturn(true);
        VehicleBodyPackage ready = generating();
        ready.setStatus(VehicleBodyPackageStatus.READY);
        when(vehicleBodyPackageRepository.findByPackageId("PKG-1")).thenReturn(Optional.of(ready));

        assertTrue(buildService.buildOne(candidate));
        verify(vehicleBodyPackageZipBuilder, never()).build(any());
    }

    @Test
    @DisplayName("非 GENERATING 任务直接跳过")
    void skipsNonGenerating() throws Exception {
        VehicleBodyPackage failed = generating();
        failed.setStatus(VehicleBodyPackageStatus.FAILED);
        assertFalse(buildService.buildOne(failed));
        verify(vehicleBodyPackageRepository, never()).claimForBuild(anyString(), anyInt(), anyString());
    }

    @Test
    @DisplayName("批量扫描逐条认领，统计实际处理数量")
    void buildPendingCountsProcessedTasks() throws Exception {
        VehicleBodyPackage first = generating();
        VehicleBodyPackage second = generating();
        second.setPackageId("PKG-2");
        when(vehicleBodyPackageRepository.findPendingBuild(2)).thenReturn(List.of(first, second));
        when(vehicleBodyPackageRepository.claimForBuild(eq("PKG-1"), anyInt(), anyString())).thenReturn(true);
        when(vehicleBodyPackageRepository.claimForBuild(eq("PKG-2"), anyInt(), anyString())).thenReturn(false);
        when(vehicleBodyPackageRepository.findByPackageId("PKG-1")).thenReturn(Optional.empty());

        assertEquals(1, buildService.buildPending(2));
    }

    @Test
    @DisplayName("ZIP 生成失败置 FAILED 并保留稳定原因")
    void zipFailureMarksFailed() throws Exception {
        VehicleBodyPackage candidate = generating();
        when(vehicleBodyPackageRepository.claimForBuild(eq("PKG-1"), anyInt(), anyString())).thenReturn(true);
        VehicleBodyPackage reloaded = generating();
        when(vehicleBodyPackageRepository.findByPackageId("PKG-1")).thenReturn(Optional.of(reloaded));
        when(vehicleBodyPackageZipBuilder.build(any())).thenThrow(new java.io.IOException("读取源图失败"));
        when(vehicleBodyPackageRepository.save(any(VehicleBodyPackage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertTrue(buildService.buildOne(candidate));
        assertEquals(VehicleBodyPackageStatus.FAILED, reloaded.getStatus());
        assertEquals(VehicleBodyPackageBuildService.REASON_ZIP_BUILD_FAILED, reloaded.getFailureReason());
        verify(vehicleBodyPackageStorageGateway, never()).authorizeUpload(anyString(), any(), anyString());
    }

    private VehicleBodyPackage generating() {
        return VehicleBodyPackage.createGenerating("PKG-1", "SCOPE-1", "REQ-1", "MODEL_A",
                "OC_EXT_BODY_COLOR_BLACK", 1L, "SNAPSHOT-1", "tester");
    }

}
