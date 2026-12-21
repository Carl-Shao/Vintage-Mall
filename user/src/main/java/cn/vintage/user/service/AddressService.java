package cn.vintage.user.service;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.controller.vo.AddressVo;
import cn.vintage.user.service.dto.AddressDto;
import java.util.List;

public interface AddressService {
    List<AddressDto> list(Long userId);

    AddressDto findOwned(Long userId, Long addressId);

    AddressDto create(UserDto user, AddressVo vo);

    void update(UserDto user, Long addressId, AddressVo vo);

    void setDefault(UserDto user, Long addressId);

    void delete(UserDto user, Long addressId);
}
