
package io.github.hpsocket.soa.starter.rocketmq.config;

import io.github.hpsocket.soa.starter.rocketmq.properties.SoaTopicAndConsumerGroupInitializeProperties;
import io.github.hpsocket.soa.starter.rocketmq.support.RocketMQTopicAndConsumerGroupInitializer;
import org.apache.rocketmq.tools.admin.DefaultMQAdminExt;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;

/** <b>RocketMQ 自动初始化配置配置</b> */
@AutoConfiguration
@ConditionalOnClass(DefaultMQAdminExt.class)
@ConditionalOnBooleanProperty(name = "rocketmq.initialize.enabled")
@EnableConfigurationProperties(SoaTopicAndConsumerGroupInitializeProperties.class)
public class SoaRocketmqInitializeConfig
{
    @Bean
    RocketMQTopicAndConsumerGroupInitializer rocketmqTopicAndConsumerGroupInitializer(
        ApplicationContext applicationContext,
        SoaTopicAndConsumerGroupInitializeProperties initializeProperties)
    {
        return new RocketMQTopicAndConsumerGroupInitializer(applicationContext, initializeProperties);
    }
    
}
