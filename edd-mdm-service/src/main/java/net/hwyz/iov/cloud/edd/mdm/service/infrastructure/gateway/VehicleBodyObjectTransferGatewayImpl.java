package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.gateway;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway.VehicleBodyObjectTransferGateway;
import net.hwyz.iov.cloud.edd.mdm.service.common.exception.VehicleBodyOssUnavailableException;
import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageUploadTicket;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

/**
 * 车体图对象传输实现：COS 公有读下载 + 私有资源包预签名直传（Product 子域，MDM-DSN-CR-042 F32）
 * <p>
 * 只使用 EDD-OSS 签发的公有读地址与预签名 PUT 地址，MDM 不持有 COS 长期密钥；
 * 下载与上传均为流式，禁止把整图或整包加载进内存。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class VehicleBodyObjectTransferGatewayImpl implements VehicleBodyObjectTransferGateway {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(60);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @Override
    public InputStream open(String accessUrl) throws IOException {
        if (accessUrl == null || accessUrl.isBlank()) {
            throw new IOException("源图片访问地址为空");
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(accessUrl))
                .timeout(READ_TIMEOUT)
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                response.body().close();
                throw new IOException("源图片下载失败，HTTP " + response.statusCode());
            }
            return response.body();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("源图片下载被中断", e);
        }
    }

    @Override
    public void upload(VehicleBodyPackageUploadTicket ticket, Path file, long size) {
        if (ticket == null || ticket.getUploadUrl() == null || file == null) {
            throw new VehicleBodyOssUnavailableException("私有资源包上传票据或文件缺失");
        }
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(ticket.getUploadUrl()))
                .timeout(Duration.ofMinutes(10));
        if (ticket.getHeaders() != null) {
            for (Map.Entry<String, String> header : ticket.getHeaders().entrySet()) {
                builder.header(header.getKey(), header.getValue());
            }
        }
        try {
            builder.PUT(HttpRequest.BodyPublishers.ofFile(file));
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("私有资源包直传失败 objectId={}, size={}, http={}", ticket.getObjectId(), size,
                        response.statusCode());
                throw new VehicleBodyOssUnavailableException(
                        "私有资源包直传失败，HTTP " + response.statusCode());
            }
            log.info("私有资源包直传完成 objectId={}, size={}", ticket.getObjectId(), size);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new VehicleBodyOssUnavailableException("私有资源包直传被中断");
        } catch (IOException e) {
            throw new VehicleBodyOssUnavailableException("私有资源包直传失败: " + e.getMessage());
        }
    }

}
