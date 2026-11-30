package org.delcom.ifs25022springbootcashflow.adapter.repository;

import org.delcom.ifs25022springbootcashflow.domain.entity.Role;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import javax.sql.DataSource;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.Optional;

public class JdbcUserRepository implements IUserRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcUserRepository(DataSource dataSource) {
        this(new JdbcTemplate(dataSource));
    }

    public JdbcUserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public User save(User user) {
        if (user.getId() == null) {
            String sql = "INSERT INTO users (username, password_hash, full_name, role, photo_path) VALUES (?, ?, ?, ?, ?)";
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement statement = connection.prepareStatement(sql, new String[]{"id"});
                statement.setString(1, user.getUsername());
                statement.setString(2, user.getPasswordHash());
                statement.setString(3, user.getFullName());
                statement.setString(4, user.getRole().name());
                statement.setString(5, user.getPhotoPath());
                return statement;
            }, keyHolder);
            Number key = keyHolder.getKey();
            user.setId(key.intValue());
        } else {
            jdbcTemplate.update(
                    "UPDATE users SET username = ?, password_hash = ?, full_name = ?, role = ?, photo_path = ? WHERE id = ?",
                    user.getUsername(), user.getPasswordHash(), user.getFullName(),
                    user.getRole().name(), user.getPhotoPath(), user.getId());
        }
        return user;
    }

    @Override
    public Optional<User> findById(Integer id) {
        return jdbcTemplate.query("SELECT * FROM users WHERE id = ?", (resultSet, row) -> map(resultSet), id)
                .stream().findFirst();
    }

    @Override
    public List<User> findAll() {
        return jdbcTemplate.query("SELECT * FROM users ORDER BY id", (resultSet, row) -> map(resultSet));
    }

    @Override
    public void deleteById(Integer id) {
        jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return jdbcTemplate.query("SELECT * FROM users WHERE LOWER(username) = LOWER(?)",
                (resultSet, row) -> map(resultSet), username).stream().findFirst();
    }

    @Override
    public boolean existsByUsername(String username) {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) > 0 FROM users WHERE LOWER(username) = LOWER(?)",
                Boolean.class, username));
    }

    private User map(java.sql.ResultSet resultSet) throws java.sql.SQLException {
        return new User(
                resultSet.getInt("id"),
                resultSet.getString("username"),
                resultSet.getString("password_hash"),
                resultSet.getString("full_name"),
                Role.valueOf(resultSet.getString("role")),
                resultSet.getString("photo_path"));
    }
}
