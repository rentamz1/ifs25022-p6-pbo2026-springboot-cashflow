package org.delcom.ifs25022springbootcashflow.domain.repository;

import org.delcom.ifs25022springbootcashflow.domain.entity.User;

import java.util.Optional;

public interface IUserRepository extends IRepository<User, Integer> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
}
