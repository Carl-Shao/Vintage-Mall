package cn.vintage.order.dao.openfeign;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.core.model.ReturnNo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReplyTest {

    @Test
    void returnsDataForOkAndCreated() {
        assertEquals("data", Reply.check(new InternalReturnObject<>("data")));

        var created = new InternalReturnObject<>(ReturnNo.CREATED.getErrNo(), "created", "new");
        assertEquals("new", Reply.check(created));
    }

    @Test
    void rejectsNullReplyOrMissingErrno() {
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR,
                assertThrows(BusinessException.class, () -> Reply.check(null)).getErrno());

        var missingErrno = new InternalReturnObject<>();
        missingErrno.setErrno(null);
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR,
                assertThrows(BusinessException.class, () -> Reply.check(missingErrno)).getErrno());
    }

    @Test
    void mapsKnownAndUnknownErrorCodes() {
        var known = new InternalReturnObject<>(ReturnNo.FIELD_NOTVALID.getErrNo(), "bad field", null);
        var ex = assertThrows(BusinessException.class, () -> Reply.check(known));
        assertEquals(ReturnNo.FIELD_NOTVALID, ex.getErrno());
        assertEquals("bad field", ex.getMessage());

        var unknown = new InternalReturnObject<>(888888, "mystery", null);
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR,
                assertThrows(BusinessException.class, () -> Reply.check(unknown)).getErrno());
    }
}
