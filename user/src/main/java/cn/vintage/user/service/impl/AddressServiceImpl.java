package cn.vintage.user.service.impl;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.controller.vo.AddressVo;
import cn.vintage.user.dao.AddressDao;
import cn.vintage.user.dao.bo.Address;
import cn.vintage.user.dao.openfeign.RegionDao;
import cn.vintage.user.service.AddressService;
import cn.vintage.user.service.dto.AddressDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AddressServiceImpl implements AddressService {
    private final AddressDao addressDao;
    private final RegionDao regionDao;

    @Override
    public List<AddressDto> list(Long userId) {
        return addressDao.retrieveByUserId(userId).stream().map(AddressDto::from).toList();
    }

    @Override
    public AddressDto findOwned(Long userId, Long addressId) {
        return AddressDto.from(owned(userId, addressId));
    }

    private Address owned(Long userId, Long addressId) {
        Address address = addressDao.findById(addressId);
        address.checkOwner(userId);
        return address;
    }

    @Override
    @Transactional
    public AddressDto create(UserDto user, AddressVo vo) {
        var region = regionDao.findById(vo.getRegionId());
        addressDao.lockOwner(user.getId());
        Address.checkLimit(addressDao.countByUserId(user.getId()));
        var address = new Address(user, region, vo.getAddressDetail(), vo.getConsignee(), vo.getMobile());
        addressDao.insert(address);
        return AddressDto.from(address);
    }

    @Override
    @Transactional
    public void update(UserDto user, Long addressId, AddressVo vo) {
        addressDao.lockOwner(user.getId());
        Address address = owned(user.getId(), addressId);
        address.update(regionDao.findById(vo.getRegionId()), vo.getAddressDetail(), vo.getConsignee(), vo.getMobile(), user);
    }

    @Override
    @Transactional
    public void setDefault(UserDto user, Long addressId) {
        addressDao.lockOwner(user.getId());
        owned(user.getId(), addressId).setAsDefault(user);
    }

    @Override
    @Transactional
    public void delete(UserDto user, Long addressId) {
        addressDao.lockOwner(user.getId());
        owned(user.getId(), addressId).delete(user);
    }
}
