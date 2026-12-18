package com.fengplus.shop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.shop.entity.ExchangeOrder;
import com.fengplus.shop.entity.GachaConfig;
import com.fengplus.shop.entity.GachaDraw;
import com.fengplus.shop.entity.Goods;
import com.fengplus.shop.mapper.ExchangeOrderMapper;
import com.fengplus.shop.mapper.GachaConfigMapper;
import com.fengplus.shop.mapper.GachaDrawMapper;
import com.fengplus.shop.mapper.GoodsMapper;
import com.fengplus.shop.service.GachaService;
import com.fengplus.shop.service.MailDeliveryService;
import com.fengplus.system.entity.User;
import com.fengplus.system.mapper.UserMapper;
import com.fengplus.task.service.PointsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class GachaServiceImpl implements GachaService {

    private static final long CONFIG_ID = 1L;
    private static final int DEFAULT_DRAW_COST = 2;
    private static final int MAX_DRAW_COST = 1_000_000;
    private static final DateTimeFormatter ORDER_NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final GachaConfigMapper configMapper;
    private final GachaDrawMapper drawMapper;
    private final GoodsMapper goodsMapper;
    private final ExchangeOrderMapper orderMapper;
    private final PointsService pointsService;
    private final UserMapper userMapper;
    private final MailDeliveryService mailDeliveryService;

    public GachaServiceImpl(GachaConfigMapper configMapper, GachaDrawMapper drawMapper,
                            GoodsMapper goodsMapper, ExchangeOrderMapper orderMapper,
                            PointsService pointsService, UserMapper userMapper,
                            MailDeliveryService mailDeliveryService) {
        this.configMapper = configMapper;
        this.drawMapper = drawMapper;
        this.goodsMapper = goodsMapper;
        this.orderMapper = orderMapper;
        this.pointsService = pointsService;
        this.userMapper = userMapper;
        this.mailDeliveryService = mailDeliveryService;
    }

    @Override
    @Transactional
    public Map<String, Object> getPublicInfo() {
        GachaConfig config = requireConfig();
        List<Goods> pool = listEligibleGoods();
        long totalWeight = totalWeight(pool);
        List<Map<String, Object>> prizes = new ArrayList<>();
        for (Goods goods : pool) {
            int weight = safeWeight(goods);
            Map<String, Object> prize = new LinkedHashMap<>();
            prize.put("goodsId", goods.getId());
            prize.put("name", goods.getName());
            prize.put("imageUrl", goods.getImageUrl());
            prize.put("weight", weight);
            prize.put("probability", probabilityPercent(weight, totalWeight));
            prizes.add(prize);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("enabled", isEnabled(config));
        result.put("drawCost", config.getDrawCost());
        result.put("poolCount", prizes.size());
        result.put("prizes", prizes);
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> draw(Long userId, String requestId) {
        String safeRequestId = requireRequestId(requestId);
        GachaDraw existing = findDraw(userId, safeRequestId);
        if (existing != null) {
            return toDrawResult(existing);
        }

        GachaConfig config = requireConfigForUpdate();
        existing = drawMapper.selectByRequestForUpdate(userId, safeRequestId);
        if (existing != null) {
            return toDrawResult(existing);
        }
        if (!isEnabled(config)) {
            throw BusinessException.conflict("小蜜蜂祈愿暂未开放");
        }
        int drawCost = config.getDrawCost() == null ? 0 : config.getDrawCost();
        if (drawCost <= 0 || drawCost > MAX_DRAW_COST) {
            throw BusinessException.conflict("祈愿消耗配置不正确，请联系管理员");
        }

        List<Goods> pool = goodsMapper.selectEligibleGachaForUpdate();
        long totalWeight = totalWeight(pool);
        if (pool.isEmpty() || totalWeight <= 0) {
            throw BusinessException.conflict("当前没有可祈愿的在售商品");
        }

        long cursor = ThreadLocalRandom.current().nextLong(totalWeight);
        Goods selected = null;
        long weightCursor = 0;
        for (Goods goods : pool) {
            weightCursor += safeWeight(goods);
            if (cursor < weightCursor) {
                selected = goods;
                break;
            }
        }
        if (selected == null) {
            throw new IllegalStateException("计算祈愿结果失败");
        }

        int weight = safeWeight(selected);
        BigDecimal probability = probabilityPercent(weight, totalWeight);
        LocalDateTime now = LocalDateTime.now();
        GachaDraw draw = new GachaDraw();
        draw.setUserId(userId);
        draw.setRequestId(safeRequestId);
        draw.setGoodsId(selected.getId());
        draw.setGoodsName(selected.getName());
        draw.setGoodsImageUrl(empty(selected.getImageUrl()));
        draw.setGoodsDescription(empty(selected.getDescription()));
        draw.setOriginalPrice(positivePrice(selected.getPrice()));
        draw.setPointsCost(drawCost);
        draw.setDrawWeight(weight);
        draw.setTotalWeight(totalWeight);
        draw.setProbabilityPercent(probability);
        draw.setCreatedAt(now);
        draw.setUpdatedAt(now);

        int inserted = drawMapper.insertIgnore(draw);
        if (inserted == 0) {
            existing = drawMapper.selectByRequestForUpdate(userId, safeRequestId);
            if (existing == null) {
                throw BusinessException.conflict("祈愿请求正在处理中，请稍后重试");
            }
            return toDrawResult(existing);
        }
        if (draw.getId() == null) {
            throw new IllegalStateException("创建祈愿记录失败");
        }

        pointsService.change(userId, -drawCost, "GACHA", draw.getId(),
                "小蜜蜂祈愿：" + draw.getGoodsName());

        int stock = selected.getStock() == null ? -1 : selected.getStock();
        if (stock != -1) {
            selected.setStock(stock - 1);
            selected.setUpdatedAt(now);
            goodsMapper.updateById(selected);
        }

        ExchangeOrder order = new ExchangeOrder();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setGoodsId(selected.getId());
        order.setPointsCost(drawCost);
        order.setOriginalPointsCost(draw.getOriginalPrice());
        order.setSource("GACHA");
        order.setGachaDrawId(draw.getId());
        order.setStatus("PENDING");
        order.setRemark(truncate("小蜜蜂祈愿获得：" + draw.getGoodsName(), 255));
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        orderMapper.insert(order);

        draw.setOrderId(order.getId());
        draw.setUpdatedAt(now);
        drawMapper.updateById(draw);
        User user = userMapper.selectById(userId);
        mailDeliveryService.notifyOrderCreated(order, selected, user);
        return toDrawResult(draw);
    }

    @Override
    @Transactional
    public Map<String, Object> getAdminConfig() {
        return toConfigResult(requireConfig());
    }

    @Override
    @Transactional
    public Map<String, Object> updateAdminConfig(Long adminId, boolean enabled, int drawCost) {
        if (drawCost < 1 || drawCost > MAX_DRAW_COST) {
            throw BusinessException.badRequest("单次祈愿消耗必须在 1 到 1000000 之间");
        }
        GachaConfig config = requireConfigForUpdate();
        config.setEnabled(enabled ? 1 : 0);
        config.setDrawCost(drawCost);
        config.setUpdatedBy(adminId);
        config.setUpdatedAt(LocalDateTime.now());
        configMapper.updateById(config);
        return toConfigResult(config);
    }

    private GachaConfig requireConfig() {
        GachaConfig config = configMapper.selectById(CONFIG_ID);
        if (config == null) {
            configMapper.insertDefault();
            config = configMapper.selectById(CONFIG_ID);
        }
        if (config == null) {
            throw new IllegalStateException("祈愿配置缺失");
        }
        if (config.getDrawCost() == null) {
            config.setDrawCost(DEFAULT_DRAW_COST);
        }
        return config;
    }

    private GachaConfig requireConfigForUpdate() {
        GachaConfig config = configMapper.selectSingletonForUpdate();
        if (config == null) {
            configMapper.insertDefault();
            config = configMapper.selectSingletonForUpdate();
        }
        if (config == null) {
            throw new IllegalStateException("祈愿配置缺失");
        }
        return config;
    }

    private GachaDraw findDraw(Long userId, String requestId) {
        return drawMapper.selectOne(new QueryWrapper<GachaDraw>()
                .eq("user_id", userId)
                .eq("request_id", requestId));
    }

    private List<Goods> listEligibleGoods() {
        return goodsMapper.selectList(new QueryWrapper<Goods>()
                .eq("status", "ON_SHELF")
                .gt("draw_weight", 0)
                .and(wrapper -> wrapper.eq("stock", -1).or().gt("stock", 0))
                .orderByAsc("id"));
    }

    private Map<String, Object> toConfigResult(GachaConfig config) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("enabled", isEnabled(config));
        result.put("drawCost", config.getDrawCost());
        result.put("poolCount", listEligibleGoods().size());
        result.put("updatedAt", config.getUpdatedAt() == null ? null : config.getUpdatedAt().toString());
        return result;
    }

    private Map<String, Object> toDrawResult(GachaDraw draw) {
        ExchangeOrder order = draw.getOrderId() == null
                ? null : orderMapper.selectByIdForUpdate(draw.getOrderId());
        Map<String, Object> balanceData = pointsService.getBalanceForUpdate(draw.getUserId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("drawId", draw.getId());
        result.put("cost", draw.getPointsCost());
        result.put("goodsId", draw.getGoodsId());
        result.put("goodsName", draw.getGoodsName());
        result.put("goodsImageUrl", draw.getGoodsImageUrl());
        result.put("goodsDescription", draw.getGoodsDescription());
        result.put("orderId", draw.getOrderId());
        result.put("orderNo", order == null ? null : order.getOrderNo());
        result.put("originalPrice", draw.getOriginalPrice());
        result.put("probability", draw.getProbabilityPercent());
        result.put("balance", toInt(balanceData.get("balance")));
        result.put("createdAt", draw.getCreatedAt() == null ? null : draw.getCreatedAt().toString());
        return result;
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

    private static String requireRequestId(String requestId) {
        String value = requestId == null ? "" : requestId.trim();
        if (value.isEmpty()) {
            throw BusinessException.badRequest("祈愿请求标识不能为空");
        }
        if (value.length() > 64) {
            throw BusinessException.badRequest("祈愿请求标识过长");
        }
        return value;
    }

    private static boolean isEnabled(GachaConfig config) {
        return config.getEnabled() != null && config.getEnabled() == 1;
    }

    private static int safeWeight(Goods goods) {
        int weight = goods.getDrawWeight() == null ? 0 : goods.getDrawWeight();
        return Math.max(weight, 0);
    }

    private static long totalWeight(List<Goods> pool) {
        long total = 0;
        for (Goods goods : pool) {
            total += safeWeight(goods);
        }
        return total;
    }

    private static BigDecimal probabilityPercent(int weight, long totalWeight) {
        if (weight <= 0 || totalWeight <= 0) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(weight)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalWeight), 4, RoundingMode.HALF_UP);
    }

    private static int positivePrice(Integer price) {
        return price == null || price < 0 ? 0 : price;
    }

    private static String empty(String value) {
        return value == null ? "" : value;
    }

    private static String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private static int toInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }
}
