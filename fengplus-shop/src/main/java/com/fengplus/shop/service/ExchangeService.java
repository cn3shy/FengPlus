package com.fengplus.shop.service;

import java.util.Map;

public interface ExchangeService {

    Map<String, Object> createOrder(Long userId, Long goodsId, String remark);

    Map<String, Object> listMyOrders(Long userId, int page, int size);

    Map<String, Object> listAdminOrders(String status, String keyword, int page, int size);

    Map<String, Object> deliver(Long orderId);

    Map<String, Object> cancel(Long orderId);

    Map<String, Object> updateStatus(Long orderId, String status);

    Map<String, Object> resendMail(Long orderId);
}
