package org.dxy.infrastructure.dao.service;

import org.dxy.api.po.DiscPo;

import java.util.List;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/4/7 21:13
 */
public interface DiscService {

    List<DiscPo> findAvailableDiscIds();
}
