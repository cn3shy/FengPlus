package com.fengplus.shop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.shop.entity.Goods;
import com.fengplus.shop.mapper.GoodsMapper;
import com.fengplus.shop.service.GoodsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class GoodsServiceImpl implements GoodsService {

    private static final Set<String> STATUSES = Set.of("ON_SHELF", "OFF_SHELF");

    private final GoodsMapper goodsMapper;

    public GoodsServiceImpl(GoodsMapper goodsMapper) {
        this.goodsMapper = goodsMapper;
    }

    @Override
    public List<Map<String, Object>> listOnShelf() {
        List<Goods> goods = goodsMapper.selectList(new QueryWrapper<Goods>()
                .eq("status", "ON_SHELF")
                .orderByAsc("id"));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Goods item : goods) {
            result.add(toGoodsMap(item));
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> listAll() {
        List<Goods> goods = goodsMapper.selectList(new QueryWrapper<Goods>()
                .orderByDesc("id"));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Goods item : goods) {
            result.add(toGoodsMap(item));
        }
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> create(Map<String, Object> data) {
        Goods goods = new Goods();
        LocalDateTime now = LocalDateTime.now();
        applyGoodsData(goods, data);
        goods.setCreatedAt(now);
        goods.setUpdatedAt(now);
        goodsMapper.insert(goods);
        return toGoodsMap(goods);
    }

    @Override
    @Transactional
    public Map<String, Object> update(Long id, Map<String, Object> data) {
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) {
            throw BusinessException.notFound("商品不存在");
        }
        applyGoodsData(goods, data);
        goods.setUpdatedAt(LocalDateTime.now());
        goodsMapper.updateById(goods);
        return toGoodsMap(goods);
    }

    private void applyGoodsData(Goods goods, Map<String, Object> data) {
        String name = trimToNull(data.get("name"));
        if (name == null) {
            throw BusinessException.badRequest("商品名称不能为空");
        }
        if (name.length() > 64) {
            throw BusinessException.badRequest("商品名称不能超过 64 个字符");
        }
        String description = trimToEmpty(data.get("description"));
        if (description.length() > 512) {
            throw BusinessException.badRequest("商品说明不能超过 512 个字符");
        }
        String imageUrl = trimToEmpty(data.get("imageUrl"));
        if (imageUrl.length() > 512) {
            throw BusinessException.badRequest("图片地址过长");
        }
        int price = toInt(data.get("price"));
        if (price <= 0) {
            throw BusinessException.badRequest("兑换所需小蜜蜂数量必须大于 0");
        }
        int stock = data.get("stock") == null ? -1 : toInt(data.get("stock"));
        if (stock < -1) {
            throw BusinessException.badRequest("库存不能小于 -1");
        }
        int drawWeight;
        if (data.get("drawWeight") == null) {
            drawWeight = goods.getDrawWeight() == null ? 1 : goods.getDrawWeight();
        } else {
            drawWeight = toInt(data.get("drawWeight"));
        }
        if (drawWeight < 0 || drawWeight > 1000000) {
            throw BusinessException.badRequest("祈愿权重必须在 0 到 1000000 之间");
        }
        String status = trimToNull(data.get("status"));
        if (status == null) {
            status = "ON_SHELF";
        }
        if (!STATUSES.contains(status)) {
            throw BusinessException.badRequest("商品状态不正确");
        }
        goods.setName(name);
        goods.setDescription(description);
        goods.setImageUrl(imageUrl);
        goods.setPrice(price);
        goods.setStock(stock);
        goods.setDrawWeight(drawWeight);
        goods.setStatus(status);
    }

    private Map<String, Object> toGoodsMap(Goods goods) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", goods.getId());
        item.put("name", goods.getName());
        item.put("description", goods.getDescription());
        item.put("imageUrl", goods.getImageUrl());
        item.put("price", goods.getPrice());
        item.put("stock", goods.getStock());
        item.put("drawWeight", goods.getDrawWeight());
        item.put("status", goods.getStatus());
        item.put("createdAt", goods.getCreatedAt() == null ? null : goods.getCreatedAt().toString());
        item.put("updatedAt", goods.getUpdatedAt() == null ? null : goods.getUpdatedAt().toString());
        return item;
    }

    private static String trimToNull(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private static String trimToEmpty(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static int toInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }
}
