package io.github.hpsocket.soa.starter.rocketmq.support;

import io.github.hpsocket.soa.framework.core.util.GeneralHelper;
import io.github.hpsocket.soa.starter.rocketmq.properties.SoaTopicAndConsumerGroupInitializeProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.annotation.RocketMQMessageListener;
import org.apache.rocketmq.common.TopicAttributes;
import org.apache.rocketmq.common.TopicConfig;
import org.apache.rocketmq.remoting.protocol.body.ClusterInfo;
import org.apache.rocketmq.remoting.protocol.route.BrokerData;
import org.apache.rocketmq.remoting.protocol.subscription.SubscriptionGroupConfig;
import org.apache.rocketmq.tools.admin.DefaultMQAdminExt;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.annotation.Order;

import java.util.*;

@Slf4j
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RocketMQTopicAndConsumerGroupInitializer implements ApplicationRunner
{
    private final ApplicationContext applicationContext;
    private final SoaTopicAndConsumerGroupInitializeProperties initializeProperties;

    @Override
    public void run(ApplicationArguments args)
    {
        if(!initializeProperties.isEnabled())
        {
            log.warn("'rocketmq.initialize.enabled' is false, skip annotation auto initialization");
            return;
        }

        String nameServer = initializeProperties.getNameServer();
        if(GeneralHelper.isStrEmpty(nameServer))
        {
            log.warn("'rocketmq.initialize.name-server' not configured, skip annotation auto initialization");
            return;
        }

        Map<String, Object> listeners = applicationContext.getBeansWithAnnotation(RocketMQMessageListener.class);
        if(listeners.isEmpty())
        {
            log.info("No @RocketMQMessageListener annotated consumer beans found");
            return;
        }

        Set<String> topics = new LinkedHashSet<>();
        Set<String> consumerGroups = new LinkedHashSet<>();

        for(Object bean : listeners.values())
        {
            Class<?> targetClass = AopUtils.getTargetClass(bean);
            RocketMQMessageListener ann = AnnotationUtils.findAnnotation(targetClass, RocketMQMessageListener.class);
            
            if(ann != null)
            {
                String topic = applicationContext.getEnvironment().resolvePlaceholders(ann.topic());
                String group = applicationContext.getEnvironment().resolvePlaceholders(ann.consumerGroup());
                
                if(GeneralHelper.isStrNotEmpty(topic))
                    topics.add(topic);
                if(GeneralHelper.isStrNotEmpty(group))
                    consumerGroups.add(group);
            }
        }

        if(topics.isEmpty() && consumerGroups.isEmpty())
            return;

        DefaultMQAdminExt adminExt = new DefaultMQAdminExt(initializeProperties.getAdminGroup());
        adminExt.setNamesrvAddr(nameServer);
        adminExt.setInstanceName(initializeProperties.getAdminInstancePrefix() + System.currentTimeMillis());

        try
        {
            adminExt.start();
            Set<String> masterAddresses = resolveMasterBrokerAddresses(adminExt);
            
            if(masterAddresses.isEmpty())
            {
                log.warn("No available master broker address obtained, skip creation");
                return;
            }

            for(String topic : topics)
                createTopicIfAbsent(adminExt, masterAddresses, topic, initializeProperties.getReadQueueNums(), initializeProperties.getWriteQueueNums());
            
            for(String group : consumerGroups)
                createOrUpdateConsumerGroup(adminExt, masterAddresses, group);
        }
        catch(Exception e)
        {
            log.error("Failed to automatically initialize Topic/ConsumerGroup based on @RocketMQMessageListener");
            throw new RuntimeException(e);
        }
        finally
        {
            adminExt.shutdown();
        }
    }

    private Set<String> resolveMasterBrokerAddresses(DefaultMQAdminExt adminExt) throws Exception
    {
        Set<String> masters = new HashSet<>();
        ClusterInfo clusterInfo = adminExt.examineBrokerClusterInfo();
        
        if(clusterInfo == null || clusterInfo.getBrokerAddrTable() == null)
            return masters;
        
        for(BrokerData brokerData : clusterInfo.getBrokerAddrTable().values())
        {
            if(brokerData.getBrokerAddrs() != null)
            {
                String masterAddr = brokerData.getBrokerAddrs().get(0L);
                if(GeneralHelper.isStrNotEmpty(masterAddr))
                    masters.add(masterAddr);
            }
        }
        
        return masters;
    }

    private void createTopicIfAbsent(DefaultMQAdminExt adminExt, Set<String> masterAddresses, String topicName, int readQueueNums, int writeQueueNums)
    {
        try
        {
            adminExt.examineTopicRouteInfo(topicName);
            log.info("Topic already exists, skip creation: {}", topicName);
        }
        catch(Exception ex)
        {
            TopicConfig config = new TopicConfig();
            config.setTopicName(topicName);
            config.setReadQueueNums(readQueueNums);
            config.setWriteQueueNums(writeQueueNums);
            config.setPerm(initializeProperties.getQueuePerm());

            Map<String, String> attributes = new HashMap<>();
            attributes.put("+" + TopicAttributes.TOPIC_MESSAGE_TYPE_ATTRIBUTE.getName(), initializeProperties.getTopicMessageType());
            config.setAttributes(attributes);

            for(String masterAddress : masterAddresses)
            {
                try
                {
                    adminExt.createAndUpdateTopicConfig(masterAddress, config);
                    log.info("Created Topic: {} on broker [{}]", topicName, masterAddress);
                }
                catch(Exception e)
                {
                    log.error("Failed to create Topic [{}] on broker [{}]", topicName, masterAddress, e);
                    throw new RuntimeException(e);
                }
            }
        }
    }

    private void createOrUpdateConsumerGroup(DefaultMQAdminExt adminExt, Set<String> masterAddresses, String consumerGroup)
    {
        SubscriptionGroupConfig groupConfig = new SubscriptionGroupConfig();
        groupConfig.setGroupName(consumerGroup);
        groupConfig.setConsumeEnable(true);
        groupConfig.setConsumeFromMinEnable(true);

        for(String masterAddr : masterAddresses)
        {
            try
            {
                adminExt.createAndUpdateSubscriptionGroupConfig(masterAddr, groupConfig);
                log.info("Ensured ConsumerGroup exists: {} on broker [{}]", consumerGroup, masterAddr);
            }
            catch(Exception e)
            {
                log.error("Failed to create ConsumerGroup [{}] on broker [{}]", consumerGroup, masterAddr, e);
                throw new RuntimeException(e);
            }
        }
    }

}
