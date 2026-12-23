package cn.vintage.core.util;

import cn.vintage.core.model.dto.PageDto;
import com.github.pagehelper.PageInfo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommonMoreTest {
    public static class Source {
        private String name;
        private Integer age;
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Integer getAge() { return age; }
        public void setAge(Integer age) { this.age = age; }
    }

    public static class Target {
        private String name;
        private Integer score;
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Integer getScore() { return score; }
        public void setScore(Integer score) { this.score = score; }
    }

    public static class NoDefaultCtor {
        private final String v;
        public NoDefaultCtor(String v) { this.v = v; }
    }

    @Test
    void genSeqNumClampsPlatformAndHasFixedShape() {
        String low = Common.genSeqNum(0);
        String high = Common.genSeqNum(100);
        assertEquals(15 + 2 + 1, low.length());
        assertEquals('A', low.charAt(low.length() - 1));
        assertEquals('9', high.charAt(high.length() - 1));
        assertEquals(18, Common.genSeqNum(5).length());
    }

    @Test
    void createListObjAndPageObjAndNullPage() {
        var src = new Source();
        src.setName("n");
        src.setAge(3);
        var list = Common.createListObj(List.of(src), Target.class);
        assertEquals(1, list.size());
        assertEquals("n", list.get(0).getName());
        assertNull(list.get(0).getScore());

        assertNull(Common.createPageObj(null, Target.class));
        var page = new PageInfo<>(List.of(src));
        page.setPageNum(2);
        page.setPageSize(5);
        PageDto<Target> dto = Common.createPageObj(page, Target.class);
        assertEquals(2, dto.getPage());
        assertEquals(5, dto.getPageSize());
        assertEquals("n", dto.getList().get(0).getName());
    }

    @Test
    void cloneObjHandlesMissingDefaultCtorAndUncopyableProperties() {
        var src = new Source();
        src.setName("x");
        // cloneObj 在构造失败后仍调用 copyObj(source, null)，抛出 NullPointerException（现状）
        assertThrows(NullPointerException.class, () -> Common.cloneObj(src, NoDefaultCtor.class));
        var target = new Target();
        Common.copyObj(src, target);
        assertEquals("x", target.getName());
        assertNull(target.getScore());

        // source getter throwing is swallowed
        Object broken = new Object() {
            public String getName() { throw new RuntimeException("boom"); }
        };
        var t2 = new Target();
        Common.copyObj(broken, t2);
        assertNull(t2.getName());
    }

    static class ThrowingSetterTarget {
        private String name;

        public String getName() { return name; }

        public void setName(String name) { throw new IllegalStateException("readonly"); }
    }

    @Test
    void putUserAndGmtFieldsTolerateMissingOrThrowingSetters() {
        var user = new cn.vintage.core.model.dto.UserDto(3L, "actor", 1);
        Common.putUserFields(new Object(), "creator", user);
        Common.putUserFields(new Object(), "creator", null);

        Object throwing = new Object() {
            public void setCreatorId(Long id) { throw new RuntimeException("id"); }
            public void setCreatorName(String name) { throw new RuntimeException("name"); }
        };
        assertDoesNotThrow(() -> Common.putUserFields(throwing, "creator", user));

        Common.putGmtFields(new Object(), "create");
        Object throwingDate = new Object() {
            public void setGmtCreate(LocalDateTime time) { throw new RuntimeException("date"); }
        };
        assertDoesNotThrow(() -> Common.putGmtFields(throwingDate, "create"));
    }

    @Test
    void copyObjSwallowsTargetSetterException() {
        var src = new Source();
        src.setName("x");
        var target = new ThrowingSetterTarget();
        assertDoesNotThrow(() -> Common.copyObj(src, target));
        assertNull(target.getName());
    }
}
