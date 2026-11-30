package org.delcom.ifs25022springbootcashflow.adapter.repository;

import org.delcom.ifs25022springbootcashflow.domain.entity.Role;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JdbcUserRepositoryTest {
    private JdbcTemplate jdbc;
    private JdbcUserRepository users;

    @BeforeEach
    void setUp() {
        jdbc = TestDatabase.freshJdbcTemplate();
        new SchemaInitializer(jdbc).initialize();
        users = new JdbcUserRepository(jdbc);
    }

    @Test
    void dataSourceConstructorWorks() {
        JdbcUserRepository repository = new JdbcUserRepository(jdbc.getDataSource());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void saveFindUpdateAndDeleteUsers() {
        User budi = users.save(new User(null, "Budi", "hash", "Budi Santoso", Role.USER, null));
        User admin = users.save(new User(null, "root", "root-hash", "Admin", Role.ADMIN, "admin.png"));

        assertNotNull(budi.getId());
        assertEquals("Budi", users.findById(budi.getId()).orElseThrow().getUsername());
        assertEquals("admin.png", users.findById(admin.getId()).orElseThrow().getPhotoPath());
        assertTrue(users.findById(-1).isEmpty());
        assertEquals(budi.getId(), users.findByUsername("bUdI").orElseThrow().getId());
        assertTrue(users.findByUsername("tidak-ada").isEmpty());
        assertTrue(users.existsByUsername("ROOT"));
        assertFalse(users.existsByUsername("missing"));
        assertEquals(List.of(budi.getId(), admin.getId()),
                users.findAll().stream().map(User::getId).toList());

        budi.setFullName("Budi Baru");
        budi.setPhotoPath("budi.jpg");
        users.save(budi);
        User updated = users.findById(budi.getId()).orElseThrow();
        assertEquals("Budi Baru", updated.getFullName());
        assertEquals("budi.jpg", updated.getPhotoPath());
        assertEquals(Role.USER, updated.getRole());

        users.deleteById(admin.getId());
        users.deleteById(-1);
        assertTrue(users.findById(admin.getId()).isEmpty());
        assertEquals(1, users.findAll().size());
    }
}
