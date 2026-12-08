package io.github.hpsocket.soa.framework.web.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.time.Clock;

/**
 * @author Bruce
 * @date 2026/7/7 14:03
 */
@Getter
public class SeriousExceptionEvent extends ApplicationEvent
{
    public SeriousExceptionEvent(Throwable error)
    {
        super(error);
    }

    public SeriousExceptionEvent(Throwable error, Clock clock)
    {
        super(error, clock);
    }

    @Override
    public Throwable getSource() {
        return (Throwable)super.getSource();
    }
}
