package org.delcom.ifs25022springbootcashflow.adapter.repository;

import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;

import java.util.Optional;

public class InMemoryUserRepository extends InMemoryRepository<User, Integer>
        implements IUserRepository {
    public InMemoryUserRepository() {
        super(User::getId, (user, id) -> user.setId(id));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return values.values().stream()
                .filter(user -> user.getUsername().equalsIgnoreCase(username))
                .findFirst();
    }

    @Override
    public boolean existsByUsername(String username) {
        return findByUsername(username).isPresent();
    }
}
