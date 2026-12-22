package cn.vintage.goods.dao.bo;

import java.time.Instant;

public record Footprint(String id,Long userId,Long productId,Instant viewedAt) {}
