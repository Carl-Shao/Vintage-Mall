package cn.vintage.core.jpa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.Table;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.jpa.repository.support.JpaEntityInformation;

import java.time.LocalDateTime;

import static cn.vintage.core.model.Constants.IDNOTEXIST;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SelectiveUpdateJpaRepositoryImplTest {

    @Table(name = "sample_entity")
    static class SampleEntity {
        private Long id;
        private String name;
        private LocalDateTime beginTime;
        private Integer count;

        public Long getId() { return id; }
        public void setId(Object id) { this.id = (Long) id; }
        public String getName() { return name; }
        public LocalDateTime getBeginTime() { return beginTime; }
        public Integer getCount() { return count; }
    }

    static class BrokenEntity {
        private Long id;
        private String name;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
    }

    @Test
    void savePersistsNewEntity() {
        @SuppressWarnings("unchecked")
        JpaEntityInformation<SampleEntity, ?> info = mock(JpaEntityInformation.class);
        var em = mock(EntityManager.class);
        when(em.getDelegate()).thenReturn(mock(EntityManager.class));
        var entity = new SampleEntity();
        when(info.isNew(entity)).thenReturn(true);

        var repo = new SelectiveUpdateJpaRepositoryImpl<>(info, em);
        assertSame(entity, repo.save(entity));
        verify(em).persist(entity);
        verify(em, never()).createNativeQuery(anyString());
    }

    @Test
    void saveBuildsSelectiveUpdateSqlForExistingEntity() {
        @SuppressWarnings("unchecked")
        JpaEntityInformation<SampleEntity, ?> info = mock(JpaEntityInformation.class);
        var em = mock(EntityManager.class);
        when(em.getDelegate()).thenReturn(mock(EntityManager.class));
        var query = mock(Query.class);
        when(em.createNativeQuery(anyString())).thenReturn(query);
        when(query.executeUpdate()).thenReturn(1);

        var entity = new SampleEntity();
        entity.id = 5L;
        entity.name = "abc";
        entity.beginTime = LocalDateTime.of(2026, 1, 2, 3, 4);
        entity.count = 7;
        when(info.isNew(entity)).thenReturn(false);

        var repo = new SelectiveUpdateJpaRepositoryImpl<>(info, em);
        assertSame(entity, repo.save(entity));

        var sql = ArgumentCaptor.forClass(String.class);
        verify(em).createNativeQuery(sql.capture());
        String value = sql.getValue();
        assertTrue(value.startsWith("update sample_entity set "), value);
        assertTrue(value.contains("name = 'abc'"), value);
        assertTrue(value.contains("begin_time = '2026-01-02T03:04'"), value);
        assertTrue(value.contains("count = 7"), value);
        assertTrue(value.endsWith("where id = 5;"), value);
        assertFalse(value.contains("id = 5,"), value);
        verify(query).executeUpdate();
    }

    @Test
    void saveSetsIdNotExistWhenUpdateAffectsNoRows() {
        @SuppressWarnings("unchecked")
        JpaEntityInformation<SampleEntity, ?> info = mock(JpaEntityInformation.class);
        var em = mock(EntityManager.class);
        when(em.getDelegate()).thenReturn(mock(EntityManager.class));
        var query = mock(Query.class);
        when(em.createNativeQuery(anyString())).thenReturn(query);
        when(query.executeUpdate()).thenReturn(0);

        var entity = new SampleEntity();
        entity.id = 5L;
        entity.name = "abc";
        when(info.isNew(entity)).thenReturn(false);

        var repo = new SelectiveUpdateJpaRepositoryImpl<>(info, em);
        repo.save(entity);

        assertEquals(IDNOTEXIST, entity.id);
    }

    @Test
    void saveFailsWhenSetIdSignatureDoesNotMatchLong() {
        @SuppressWarnings("unchecked")
        JpaEntityInformation<BrokenEntity, ?> info = mock(JpaEntityInformation.class);
        var em = mock(EntityManager.class);
        when(em.getDelegate()).thenReturn(mock(EntityManager.class));
        var query = mock(Query.class);
        when(em.createNativeQuery(anyString())).thenReturn(query);
        when(query.executeUpdate()).thenReturn(0);

        var entity = new BrokenEntity();
        entity.id = 5L;
        entity.name = "abc";
        when(info.isNew(entity)).thenReturn(false);

        var repo = new SelectiveUpdateJpaRepositoryImpl<>(info, em);
        assertThrows(RuntimeException.class, () -> repo.save(entity));
    }
}
