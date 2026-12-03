package net.hwyz.iov.cloud.edd.mdm.service.infrastructure.messaging.kafka;

import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.MdmKafkaTopicProperties;
import net.hwyz.iov.cloud.edd.mdm.service.infrastructure.config.MdmKafkaTopicProvisioningProperties;
import net.hwyz.iov.cloud.framework.kafka.topic.KafkaTopicDefinition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MDM Kafka Topic 定义提供者单元测试
 * <p>
 * 校验向 FW-KAFKA 声明的 Topic 目录与 {@link MdmKafkaTopicProperties} 的 19 个生产 Topic 完全一致，
 * 且分区/副本/cleanup.policy 取自环境参数；用于防止框架 Catalog 为空导致启动失败（发布阻断）。
 *
 * @author hwyz_leo
 */
@DisplayName("MDM 向 FW-KAFKA 声明生产 Topic 目录")
class MdmKafkaTopicDefinitionProviderTest {

    @Test
    @DisplayName("声明全部 19 个 mdm.* 生产 Topic，名称唯一且不重复")
    void declaresAllProducerTopics() {
        MdmKafkaTopicProperties topicProperties = new MdmKafkaTopicProperties();
        MdmKafkaTopicDefinitionProvider provider =
                new MdmKafkaTopicDefinitionProvider(topicProperties, new MdmKafkaTopicProvisioningProperties());

        Collection<KafkaTopicDefinition> definitions = provider.topicDefinitions();

        assertEquals(19, definitions.size());
        Set<String> names = new HashSet<>();
        for (KafkaTopicDefinition definition : definitions) {
            assertTrue(names.add(definition.name()), "重复 Topic: " + definition.name());
            assertTrue(definition.name().startsWith("mdm."), "非 mdm.* Topic: " + definition.name());
        }
        assertEquals(new HashSet<>(topicProperties.producerTopics()), names);
        assertEquals(Set.of(), new HashSet<>(topicProperties.consumerTopics()));
    }

    @Test
    @DisplayName("分区/副本/cleanup.policy 来自配置，可按环境覆盖")
    void appliesProvisioningParameters() {
        MdmKafkaTopicProvisioningProperties provisioning = new MdmKafkaTopicProvisioningProperties();
        provisioning.setPartitions(6);
        provisioning.setReplicationFactor((short) 2);
        provisioning.setCleanupPolicy("compact");

        Collection<KafkaTopicDefinition> definitions =
                new MdmKafkaTopicDefinitionProvider(new MdmKafkaTopicProperties(), provisioning)
                        .topicDefinitions();

        KafkaTopicDefinition first = definitions.iterator().next();
        assertEquals(6, first.partitions());
        assertEquals(2, first.replicationFactor());
        assertEquals("compact", first.configs().get("cleanup.policy"));
    }

    @Test
    @DisplayName("默认参数：3 分区、1 副本、delete 清理策略")
    void defaultParameters() {
        MdmKafkaTopicProvisioningProperties provisioning = new MdmKafkaTopicProvisioningProperties();
        assertEquals(3, provisioning.getPartitions());
        assertEquals(1, provisioning.getReplicationFactor());
        assertEquals("delete", provisioning.configs().get("cleanup.policy"));
        assertFalse(provisioning.configs().isEmpty());
    }

}
