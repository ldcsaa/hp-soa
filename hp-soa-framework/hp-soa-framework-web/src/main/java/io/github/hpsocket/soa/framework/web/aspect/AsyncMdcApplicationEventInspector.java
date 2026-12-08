package io.github.hpsocket.soa.framework.web.aspect;

import io.github.hpsocket.soa.framework.core.mdc.MdcAttr;
import io.github.hpsocket.soa.framework.web.event.MdcApplicationEvent;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;

/** <b>HTTP 异步应用程序事件 MDC 拦截器</b><p>
 * 跟踪异步应用程序事件调用链，确保 MDC 上下文在异步执行中传播
 */
@Aspect
@Order(0)
public class AsyncMdcApplicationEventInspector
{
    private static final String POINTCUT_PATTERN = """
                                                     execution (public void *.*(..)) && args(event)"
                                                     && @annotation(org.springframework.scheduling.annotation.Async)
                                                     && 
                                                     (
                                                         @annotation(org.springframework.context.event.EventListener) ||
                                                         @annotation(org.springframework.transaction.event.TransactionalEventListener)
                                                     )
                                                   """;

    @Around(POINTCUT_PATTERN)
    public Object inspect(ProceedingJoinPoint joinPoint, MdcApplicationEvent event) throws Throwable
    {
        MdcAttr mdcAttr = event.getMdcAttr();
        if(mdcAttr != null)
            mdcAttr.putMdc();

        try
        {
            return joinPoint.proceed();
        }
        finally
        {
            if(mdcAttr != null)
                mdcAttr.removeMdc();
        }
    }

}
