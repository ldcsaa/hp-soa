package io.github.hpsocket.soa.starter.rocketmq.properties;

import io.github.hpsocket.soa.framework.core.util.GeneralHelper;
import lombok.Getter;
import lombok.Setter;
import org.apache.rocketmq.common.attribute.TopicMessageType;
import org.apache.rocketmq.common.constant.PermName;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** <b>Topic 与 Consumer Group 自动创建属性</b><p>
 * 属性配置前缀："rocketmq.initialize"
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "rocketmq.initialize")
public class SoaTopicAndConsumerGroupInitializeProperties
{
    /** 是否开启自动创建Topic和Consumer Group */
    private boolean enabled = false;
    /** Name-Server 地址 */
    private String nameServerAddresses;
    /** Admin 管理组名称 */
    private String adminGroup = "ROCKETMQ_ANNOTATION_INIT_GROUP";
    /** Admin 管理实例前缀 */
    private String adminInstancePrefix = "ROCKETMQ-ANNOTATION-INIT-";
    /** 消息类型：{@linkplain org.apache.rocketmq.common.attribute.TopicMessageType} */
    private String topicMessageType = TopicMessageType.NORMAL.getValue();
    /** 读队列数量 */
    private int readQueueNums  = 8;
    /** 写队列数量 */
    private int writeQueueNums = 8;
    /** 队列权限 */
    private int queuePerm      = PermName.PERM_READ | PermName.PERM_WRITE | PermName.PERM_INHERIT;

    public TopicMessageType getTopicMessageTypeEnum()
    {
        return TopicMessageType.valueOf(GeneralHelper.safeString(this.topicMessageType).toUpperCase());
    }
}
