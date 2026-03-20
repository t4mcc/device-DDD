package org.dxy.application.port;

import java.util.Map;

public interface ResourceService {
    long count();

    Map<String, Long> countByStatus();

    Map<String, Long> countByType();

    void clearAll();
}
