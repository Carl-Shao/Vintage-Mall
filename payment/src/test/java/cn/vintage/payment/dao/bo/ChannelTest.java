package cn.vintage.payment.dao.bo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChannelTest {

    @Test
    void allowStatusPermitsEveryStatus() {
        var channel = new Channel();
        assertTrue(channel.allowStatus(Channel.VALID));
        assertTrue(channel.allowStatus(Channel.INVALID));
        assertTrue(channel.allowStatus(null));
    }
}
