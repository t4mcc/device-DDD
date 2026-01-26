package org.dxy.infrastructure.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.constant.ResourceStatus;
import org.dxy.domain.constant.ResourceType;
import org.dxy.domain.model.aggregate.Resource;
import org.dxy.domain.model.vo.ResourceId;
import org.dxy.domain.port.ResourceRepository;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @description Redis实现的资源仓储
 * @author dxy
 * @createTime 2026/1/26 21:53
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ResourceRepositoryImpl implements ResourceRepository {
    
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;
    
    private static final String RESOURCE_KEY_PREFIX = "resource:";
    private static final String RESOURCE_TYPE_INDEX_PREFIX = "resource:type:";
    private static final String RESOURCE_STATUS_INDEX_PREFIX = "resource:status:";
    private static final String IDLE_RESOURCES_KEY = "resources:idle";

    @Override
    public int countIdle(ResourceType type) {
        String key = RESOURCE_TYPE_INDEX_PREFIX + type.name() + ":idle";
        Set<String> resourceIds = redisTemplate.opsForSet().members(key);
        return resourceIds != null ? resourceIds.size() : 0;
    }

    @Override
    public List<Resource> findIdle(ResourceType type, int limit) {
        String key = RESOURCE_TYPE_INDEX_PREFIX + type.name() + ":idle";
        Set<String> resourceIds = redisTemplate.opsForSet().members(key);
        
        if (resourceIds == null || resourceIds.isEmpty()) {
            return List.of();
        }
        
        return resourceIds.stream()
                .limit(limit)
                .map(this::findByIdString)
                .filter(resource -> resource != null && resource.isIdle())
                .collect(Collectors.toList());
    }

    @Override
    public boolean save(Resource resource) {
        try {
            String resourceKey = RESOURCE_KEY_PREFIX + resource.getId().getValue();
            String resourceJson = objectMapper.writeValueAsString(resource);
            
            // 保存资源数据
            redisTemplate.opsForValue().set(resourceKey, resourceJson);
            
            // 更新索引
            updateIndexes(resource);
            
            log.debug("保存资源成功: {}", resource.getId().getValue());
            return true;
        } catch (JsonProcessingException e) {
            log.error("保存资源失败: {}", resource.getId().getValue(), e);
            return false;
        }
    }

    @Override
    public boolean saveAll(List<Resource> resources) {
        boolean allSuccess = true;
        for (Resource resource : resources) {
            if (!save(resource)) {
                allSuccess = false;
            }
        }
        return allSuccess;
    }

    @Override
    public Resource findOneIdle(ResourceType resourceType) {
        String key = RESOURCE_TYPE_INDEX_PREFIX + resourceType.name() + ":idle";
        String resourceId = redisTemplate.opsForSet().randomMember(key);
        
        if (resourceId == null) {
            return null;
        }
        
        return findByIdString(resourceId);
    }

    @Override
    public Resource findById(ResourceId resourceId) {
        return findByIdString(resourceId.getValue().toString());
    }

    @Override
    public boolean delete(Resource resource) {
        try {
            String resourceKey = RESOURCE_KEY_PREFIX + resource.getId().getValue();
            
            // 删除资源数据
            redisTemplate.delete(resourceKey);
            
            // 清理索引
            cleanupIndexes(resource);
            
            log.debug("删除资源成功: {}", resource.getId().getValue());
            return true;
        } catch (Exception e) {
            log.error("删除资源失败: {}", resource.getId().getValue(), e);
            return false;
        }
    }
    
    private Resource findByIdString(String resourceIdStr) {
        try {
            String resourceKey = RESOURCE_KEY_PREFIX + resourceIdStr;
            String resourceJson = redisTemplate.opsForValue().get(resourceKey);
            
            if (resourceJson == null) {
                return null;
            }
            
            return objectMapper.readValue(resourceJson, Resource.class);
        } catch (JsonProcessingException e) {
            log.error("反序列化资源失败: {}", resourceIdStr, e);
            return null;
        }
    }
    
    private void updateIndexes(Resource resource) {
        String resourceIdStr = resource.getId().getValue().toString();
        ResourceType type = resource.getResourceType();
        ResourceStatus status = resource.getStatus();
        
        // 清理旧索引
        cleanupIndexes(resource);
        
        // 添加类型索引
        String typeKey = RESOURCE_TYPE_INDEX_PREFIX + type.name();
        redisTemplate.opsForSet().add(typeKey, resourceIdStr);
        
        // 添加状态索引
        String statusKey = RESOURCE_STATUS_INDEX_PREFIX + status.name();
        redisTemplate.opsForSet().add(statusKey, resourceIdStr);
        
        // 添加类型+状态组合索引
        String typeStatusKey = RESOURCE_TYPE_INDEX_PREFIX + type.name() + ":" + status.name().toLowerCase();
        redisTemplate.opsForSet().add(typeStatusKey, resourceIdStr);
        
        // 如果是空闲状态，添加到全局空闲资源集合
        if (status == ResourceStatus.IDLE) {
            redisTemplate.opsForSet().add(IDLE_RESOURCES_KEY, resourceIdStr);
        }
    }
    
    private void cleanupIndexes(Resource resource) {
        String resourceIdStr = resource.getId().getValue().toString();
        
        // 从所有可能的索引中移除
        for (ResourceType type : ResourceType.values()) {
            String typeKey = RESOURCE_TYPE_INDEX_PREFIX + type.name();
            redisTemplate.opsForSet().remove(typeKey, resourceIdStr);
            
            for (ResourceStatus status : ResourceStatus.values()) {
                String typeStatusKey = RESOURCE_TYPE_INDEX_PREFIX + type.name() + ":" + status.name().toLowerCase();
                redisTemplate.opsForSet().remove(typeStatusKey, resourceIdStr);
            }
        }
        
        for (ResourceStatus status : ResourceStatus.values()) {
            String statusKey = RESOURCE_STATUS_INDEX_PREFIX + status.name();
            redisTemplate.opsForSet().remove(statusKey, resourceIdStr);
        }
        
        // 从全局空闲资源集合中移除
        redisTemplate.opsForSet().remove(IDLE_RESOURCES_KEY, resourceIdStr);
    }
}
