package org.dxy.infrastructure.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.type.po.DomainEventPO;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.port.repository.EventRepository;
import org.dxy.infrastructure.dao.service.EventService;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @description 数据库实现的事件仓储
 * @author dxy
 * @createTime 2026/1/28 23:08
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class EventRepositoryImpl implements EventRepository {
    
    private final EventService eventService;
    private final ObjectMapper objectMapper;

    @Override
    public void save(List<DomainEvent> events) {
        for (DomainEvent event : events) {
            save(event);
        }
    }
    
    public void save(DomainEvent event) {
        try {
            String eventData = objectMapper.writeValueAsString(event);
            
            DomainEventPO eventPO = DomainEventPO.builder()
                    .eventType(event.getClass().getSimpleName())
                    .eventData(eventData)
                    .aggregateId(getAggregateId(event))
                    .aggregateType(getAggregateType(event))
                    .version(1)
                    .build();
            
            eventService.save(eventPO);
            
            log.debug("保存事件成功: {} - {}", eventPO.getId(), event.getClass().getSimpleName());
        } catch (JsonProcessingException e) {
            log.error("保存事件失败: {}", event.getClass().getSimpleName(), e);
        }
    }
    
    /**
     * 获取所有事件
     */
    public List<EventWrapper> findAll() {
        List<DomainEventPO> eventPOs = eventService.list();
        return eventPOs.stream()
                .map(this::convertToWrapper)
                .filter(wrapper -> wrapper != null)
                .collect(Collectors.toList());
    }
    
    /**
     * 根据ID查找事件
     */
    public EventWrapper findById(Long eventId) {
        DomainEventPO eventPO = eventService.getById(eventId);
        return convertToWrapper(eventPO);
    }
    
    private EventWrapper convertToWrapper(DomainEventPO eventPO) {
        if (eventPO == null) {
            return null;
        }
        
        try {
            DomainEvent event = objectMapper.readValue(eventPO.getEventData(), DomainEvent.class);
            return new EventWrapper(
                    eventPO.getId(),
                    eventPO.getEventType(),
                    eventPO.getCreateTime(),
                    event
            );
        } catch (JsonProcessingException e) {
            log.error("反序列化事件失败: {}", eventPO.getId(), e);
            return null;
        }
    }
    
    private String getAggregateId(DomainEvent event) {
        // 根据事件类型提取聚合根ID，这里需要根据具体的事件实现
        return "unknown";
    }
    
    private String getAggregateType(DomainEvent event) {
        // 根据事件类型确定聚合根类型
        String eventName = event.getClass().getSimpleName();
        if (eventName.contains("Task")) {
            return "Task";
        } else if (eventName.contains("Resource")) {
            return "Resource";
        }
        return "Unknown";
    }
    
    /**
     * 事件包装器，用于存储事件元数据
     */
    public static class EventWrapper {
        private Long id;
        private String eventType;
        private java.time.LocalDateTime timestamp;
        private DomainEvent event;
        
        public EventWrapper() {}
        
        public EventWrapper(Long id, String eventType, java.time.LocalDateTime timestamp, DomainEvent event) {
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
        
        public java.time.LocalDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(java.time.LocalDateTime timestamp) { this.timestamp = timestamp; }
        
        public DomainEvent getEvent() { return event; }
        public void setEvent(DomainEvent event) { this.event = event; }
    }
}