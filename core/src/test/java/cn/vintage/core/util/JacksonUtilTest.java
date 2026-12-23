package cn.vintage.core.util;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JacksonUtilTest {

    private static final String BODY = "{\"name\":\"a\",\"num\":12,\"flag\":true,\"list\":[\"x\",\"y\"],"
            + "\"nums\":[1,2],\"obj\":{\"name\":\"inner\"},\"nested\":{\"k\":[{\"name\":\"n1\"}]}}";

    public static class Sample {
        private String name;
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
    }

    @Test
    void parseScalarsAndLists() {
        assertEquals("a", JacksonUtil.parseString(BODY, "name"));
        assertEquals(12, JacksonUtil.parseInteger(BODY, "num"));
        assertTrue(JacksonUtil.parseBoolean(BODY, "flag"));
        assertEquals((short) 12, JacksonUtil.parseShort(BODY, "num"));
        assertEquals((byte) 12, JacksonUtil.parseByte(BODY, "num"));
        assertEquals(List.of("x", "y"), JacksonUtil.parseStringList(BODY, "list"));
        assertEquals(List.of(1, 2), JacksonUtil.parseIntegerList(BODY, "nums"));
        assertEquals("inner", JacksonUtil.parseObject(BODY, "obj", Sample.class).getName());
    }

    @Test
    void parseMissingAndInvalidJsonReturnNull() {
        assertNull(JacksonUtil.parseString(BODY, "absent"));
        assertNull(JacksonUtil.parseString("{bad", "name"));
        assertNull(JacksonUtil.parseInteger("{bad", "num"));
        assertNull(JacksonUtil.parseStringList("{bad", "list"));
        assertNull(JacksonUtil.parseObjectList("{bad", "name", Sample.class));
        assertNull(JacksonUtil.parseIntegerList("{bad", "nums"));
        assertNull(JacksonUtil.parseBoolean("{bad", "flag"));
        assertNull(JacksonUtil.parseShort("{bad", "num"));
        assertNull(JacksonUtil.parseByte("{bad", "num"));
        assertNull(JacksonUtil.parseObject("{bad", "obj", Sample.class));
        assertNull(JacksonUtil.parseObject(BODY, "absent", Sample.class));
        assertNull(JacksonUtil.parseObjectList("not-json", Sample.class));
        assertNull(JacksonUtil.parseObjectList("{}", "name", Sample.class));
    }

    @Test
    void nodeMapObjectAndJsonConversions() {
        assertNull(JacksonUtil.toNode(null));
        assertNotNull(JacksonUtil.toNode(BODY));
        assertNull(JacksonUtil.toNode("{bad"));
        assertEquals(Map.of("k", "v"), JacksonUtil.toMap("{\"k\":\"v\"}"));
        assertNull(JacksonUtil.toMap("{bad"));
        assertEquals("a", JacksonUtil.toObj("{\"name\":\"a\"}", Sample.class).getName());
        assertNull(JacksonUtil.toObj("{bad", Sample.class));
        String json = JacksonUtil.toJson(Map.of("k", "v"));
        assertEquals("{\"k\":\"v\"}", json);
        assertNull(JacksonUtil.toJson(new Object() { public String getBad() { throw new RuntimeException(); } }));

        // 泛型擦除导致 parseObjectList(body, class) 返回 LinkedHashMap 元素（生产代码现状）
        var list = JacksonUtil.parseObjectList("[{\"name\":\"b\"}]", Sample.class);
        assertEquals(1, list.size());
        assertEquals("b", ((Map<?, ?>) list.get(0)).get("name"));
    }

    @Test
    void subnodeHelpers() {
        assertEquals(List.of("{\"name\":\"n1\"}"), JacksonUtil.parseSubnodeToStringList(BODY, "/nested/k"));
        assertNull(JacksonUtil.parseSubnodeToStringList("{bad", "/nested/k"));
        assertEquals("{\"k\":[{\"name\":\"n1\"}]}", JacksonUtil.parseSubnodeToString(BODY, "/nested"));
        assertNull(JacksonUtil.parseSubnodeToString("{bad", "/nested"));

        assertEquals("inner", JacksonUtil.parseSubnodeToObject(BODY, "/obj", Sample.class).getName());
        assertEquals(Integer.valueOf(12), JacksonUtil.parseSubnodeToObject(BODY, "/num", Integer.class));
        assertNull(JacksonUtil.parseSubnodeToObject("{bad", "/obj", Sample.class));
        // missing node: node.at returns MissingNode (non-null) -> parse fails and returns null
        assertNull(JacksonUtil.parseSubnodeToObject(BODY, "/absent", Sample.class));

        var objs = JacksonUtil.parseSubnodeToObjectList(BODY, "/nested/k", Sample.class);
        assertEquals(1, objs.size());
        assertEquals("n1", objs.get(0).getName());
        assertEquals(List.of(1, 2), JacksonUtil.parseSubnodeToObjectList(BODY, "/nums", Integer.class));
        assertNull(JacksonUtil.parseSubnodeToObjectList("{bad", "/nested/k", Sample.class));
    }
}
