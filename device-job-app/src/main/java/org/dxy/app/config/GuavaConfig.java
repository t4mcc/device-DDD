package org.dxy.app.config;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.listener.BurnCompletedListener;
import org.dxy.application.listener.DiscMoveCompletedListener;
import org.dxy.application.listener.DiscReturnCompletedListener;
import org.dxy.application.listener.EventListener;
import org.dxy.application.saga.TaskSaga;
import org.dxy.domain.event.DomainEvent;
import org.dxy.infrastructure.listener.TaskReadSyncListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.google.common.eventbus.Subscribe;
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

//    @Bean
//    public EventBus eventBus(List<EventListener<? extends DomainEvent>> allListeners, TaskSaga taskSaga) {
//        EventBus eventBus = new EventBus();
//        allListeners.forEach(eventBus::register);
//        eventBus.register(taskSaga);
//        return eventBus;
//    }


    @Bean
    public EventBus eventBus(
            List<EventListener<? extends DomainEvent>> allListeners,
            TaskSaga taskSaga,
            DiscMoveCompletedListener discMoveCompletedListener,
            BurnCompletedListener burnCompletedListener,
            DiscReturnCompletedListener discReturnCompletedListener,
            TaskReadSyncListener taskReadSyncListener) {

        EventBus eventBus = new EventBus();

        allListeners.forEach(listener -> {
            printSubscribers(listener);
            eventBus.register(listener);
        });

        printSubscribers(taskSaga);
        eventBus.register(taskSaga);

        printSubscribers(discMoveCompletedListener);
        eventBus.register(discMoveCompletedListener);

        printSubscribers(burnCompletedListener);
        eventBus.register(burnCompletedListener);

        printSubscribers(discReturnCompletedListener);
        eventBus.register(discReturnCompletedListener);

        printSubscribers(taskReadSyncListener);
        eventBus.register(taskReadSyncListener);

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
