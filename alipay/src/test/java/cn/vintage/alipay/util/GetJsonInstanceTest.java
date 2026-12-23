package cn.vintage.alipay.util;

import cn.vintage.alipay.model.vo.PayVo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GetJsonInstanceTest {

    @Test
    void utilityClassCanBeInstantiated() {
        assertNotNull(new GetJsonInstance());
    }

    @Test
    void parsesValidJsonAndReturnsNullOnInvalid() {
        var vo = (PayVo) GetJsonInstance.getInstance("{\"out_trade_no\":\"OT1\",\"total_amount\":12}", PayVo.class);
        assertEquals("OT1", vo.getOutTradeNo());
        assertEquals(12, vo.getTotalAmount().intValue());
        assertNull(GetJsonInstance.getInstance("{bad", PayVo.class));
    }
}
