
package io.github.hpsocket.soa.starter.rocketmq.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.TypeReference;
import org.apache.rocketmq.client.apis.message.MessageView;

import java.lang.reflect.Type;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** <b>RocketMQ 通用辅助类</b> */
public class RocketmqHelper
{
    /** {@linkplain MessageView} 消息内容转为 {@linkplain byte[]} */
    public static final byte[] getMessageViewBody(MessageView messageView)
    {
        ByteBuffer byteBuffer = messageView.getBody();
        byte[] body = new byte[byteBuffer.remaining()];
        
        byteBuffer.get(body);
        return body;
    }

    /** {@linkplain MessageView} 消息内容转为 {@linkplain String} */
    public static final String getMessageViewBodyAsString(MessageView messageView)
    {
        return StandardCharsets.UTF_8.decode(messageView.getBody()).toString();
    }
    
    /** {@linkplain MessageView} 消息内容转为 {@linkplain JSONObject} */
    public static final JSONObject getMessageViewBodyAsJsonObject(MessageView messageView)
    {
        return JSON.parseObject(getMessageViewBody(messageView));
    }

    /** {@linkplain MessageView} 消息内容转为指定类型对象 */
    public static final<T> T getMessageViewBodyAsObject(MessageView messageView, Class<T> clazz)
    {
        return JSON.parseObject(getMessageViewBody(messageView), clazz);
    }

    /** {@linkplain MessageView} 消息内容转为指定泛型对象 */
    public static final<T, P> T getMessageExtBodyAsGenericObject(MessageView messageView, Class<T> clazz, Class<P> paramClass)
    {
        Type type = TypeReference.parametricType(clazz, paramClass);
        return JSON.parseObject(getMessageViewBody(messageView), type);
    }
    
}
