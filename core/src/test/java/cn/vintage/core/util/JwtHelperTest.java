package cn.vintage.core.util;

import cn.vintage.core.model.UserToken;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtHelperTest {
    private final JwtHelper jwt = new JwtHelper();

    @Test
    void createdTokenRoundTripsClaims() {
        String token = jwt.createToken(7L, "buyer", 0, 60);
        assertNotNull(token);
        UserToken claims = jwt.verifyTokenAndGetClaims(token);
        assertNotNull(claims);
        assertEquals(Long.valueOf(7L), claims.getUserId());
        assertEquals("buyer", claims.getUserName());
        assertEquals(Integer.valueOf(0), claims.getUserLevel());
        assertNotNull(claims.getExpireTime());
    }

    @Test
    void adminLevelSurvivesRoundTrip() {
        var claims = jwt.verifyTokenAndGetClaims(jwt.createToken(1L, "admin", 1, 60));
        assertEquals(Integer.valueOf(1), claims.getUserLevel());
    }

    @Test
    void tamperedAndGarbageTokensAreRejected() {
        assertNull(jwt.verifyTokenAndGetClaims("not-a-jwt"));
        String token = jwt.createToken(7L, "buyer", 0, 60);
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertNull(jwt.verifyTokenAndGetClaims(tampered));
    }

    @Test
    void expiredTokenIsRejected() {
        String token = jwt.createToken(7L, "buyer", 0, -10);
        assertNull(jwt.verifyTokenAndGetClaims(token));
    }

    @Test
    void nullAndEmptyTokensReturnNull() {
        assertNull(jwt.verifyTokenAndGetClaims(null));
        assertNull(jwt.verifyTokenAndGetClaims(""));
    }

    @Test
    void getAfterDateAppliesEveryNonZeroField() {
        java.util.Date base = new java.util.Date(0L);
        java.util.Date shifted = jwt.getAfterDate(base, 1, 2, 3, 4, 5, 6);
        var cal = new java.util.GregorianCalendar();
        cal.setTime(base);
        cal.add(java.util.Calendar.YEAR, 1);
        cal.add(java.util.Calendar.MONTH, 2);
        cal.add(java.util.Calendar.DATE, 3);
        cal.add(java.util.Calendar.HOUR_OF_DAY, 4);
        cal.add(java.util.Calendar.MINUTE, 5);
        cal.add(java.util.Calendar.SECOND, 6);
        assertEquals(cal.getTime(), shifted);

        var now = jwt.getAfterDate(null, 0, 0, 0, 0, 0, 0);
        assertNotNull(now);
        assertTrue(Math.abs(System.currentTimeMillis() - now.getTime()) < 5000);
    }
}
