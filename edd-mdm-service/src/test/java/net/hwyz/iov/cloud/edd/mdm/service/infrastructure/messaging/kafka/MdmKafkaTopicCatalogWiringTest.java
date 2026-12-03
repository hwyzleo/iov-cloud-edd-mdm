package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.messaging.kafka;

import net.hwyz.iov.cloud.framework.kafka.topic.KafkaTopicCatalog;
import net.hwyz.iov.cloud.framework.kafka.topic.KafkaTopicDefinition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 框架 Topic Catalog 装配回归测试
 * <p>
 * 回归 MDM 发布失败问题：当 nacos 共享配置把 {@code iov.kafka.topic-provisioning.enabled} 置为 true 时，
 * FW-KAFKA 会创建 {@code kafkaTopicCatalog}；若服务未提供任何 {@code KafkaTopicDefinition}
 * 则启动失败（"Topic Provisioning 已启用，但未声明任何 Topic Definition"）。
 * 本测试以启用状态装配上下文，断言 MDM 通过 {@link MdmKafkaTopicDefinitionProvider}
 * 声明了 19 个 {@code mdm.*} Topic，保证与 VMD 相同的框架化声明路径生效。
 *
 * @author hwyz_leo
 */
@SpringBootTest(properties = {
        "iov.kafka.topic-provisioning.enabled=true",
        // 避免测试期真的连 Broker：拉长首次探测延迟，测试只校验 Catalog 装配结果
        "iov.kafka.topic-provisioning.initial-delay=1h",
        "iov.kafka.topic-provisioning.retry.max-interval=1h",
        "edd.mdm.kafka.topic-initialization.enabled=false",
        "edd.mdm.vehicle-body.package.worker-enabled=false"
})
@DisplayName("启用框架 Topic Provisioning 时 Catalog 非空")
class MdmKafkaTopicCatalogWiringTest {

    @Autowired
    private KafkaTopicCatalog kafkaTopicCatalog;

    @Test
    @DisplayName("Catalog 包含 MDM 的 19 个生产 Topic")
    void catalogContainsMdmTopics() {
        assertNotNull(kafkaTopicCatalog);
        Collection<KafkaTopicDefinition> definitions = kafkaTopicCatalog.definitions();
        assertEquals(19, definitions.size());
        assertEquals(true, kafkaTopicCatalog.contains("mdm.brand"));
        assertEquals(true, kafkaTopicCatalog.contains("mdm.vehicle-node"));
    }

}
