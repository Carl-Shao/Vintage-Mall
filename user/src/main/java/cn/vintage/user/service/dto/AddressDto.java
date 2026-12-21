package cn.vintage.user.service.dto;

import cn.vintage.user.dao.bo.Address;

public record AddressDto(
        Long id,
        Long regionId,
        String regionName,
        String addressDetail,
        String consignee,
        String mobile,
        boolean isDefault) {
    public static AddressDto from(Address bo) {
        return new AddressDto(bo.getId(), bo.getRegionId(), bo.getRegionName(), bo.getAddressDetail(),
                bo.getConsignee(), bo.getMobile(), bo.isDefaultAddress());
    }
}
