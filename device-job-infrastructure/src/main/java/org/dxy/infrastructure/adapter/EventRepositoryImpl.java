package org.dxy.infrastructure.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.port.EventRepository;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * @description Redis实现的事件仓储
 * @author dxy
 * @createTime 2026/1/26 22:00
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class EventRepositoryImpl implements EventRepository {
    
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;
    
    private static final String EVENT_KEY_PREFIX = "event:";
    private static final String EVENT_COUNTER_KEY = "event:counter";
    private static final String EVENT_LIST_KEY = "events:all";

    @Override
    public void save(List<DomainEvent> events) {
        for (DomainEvent event : events) {
            save(event);
        }
    }
    
    public void save(DomainEvent event) {
        try {
            // 生成事件ID
            Long eventId = redisTemplate.opsForValue().increment(EVENT_COUNTER_KEY);
            
            // 创建事件包装器
            EventWrapper wrapper = new EventWrapper(
                eventId,
                event.getClass().getSimpleName(),
                LocalDateTime.now(),
                event
            );
            
            String eventKey = EVENT_KEY_PREFIX + eventId;
            String eventJson = objectMapper.writeValueAsString(wrapper);
            
            // 保存事件
            redisTemplate.opsForValue().set(eventKey, eventJson);
            
            // 添加到事件列表
            redisTemplate.opsForList().rightPush(EVENT_LIST_KEY, eventId.toString());
            
            log.debug("保存事件成功: {} - {}", eventId, event.getClass().getSimpleName());
        } catch (JsonProcessingException e) {
            log.error("保存事件失败: {}", event.getClass().getSimpleName(), e);
        }
    }
    
    /**
     * 获取所有事件
     */
    public List<EventWrapper> findAll() {
        List<String> eventIds = redisTemplate.opsForList().range(EVENT_LIST_KEY, 0, -1);
        if (eventIds == null || eventIds.isEmpty()) {
            return List.of();
        }
        
        return eventIds.stream()
                .map(this::findById)
                .filter(wrapper -> wrapper != null)
                .toList();
    }
    
    /**
     * 根据ID查找事件
     */
    public EventWrapper findById(String eventId) {
        try {
            String eventKey = EVENT_KEY_PREFIX + eventId;
            String eventJson = redisTemplate.opsForValue().get(eventKey);
            
            if (eventJson == null) {
                return null;
            }
            
            return objectMapper.readValue(eventJson, EventWrapper.class);
        } catch (JsonProcessingException e) {
            log.error("反序列化事件失败: {}", eventId, e);
            return null;
        }
    }
    
    /**
     * 事件包装器，用于存储事件元数据
     */
    public static class EventWrapper {
        private Long id;
        private String eventType;
        private LocalDateTime timestamp;
        private DomainEvent event;
        
        public EventWrapper() {}
        
        public EventWrapper(Long id, String eventType, LocalDateTime timestamp, DomainEvent event) {
            this.id = id;
            this.eventType = eventType;
            this.timestamp = timestamp;
            this.event = event;
        }
        
        // Getters and Setters
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        
        public String getEventType() { return eventType; }
        public void setEventType(String eventType) { this.eventType = eventType; }
        
        public LocalDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
        
        public DomainEvent getEvent() { return event; }
        public void setEvent(DomainEvent event) { this.event = event; }
    }
}