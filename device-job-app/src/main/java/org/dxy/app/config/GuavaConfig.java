package org.dxy.app.config;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.DomainEvent;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Guava EventBus 配置。
 * <p>EventBus 不再在构造时注入监听器（否则会与依赖 EventBus 的监听器形成循环依赖）。
 * 监听器改为在所有单例就绪后统一注册。</p>
 */
@Slf4j
@Configuration
public class GuavaConfig {

    @Bean(name = "cache")
    public Cache<String, String> cache() {
        return CacheBuilder.newBuilder()
                .expireAfterWrite(3, TimeUnit.SECONDS)
                .build();
    }

    @Bean
    public EventBus eventBus() {
        return new EventBus();
    }

    /**
     * 在所有单例 Bean 实例化完成后，把所有 EventListener 注册到 EventBus。
     * 此时 EventBus 已就绪，且不会要求 EventBus 反向依赖监听器。
     */
    @Bean
    public SmartInitializingSingleton eventBusRegistrar(EventBus eventBus,
                                                        List<EventListener<? extends DomainEvent>> allListeners) {
        return () -> allListeners.forEach(listener -> {
            printSubscribers(listener);
            eventBus.register(listener);
        });
    }

    private void printSubscribers(Object bean) {
        for (Method method : bean.getClass().getMethods()) {
            if (method.isAnnotationPresent(Subscribe.class)) {
                log.info(
                        "EventBus Subscribe -> {}#{}({})",
                        bean.getClass().getSimpleName(),
                        method.getName(),
                        method.getParameterTypes()[0].getSimpleName()
                );
            }
        }
    }
}
