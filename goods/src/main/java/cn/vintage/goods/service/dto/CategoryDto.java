package cn.vintage.goods.service.dto;

import java.util.List;

public record CategoryDto(Long id, String name, Long pid, int sortOrder, List<CategoryDto> children) {}
