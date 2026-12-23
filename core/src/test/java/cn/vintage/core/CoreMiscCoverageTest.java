package cn.vintage.core;

import cn.vintage.core.aop.CommonPointCuts;
import cn.vintage.core.model.BloomFilter;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.bo.OOMallObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CoreMiscCoverageTest {

    static class SampleObject extends OOMallObject {
        Object copy() throws CloneNotSupportedException {
            return clone();
        }
    }

    @Test
    void bloomFilterConstantMapAndConstructor() {
        assertEquals("BF", BloomFilter.PRETECT_FILTERS.get("ProductId"));
        assertNotNull(new BloomFilter());
    }

    @Test
    void returnNoLookupMapIsInitializedButEmptyDueToRawValuesResolution() {
        // 匿名 HashMap 的 values() 解析到 Map.values() 而非枚举 values()，导致该缓存表为空（现状）
        assertNull(ReturnNo.getReturnNoByCode(ReturnNo.FIELD_NOTVALID.getErrNo()));
        assertNull(ReturnNo.getReturnNoByCode(-999999));
    }

    @Test
    void ooMallObjectCloneCopiesFields() throws Exception {
        SampleObject source = new SampleObject();
        source.setId(7L);
        source.setCreatorName("admin");
        SampleObject copy = (SampleObject) source.copy();
        assertNotSame(source, copy);
        assertEquals(7L, copy.getId());
        assertEquals("admin", copy.getCreatorName());
    }

    @Test
    void commonPointcutsCanBeInstantiatedAndInvoked() {
        CommonPointCuts cuts = new CommonPointCuts();
        cuts.controllers();
        cuts.daos();
        cuts.auditAnnotation();
        cuts.requireAdminAnnotation();
    }
}
