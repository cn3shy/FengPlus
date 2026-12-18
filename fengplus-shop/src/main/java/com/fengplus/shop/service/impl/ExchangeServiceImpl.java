package com.fengplus.shop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.shop.entity.ExchangeOrder;
import com.fengplus.shop.entity.Goods;
import com.fengplus.shop.entity.MailDelivery;
import com.fengplus.shop.mapper.ExchangeOrderMapper;
import com.fengplus.shop.mapper.GoodsMapper;
import com.fengplus.shop.service.ExchangeService;
import com.fengplus.shop.service.MailDeliveryService;
import com.fengplus.system.entity.User;
import com.fengplus.system.mapper.UserMapper;
import com.fengplus.task.service.PointsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ExchangeServiceImpl implements ExchangeService {

    private static final Set<String> ORDER_STATUSES = Set.of("PENDING", "DELIVERED", "CANCELLED");
    private static final DateTimeFormatter ORDER_NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final GoodsMapper goodsMapper;
    private final ExchangeOrderMapper orderMapper;
    private final PointsService pointsService;
    private final UserMapper userMapper;
    private final MailDeliveryService mailDeliveryService;

    public ExchangeServiceImpl(GoodsMapper goodsMapper, ExchangeOrderMapper orderMapper,
                               PointsService pointsService, UserMapper userMapper,
                               MailDeliveryService mailDeliveryService) {
        this.goodsMapper = goodsMapper;
        this.orderMapper = orderMapper;
        this.pointsService = pointsService;
        this.userMapper = userMapper;
        this.mailDeliveryService = mailDeliveryService;
    }

    @Override
    @Transactional
    public Map<String, Object> createOrder(Long userId, Long goodsId, String remark) {
        Goods goods = goodsMapper.selectByIdForUpdate(goodsId);
        if (goods == null) {
            throw BusinessException.notFound("商品不存在");
        }
        if (!"ON_SHELF".equals(goods.getStatus())) {
            throw BusinessException.badRequest("商品已下架");
        }
        int stock = goods.getStock() == null ? -1 : goods.getStock();
        if (stock != -1 && stock <= 0) {
            throw BusinessException.conflict("商品库存不足");
        }
        int price = goods.getPrice() == null ? 0 : goods.getPrice();
        if (price <= 0) {
            throw BusinessException.badRequest("商品兑换价格不正确");
        }
        LocalDateTime now = LocalDateTime.now();
        ExchangeOrder order = new ExchangeOrder();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setGoodsId(goodsId);
        order.setPointsCost(price);
        order.setOriginalPointsCost(price);
        order.setSource("EXCHANGE");
        order.setStatus("PENDING");
        order.setRemark(remark == null ? "" : truncate(remark.trim(), 255));
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        orderMapper.insert(order);

        pointsService.change(userId, -price, "EXCHANGE", order.getId(),
                "兑换商品：" + goods.getName());

        if (stock != -1) {
            goods.setStock(stock - 1);
            goods.setUpdatedAt(now);
            goodsMapper.updateById(goods);
        }
        User user = userMapper.selectById(userId);
        mailDeliveryService.notifyOrderCreated(order, goods, user);
        return toOrderMap(order, goods);
    }

    @Override
    public Map<String, Object> listMyOrders(Long userId, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        List<Map<String, Object>> rows = orderMapper.selectUserOrders(userId, offset, safeSize);
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            items.add(normalizeOrderRow(row));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("total", orderMapper.countUserOrders(userId));
        result.put("page", safePage);
        result.put("size", safeSize);
        return result;
    }

    @Override
    public Map<String, Object> listAdminOrders(String status, String keyword, int page, int size) {
        String safeStatus = status == null ? "" : status.trim();
        if (!safeStatus.isEmpty() && !ORDER_STATUSES.contains(safeStatus)) {
            throw BusinessException.badRequest("订单状态不正确");
        }
        String safeKeyword = keyword == null ? "" : keyword.trim();
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;
        List<Map<String, Object>> rows = orderMapper.selectAdminOrders(
                safeStatus, safeKeyword, offset, safeSize);
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = normalizeOrderRow(row);
            item.put("userId", toLong(row.get("userId")));
            item.put("username", row.get("username"));
            item.put("nickname", row.get("nickname"));
            items.add(item);
        }
        List<Long> orderIds = items.stream()
                .map(item -> toLong(item.get("id")))
                .filter(id -> id != null)
                .toList();
        Map<Long, Map<String, Object>> mailData = mailDeliveryService.latestByOrders(orderIds);
        for (Map<String, Object> item : items) {
            Map<String, Object> latest = mailData.get(toLong(item.get("id")));
            if (latest != null) {
                item.putAll(latest);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("total", orderMapper.countAdminOrders(safeStatus, safeKeyword));
        result.put("page", safePage);
        result.put("size", safeSize);
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> deliver(Long orderId) {
        ExchangeOrder order = orderMapper.selectByIdForUpdate(orderId);
        if (order == null) {
            throw BusinessException.notFound("兑换订单不存在");
        }
        if (!"PENDING".equals(order.getStatus())) {
            throw BusinessException.conflict("仅待发放的订单可以标记已发放");
        }
        Goods goods = goodsMapper.selectById(order.getGoodsId());
        order.setStatus("DELIVERED");
        order.setUpdatedAt(LocalDateTime.now());
        orderMapper.updateById(order);
        return toOrderMap(order, goods);
    }

    @Override
    @Transactional
    public Map<String, Object> cancel(Long orderId) {
        ExchangeOrder order = requireOrder(orderId);
        if (!"PENDING".equals(order.getStatus())) {
            throw BusinessException.conflict("仅待发放的订单可以作废");
        }
        return changeStatus(order, "CANCELLED");
    }

    @Override
    @Transactional
    public Map<String, Object> updateStatus(Long orderId, String status) {
        String target = status == null ? "" : status.trim();
        if (!ORDER_STATUSES.contains(target)) {
            throw BusinessException.badRequest("订单状态不正确");
        }
        ExchangeOrder order = requireOrder(orderId);
        if (target.equals(order.getStatus())) {
            return toOrderMap(order, goodsMapper.selectById(order.getGoodsId()));
        }
        String current = order.getStatus();
        boolean pendingToDelivered = "PENDING".equals(current) && "DELIVERED".equals(target);
        boolean pendingToCancelled = "PENDING".equals(current) && "CANCELLED".equals(target);
        if (!pendingToDelivered && !pendingToCancelled) {
            throw BusinessException.conflict("仅待发放的订单可以变更状态");
        }
        return changeStatus(order, target);
    }

    @Override
    @Transactional
    public Map<String, Object> resendMail(Long orderId) {
        ExchangeOrder order = orderMapper.selectByIdForUpdate(orderId);
        if (order == null) {
            throw BusinessException.notFound("兑换订单不存在");
        }
        Map<Long, Map<String, Object>> latest = mailDeliveryService.latestByOrders(List.of(orderId));
        Map<String, Object> mail = latest.get(orderId);
        if (mail != null && Set.of("PENDING", "SENDING").contains(mail.get("mailStatus"))) {
            throw BusinessException.conflict("邮件正在发送，请稍后刷新");
        }
        Goods goods = goodsMapper.selectById(order.getGoodsId());
        User user = userMapper.selectById(order.getUserId());
        MailDelivery delivery = mailDeliveryService.enqueueResend(
                order, goods, user, AuthContext.requireUserId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("mailId", delivery.getId());
        result.put("mailStatus", delivery.getStatus());
        return result;
    }

    private Map<String, Object> changeStatus(ExchangeOrder order, String target) {
        String current = order.getStatus();
        boolean wasCancelled = "CANCELLED".equals(current);
        boolean becomesCancelled = "CANCELLED".equals(target);
        LocalDateTime now = LocalDateTime.now();
        Goods goods = null;
        if (becomesCancelled && !wasCancelled) {
            goods = goodsMapper.selectByIdForUpdate(order.getGoodsId());
            int cost = order.getPointsCost() == null ? 0 : order.getPointsCost();
            if (cost > 0) {
                pointsService.change(order.getUserId(), cost, "EXCHANGE_REFUND", order.getId(),
                        "作废订单退款：" + order.getOrderNo());
            }
            if (goods != null && goods.getStock() != null && goods.getStock() != -1) {
                goods.setStock(goods.getStock() + 1);
                goods.setUpdatedAt(now);
                goodsMapper.updateById(goods);
            }
        } else if (wasCancelled && !becomesCancelled) {
            goods = goodsMapper.selectByIdForUpdate(order.getGoodsId());
            if (goods != null && goods.getStock() != null && goods.getStock() != -1) {
                if (goods.getStock() <= 0) {
                    throw BusinessException.conflict("商品库存不足，无法恢复订单");
                }
                goods.setStock(goods.getStock() - 1);
                goods.setUpdatedAt(now);
                goodsMapper.updateById(goods);
            }
            int cost = order.getPointsCost() == null ? 0 : order.getPointsCost();
            if (cost > 0) {
                pointsService.change(order.getUserId(), -cost, "EXCHANGE", order.getId(),
                        "恢复订单扣款：" + order.getOrderNo());
            }
        }
        order.setStatus(target);
        order.setUpdatedAt(now);
        orderMapper.updateById(order);
        if (goods == null) {
            goods = goodsMapper.selectById(order.getGoodsId());
        }
        return toOrderMap(order, goods);
    }

    private ExchangeOrder requireOrder(Long orderId) {
        ExchangeOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw BusinessException.notFound("兑换订单不存在");
        }
        return order;
    }

    private String generateOrderNo() {
        for (int i = 0; i < 5; i++) {
            String candidate = LocalDateTime.now().format(ORDER_NO_TIME)
                    + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
            Long count = orderMapper.selectCount(new QueryWrapper<ExchangeOrder>()
                    .eq("order_no", candidate));
            if (count == null || count == 0) {
                return candidate;
            }
        }
        throw new IllegalStateException("生成订单编号失败");
    }

    private Map<String, Object> toOrderMap(ExchangeOrder order, Goods goods) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", order.getId());
        item.put("orderNo", order.getOrderNo());
        item.put("goodsId", order.getGoodsId());
        item.put("goodsName", goods == null ? "" : goods.getName());
        item.put("goodsImageUrl", goods == null ? "" : goods.getImageUrl());
        item.put("pointsCost", order.getPointsCost());
        item.put("originalPointsCost", order.getOriginalPointsCost() == null
                ? order.getPointsCost() : order.getOriginalPointsCost());
        item.put("source", order.getSource() == null ? "EXCHANGE" : order.getSource());
        item.put("status", order.getStatus());
        item.put("remark", order.getRemark());
        item.put("createdAt", order.getCreatedAt() == null ? null : order.getCreatedAt().toString());
        return item;
    }

    private Map<String, Object> normalizeOrderRow(Map<String, Object> row) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", toLong(row.get("id")));
        item.put("orderNo", row.get("orderNo"));
        item.put("goodsId", row.get("goodsId") == null ? null : toLong(row.get("goodsId")));
        item.put("goodsName", row.get("goodsName"));
        item.put("goodsImageUrl", row.get("goodsImageUrl"));
        item.put("pointsCost", toInt(row.get("pointsCost")));
        item.put("originalPointsCost", toInt(row.get("originalPointsCost")));
        item.put("source", row.get("source") == null ? "EXCHANGE" : row.get("source"));
        item.put("status", row.get("status"));
        item.put("remark", row.get("remark"));
        item.put("createdAt", row.get("createdAt"));
        return item;
    }

    private static long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static int toInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
