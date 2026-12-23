package cn.vintage.core.model;

import cn.vintage.core.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReturnObjectTest {

    @Test
    void constructorsSetCodeMessageAndData() {
        var ok = new ReturnObject();
        assertEquals(0, ok.getErrno());
        assertEquals("成功", ok.getErrMsg());
        assertNull(ok.getData());

        var data = new ReturnObject("payload");
        assertEquals(0, data.getErrno());
        assertEquals("payload", data.getData());

        var createdWithMessage = new ReturnObject(ReturnNo.CREATED, "d");
        assertEquals(1, createdWithMessage.getErrno());
        assertEquals("d", createdWithMessage.getErrMsg());
        assertNull(createdWithMessage.getData());

        var createdWithData = new ReturnObject(ReturnNo.CREATED, (Object) "d");
        assertEquals(1, createdWithData.getErrno());
        assertEquals("创建成功", createdWithData.getErrMsg());
        assertEquals("d", createdWithData.getData());

        var custom = new ReturnObject(ReturnNo.FIELD_NOTVALID, "bad field");
        assertEquals("bad field", custom.getErrMsg());

        var full = new ReturnObject(ReturnNo.FIELD_NOTVALID, "bad", 42);
        assertEquals(3, full.getErrno());
        assertEquals("bad", full.getErrMsg());
        assertEquals(42, full.getData());
    }

    @Test
    void internalReturnObjectAccessors() {
        var ret = new InternalReturnObject<Integer>(1, "err", 9);
        assertEquals(1, ret.getErrno());
        assertEquals("err", ret.getErrmsg());
        assertEquals(9, ret.getData());

        var dataOnly = new InternalReturnObject<>("x");
        assertEquals(0, dataOnly.getErrno());
        assertEquals("成功", dataOnly.getErrmsg());
        assertEquals("x", dataOnly.getData());

        var empty = new InternalReturnObject<Integer>();
        empty.setErrno(5);
        empty.setErrmsg("m");
        empty.setData(7);
        assertEquals(5, empty.getErrno());
        assertEquals("m", empty.getErrmsg());
        assertEquals(7, empty.getData());

        var two = new InternalReturnObject<Integer>(2, "two");
        assertEquals(2, two.getErrno());
        assertNull(two.getData());
    }

    @Test
    void returnNoLookupsAndBusinessException() {
        assertEquals(ReturnNo.OK, ReturnNo.getByCode(0));
        assertNull(ReturnNo.getByCode(999999));
        assertEquals("%s字段不合法", ReturnNo.FIELD_NOTVALID.getMessage());

        var ex = new BusinessException(ReturnNo.FIELD_NOTVALID, "custom");
        assertEquals(ReturnNo.FIELD_NOTVALID, ex.getErrno());
        assertEquals("custom", ex.getMessage());
        var ex2 = new BusinessException(ReturnNo.PARAMETER_MISSED);
        assertEquals("缺少必要参数", ex2.getMessage());
    }
}
