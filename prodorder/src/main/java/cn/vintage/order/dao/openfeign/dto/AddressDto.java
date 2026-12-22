package cn.vintage.order.dao.openfeign.dto;

public record AddressDto(Long id, Long regionId, String regionName, String addressDetail, String consignee, String mobile) {}
