package cn.vintage.region.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.RedisUtil;
import cn.vintage.region.RegionTestApplication;
import cn.vintage.region.dao.bo.Region;
import cn.vintage.region.mapper.RegionPoMapper;
import cn.vintage.region.mapper.po.RegionPo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(classes = RegionTestApplication.class)
@ActiveProfiles("test")
@Transactional
class RegionDaoIntegrationTest {

    @Autowired
    private RegionPoMapper mapper;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Autowired
    private RegionDao dao;

    @MockBean
    private RedisUtil redis;

    private final UserDto admin = new UserDto(1L, "admin", 1);

    @BeforeEach
    void seed() {
        // 自定义 SelectiveUpdateJpaRepository.save 对已有 id 走选择性 UPDATE，不能用于种子插入，改用 JdbcTemplate
        jdbc.update("delete from region_region");
        jdbc.update("insert into region_region(id,pid,level,status,name) values(0,-1,0,0,'root')");
        jdbc.update("insert into region_region(id,pid,level,status,name) values(10,0,1,0,'r1')");
        jdbc.update("insert into region_region(id,pid,level,status,name) values(20,0,1,1,'r2')");
        jdbc.update("insert into region_region(id,pid,level,status,name) values(30,10,2,0,'r3')");
    }

    @Test
    void findByIdLoadsFromDatabaseOnCacheMissAndThrowsForMissing() {
        when(redis.hasKey(anyString())).thenReturn(false);

        var root = dao.findById(0L);
        assertEquals(Long.valueOf(0L), root.getId());
        assertEquals(Byte.valueOf((byte) 0), root.getLevel());
        verify(redis).set(eq("R0"), any(), eq(3600L));

        var ex = assertThrows(BusinessException.class, () -> dao.findById(999L));
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, ex.getErrno());
        assertNull(dao.findById(null));
    }

    @Test
    void retrieveSubRegionsPagesByPid() {
        when(redis.hasKey(anyString())).thenReturn(false);
        var subs = dao.retrieveSubRegionsById(0L, 1, 10);
        assertEquals(2, subs.size());
        var firstPage = dao.retrieveSubRegionsById(0L, 1, 1);
        assertEquals(1, firstPage.size());
        assertTrue(dao.retrieveSubRegionsById(999L, 1, 10).isEmpty());
    }

    @Test
    void insertAssignsIdAndSaveByIdUpdatesStatus() {
        when(redis.hasKey(anyString())).thenReturn(false);
        var bo = new Region("新地区", "新区", "主校区/新地区", "XinQu", 1.0, 2.0,
                "350000", "361000", "0592", Region.VALID);
        bo.setPid(0L);
        dao.insert(bo, admin);
        assertNotNull(bo.getId());

        bo.setStatus(Region.SUSPENDED);
        assertEquals("R" + bo.getId(), dao.saveById(bo, admin));
        // saveById 走原生选择性更新，同一事务内 JPA 一级缓存仍是旧状态，故直接查库断言
        assertEquals(1, jdbc.queryForObject("select status from region_region where id=?", Integer.class, bo.getId()).intValue());
    }

    @Test
    void retrieveParentsWalksUpToSyntheticRoot() {
        when(redis.hasKey(anyString())).thenReturn(false);
        var parents = dao.retrieveParentsRegionsById(10L);
        assertNotNull(parents);
        assertEquals(Long.valueOf(0L), parents.get(parents.size() - 1).getId());
    }

    @Test
    void findByIdUsesCacheWhenPresent() {
        var cached = new Region();
        cached.setId(0L);
        when(redis.hasKey("R0")).thenReturn(true);
        when(redis.get("R0")).thenReturn(cached);
        assertSame(cached, dao.findById(0L));
    }
}
