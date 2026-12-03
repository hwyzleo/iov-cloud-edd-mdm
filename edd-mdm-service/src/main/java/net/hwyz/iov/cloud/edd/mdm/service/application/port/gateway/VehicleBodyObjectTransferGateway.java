package net.hwyz.iov.cloud.edd.mdm.service.application.port.gateway;

import net.hwyz.iov.cloud.edd.mdm.service.domain.model.valueobject.VehicleBodyPackageUploadTicket;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/**
 * 车体图对象传输端口（Product 子域，MDM-DSN-CR-042 F32）
 * <p>
 * 读：按 EDD-OSS 返回的公有读地址流式读取原图；
 * 写：按私有资源包票据把 ZIP 直传到 COS 预签名 PUT 地址，必须原样携带强制头。
 * 两侧均流式处理，禁止把整图或整包加载进内存。
 *
 * @author hwyz_leo
 */
public interface VehicleBodyObjectTransferGateway {

    /**
     * 打开源图片输入流，调用方负责关闭。
     *
     * @param accessUrl 图片公有读地址
     * @return 输入流
     * @throws IOException 读取失败
     */
    InputStream open(String accessUrl) throws IOException;

    /**
     * 直传 ZIP 到预签名地址。
     *
     * @param ticket 私有资源包上传票据
     * @param file   本地临时 ZIP 文件
     * @param size   文件字节数
     */
    void upload(VehicleBodyPackageUploadTicket ticket, Path file, long size);

}
