package org.dxy.app.config;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.listener.EventListener;
import org.dxy.application.listener.ProcessRecordListener;
import org.dxy.application.process.BurnManager;
import org.dxy.application.process.MigrateManager;
import org.dxy.application.process.TransportJobManager;
import org.dxy.application.process.ScanManager;
import org.dxy.domain.event.DomainEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.TimeUnit;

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
    public EventBus eventBus(
            List<EventListener<? extends DomainEvent>> allListeners,
            BurnManager burnManager,
            MigrateManager migrateManager,
            ScanManager scanManager,
            TransportJobManager transportJobManager,
            ProcessRecordListener processRecordListener) {

        EventBus eventBus = new EventBus();

        allListeners.forEach(listener -> {
            printSubscribers(listener);
            eventBus.register(listener);
        });

        printSubscribers(burnManager);
        eventBus.register(burnManager);

        printSubscribers(migrateManager);
        eventBus.register(migrateManager);

        printSubscribers(scanManager);
        eventBus.register(scanManager);

        printSubscribers(transportJobManager);
        eventBus.register(transportJobManager);

        printSubscribers(processRecordListener);
        eventBus.register(processRecordListener);

        return eventBus;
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
