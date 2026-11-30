package org.delcom.ifs25022springbootcashflow.adapter.repository;

import org.delcom.ifs25022springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25022springbootcashflow.domain.repository.ITransactionRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import javax.sql.DataSource;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

public class JdbcTransactionRepository implements ITransactionRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcTransactionRepository(DataSource dataSource) {
        this(new JdbcTemplate(dataSource));
    }

    public JdbcTransactionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Transaction save(Transaction transaction) {
        if (transaction.getId() == null) {
            String sql = "INSERT INTO transactions (user_id, description, amount, type, proof_path, created_at) VALUES (?, ?, ?, ?, ?, ?)";
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement statement = connection.prepareStatement(sql,
                        new String[]{"id"});
                statement.setInt(1, transaction.getUserId());
                statement.setString(2, transaction.getDescription());
                statement.setLong(3, transaction.getAmount());
                statement.setString(4, transaction.getType().name());
                statement.setString(5, transaction.getProofPath());
                statement.setTimestamp(6, Timestamp.valueOf(transaction.getCreatedAt()));
                return statement;
            }, keyHolder);
            Number key = keyHolder.getKey();
            transaction.setId(key.intValue());
        } else {
            jdbcTemplate.update("""
                            UPDATE transactions SET user_id = ?, description = ?, amount = ?, type = ?, proof_path = ?, created_at = ?
                            WHERE id = ?
                            """,
                    transaction.getUserId(), transaction.getDescription(), transaction.getAmount(),
                    transaction.getType().name(), transaction.getProofPath(),
                    Timestamp.valueOf(transaction.getCreatedAt()), transaction.getId());
        }
        return transaction;
    }

    @Override
    public Optional<Transaction> findById(Integer id) {
        return jdbcTemplate.query("SELECT * FROM transactions WHERE id = ?",
                (resultSet, row) -> map(resultSet), id).stream().findFirst();
    }

    @Override
    public List<Transaction> findAll() {
        return jdbcTemplate.query("SELECT * FROM transactions ORDER BY created_at DESC, id DESC",
                (resultSet, row) -> map(resultSet));
    }

    @Override
    public void deleteById(Integer id) {
        jdbcTemplate.update("DELETE FROM transactions WHERE id = ?", id);
    }

    @Override
    public List<Transaction> findByUserId(Integer userId) {
        return jdbcTemplate.query(
                "SELECT * FROM transactions WHERE user_id = ? ORDER BY created_at DESC, id DESC",
                (resultSet, row) -> map(resultSet), userId);
    }

    @Override
    public List<Transaction> findByUserIdAndType(Integer userId, TransactionType type) {
        return jdbcTemplate.query(
                "SELECT * FROM transactions WHERE user_id = ? AND type = ? ORDER BY created_at DESC, id DESC",
                (resultSet, row) -> map(resultSet), userId, type.name());
    }

    @Override
    public List<Transaction> search(Integer userId, String keyword, TransactionType type) {
        StringBuilder sql = new StringBuilder(
                "SELECT * FROM transactions WHERE user_id = ?");
        java.util.ArrayList<Object> parameters = new java.util.ArrayList<>();
        parameters.add(userId);
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND LOWER(description) LIKE ?");
            parameters.add("%" + keyword.toLowerCase() + "%");
        }
        if (type != null) {
            sql.append(" AND type = ?");
            parameters.add(type.name());
        }
        sql.append(" ORDER BY created_at DESC, id DESC");
        return jdbcTemplate.query(sql.toString(),
                (resultSet, row) -> map(resultSet), parameters.toArray());
    }

    private Transaction map(java.sql.ResultSet resultSet) throws java.sql.SQLException {
        Timestamp timestamp = resultSet.getTimestamp("created_at");
        return new Transaction(
                resultSet.getInt("id"),
                resultSet.getInt("user_id"),
                resultSet.getString("description"),
                resultSet.getLong("amount"),
                TransactionType.valueOf(resultSet.getString("type")),
                resultSet.getString("proof_path"),
                timestamp == null ? null : timestamp.toLocalDateTime());
    }
}
