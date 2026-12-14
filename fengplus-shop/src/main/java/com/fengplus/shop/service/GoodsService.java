package com.fengplus.shop.service;

import java.util.List;
import java.util.Map;

public interface GoodsService {

    List<Map<String, Object>> listOnShelf();

    List<Map<String, Object>> listAll();

    Map<String, Object> create(Map<String, Object> data);

    Map<String, Object> update(Long id, Map<String, Object> data);
}
