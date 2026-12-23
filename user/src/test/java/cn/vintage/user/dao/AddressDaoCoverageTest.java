package cn.vintage.user.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.user.dao.openfeign.RegionDao;
import cn.vintage.user.mapper.jpa.AddressPoMapper;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AddressDaoCoverageTest {
    private final AddressPoMapper mapper = mock(AddressPoMapper.class);
    private final UserDao users = mock(UserDao.class);
    private final RegionDao regions = mock(RegionDao.class);
    private final AddressDao dao = new AddressDao(mapper, users, regions);

    @Test
    void lockOwnerDelegatesToUserRowLock() {
        dao.lockOwner(7L);
        verify(users).findForUpdate(7L);
    }

    @Test
    void findByIdMissingAddressThrowsNotExist() {
        when(mapper.findByIdAndDeletedFalse(99L)).thenReturn(Optional.empty());

        var ex = assertThrows(BusinessException.class, () -> dao.findById(99L));

        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, ex.getErrno());
    }
}
