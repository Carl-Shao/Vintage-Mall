package cn.vintage.goods.dao.bo;

import java.util.List;
import java.util.Map;

public record ProductDetail(String id, List<String> images, String description, Map<String,Object> extraAttrs) {}
