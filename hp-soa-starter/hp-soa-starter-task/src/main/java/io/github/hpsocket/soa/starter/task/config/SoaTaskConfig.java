
package io.github.hpsocket.soa.starter.task.config;

import io.github.hpsocket.soa.framework.core.mdc.MdcAttr;
import io.github.hpsocket.soa.framework.web.support.WebServerHelper;
import io.github.hpsocket.soa.starter.task.aspect.ScheduledTaskTraceIdInspector;
import io.github.hpsocket.soa.starter.task.properties.SoaTaskProperties;
import io.github.hpsocket.soa.starter.task.properties.SoaTaskProperties.Scheduling;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.task.TaskExecutionAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.task.ThreadPoolTaskExecutorBuilder;
import org.springframework.boot.task.ThreadPoolTaskExecutorCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.task.TaskDecorator;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.util.concurrent.*;

/** <b>HP-SOA Task 配置</b> */
@EnableAsync
@EnableScheduling
@AutoConfiguration
@Import(ScheduledTaskTraceIdInspector.class)
@EnableConfigurationProperties({SoaTaskProperties.class})
@ConditionalOnProperty(name = "spring.task.enabled", matchIfMissing = true)
public class SoaTaskConfig
{
    public static final String mdcTaskDecoratorBeanName        = "mdcTaskDecorator";
    public static final String applicationTaskExecutorBeanName = TaskExecutionAutoConfiguration.APPLICATION_TASK_EXECUTOR_BEAN_NAME;
    
    private SoaTaskProperties soaTaskProperties;
    
    public SoaTaskConfig(SoaTaskProperties soaTaskProperties)
    {
        this.soaTaskProperties = soaTaskProperties;
    }
    
    /** Task 任务装饰器（注入 {@linkplain org.slf4j.MDC MDC} 调用链跟踪信息）*/
    @Bean(mdcTaskDecoratorBeanName)
    @ConditionalOnMissingBean(name = mdcTaskDecoratorBeanName)
    TaskDecorator taskDecorator()
    {
        return new TaskDecorator()
        {    
            @Override
            public Runnable decorate(Runnable runnable)
            {
                MdcAttr mdcAttr = MdcAttr.fromMdc();
                
                return new Runnable()
                {
                    @Override
                    public void run()
                    {
                        try
                        {
                            mdcAttr.putMdc();
                            runnable.run();
                        }
                        finally
                        {
                            mdcAttr.removeMdc();
                        }
                    }
                };
            }
        };
    }
    
    /** 异步任务执行器（绑定 {@linkplain TaskDecorator}，使 {@linkplain org.slf4j.MDC MDC} 调用链信息跨线程传播）<p>
     * Spring Boot 的 <i>applicationTaskExecutor</i> 自动配置受 <i>OnExecutorCondition</i> 约束：当容器中已存在
     * {@linkplain java.util.concurrent.Executor Executor} Bean（例如本配置类的 {@link #taskScheduler()}）时不会创建，
     * 从而导致 {@link #taskDecorator()} 无处生效，故此处显式创建。<br>
     * 执行器参数复用 Spring Boot 的 <i>spring.task.execution.*</i> 配置，并应用容器中所有
     * {@linkplain ThreadPoolTaskExecutorCustomizer}（如 {@link #taskExecutorCustomizer()}）
     */
    @Bean(applicationTaskExecutorBeanName)
    @ConditionalOnMissingBean(name = applicationTaskExecutorBeanName)
    ThreadPoolTaskExecutor applicationTaskExecutor(
        ThreadPoolTaskExecutorBuilder builder,
        @Qualifier(mdcTaskDecoratorBeanName) TaskDecorator taskDecorator)
    {
        return builder.taskDecorator(taskDecorator).build();
    }

    /** {@linkplain AsyncConfigurer} 异步配置：把 <i>@Async</i> 的执行器指向 {@linkplain #applicationTaskExecutorBeanName}<p>
     * 注意：容器中只允许存在一个 {@linkplain AsyncConfigurer} Bean，应用程序可自行定义（此时本配置自动退让）
     */
    @Bean
    @ConditionalOnMissingBean(AsyncConfigurer.class)
    AsyncConfigurer asyncConfigurer(@Qualifier(applicationTaskExecutorBeanName) ThreadPoolTaskExecutor applicationTaskExecutor)
    {
        return new AsyncConfigurer()
        {
            @Override
            public Executor getAsyncExecutor()
            {
                return applicationTaskExecutor;
            }
        };
    }

    @Bean
    ThreadPoolTaskExecutorCustomizer taskExecutorCustomizer()
    {
        return new ThreadPoolTaskExecutorCustomizer()
        {
            @Override
            public void customize(ThreadPoolTaskExecutor taskExecutor)
            {
                String executionRejectionPolicy = soaTaskProperties.getExecution().getPool().getRejectionPolicy();
                RejectedExecutionHandler rjh = WebServerHelper.parseRejectedExecutionHandler(executionRejectionPolicy, WebServerHelper.DEFAULT_REJECTION_POLICY);
                taskExecutor.setRejectedExecutionHandler(rjh);
            }
        };
    }

    @Bean
    @SuppressWarnings("serial")
    ThreadPoolTaskScheduler taskScheduler()
    {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler()
        {
            @Override
            protected ScheduledExecutorService createExecutor(int poolSize, ThreadFactory threadFactory, RejectedExecutionHandler rejectedExecutionHandler)
            {
                return new ScheduledThreadPoolExecutor(poolSize, threadFactory, rejectedExecutionHandler)
                {
                    @Override
                    public ScheduledFuture<?> schedule(Runnable command, long delay, TimeUnit unit)
                    {
                        return super.schedule(wrapCommand(command), delay, unit);
                    }
                    
                    @Override
                    public <V> ScheduledFuture<V> schedule(Callable<V> callable, long delay, TimeUnit unit)
                    {
                        return super.schedule(wrapCommand(callable), delay, unit);
                    }
                    
                    @Override
                    public ScheduledFuture<?> scheduleAtFixedRate(Runnable command, long initialDelay, long period, TimeUnit unit)
                    {
                        return super.scheduleAtFixedRate(wrapCommand(command), initialDelay, period, unit);
                    }
                    
                    @Override
                    public ScheduledFuture<?> scheduleWithFixedDelay(Runnable command, long initialDelay, long delay, TimeUnit unit)
                    {
                        return super.scheduleWithFixedDelay(wrapCommand(command), initialDelay, delay, unit);
                    }
                    
                    private Runnable wrapCommand(Runnable r)
                    {
                        return new Runnable()
                        {
                            @Override
                            public void run()
                            {
                                MdcAttr mdcAttr = WebServerHelper.createMdcAttr();
                                
                                try
                                {
                                    mdcAttr.putMdc();
                                    r.run();
                                }
                                finally
                                {
                                    mdcAttr.removeMdc();
                                }
                            }
                        };
                    }
                    
                    private <T> Callable<T> wrapCommand(Callable<T> t)
                    {
                        return new Callable<>()
                        {
                            @Override
                            public T call()  throws Exception
                            {
                                MdcAttr mdcAttr = WebServerHelper.createMdcAttr();
                                
                                try
                                {
                                    mdcAttr.putMdc();
                                    return t.call();
                                }
                                finally
                                {
                                    mdcAttr.removeMdc();
                                }
                            }
                        };
                    }
                };
            }
        };
        
        Scheduling scheduling = soaTaskProperties.getScheduling();
        
        scheduler.setThreadNamePrefix(scheduling.getThreadNamePrefix());
        scheduler.setPoolSize(scheduling.getPool().getSize());
        scheduler.setWaitForTasksToCompleteOnShutdown(scheduling.getShutdown().isAwaitTermination());
        scheduler.setAwaitTerminationMillis(scheduling.getShutdown().getAwaitTerminationPeriod());

        String schedulingRejectionPolicy = scheduling.getPool().getRejectionPolicy();
        RejectedExecutionHandler rjh = WebServerHelper.parseRejectedExecutionHandler(schedulingRejectionPolicy, "ABORT");
        scheduler.setRejectedExecutionHandler(rjh);

        return scheduler;
    }

}
