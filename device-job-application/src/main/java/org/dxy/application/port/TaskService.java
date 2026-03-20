package org.dxy.application.port;

import java.util.Map;

public interface TaskService {
    long count();

    Map<String, Long> countByStatus();

    void clearAll();
}
