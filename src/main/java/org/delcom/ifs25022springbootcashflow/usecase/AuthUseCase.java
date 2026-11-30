package org.delcom.ifs25022springbootcashflow.usecase;

import org.delcom.ifs25022springbootcashflow.domain.PasswordHasher;
import org.delcom.ifs25022springbootcashflow.domain.entity.Role;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.delcom.ifs25022springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25022springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;

public class AuthUseCase {
    private final IUserRepository userRepository;

    public AuthUseCase(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User register(String username, String password, String fullName) throws ValidationException {
        validate(username, password, fullName);
        if (userRepository.existsByUsername(username)) {
            throw new ValidationException("Nama pengguna sudah digunakan");
        }
        User user = new User(null, username.trim(), PasswordHasher.hash(password),
                fullName.trim(), Role.USER, null);
        return userRepository.save(user);
    }

    public User login(String username, String password)
            throws ValidationException, EntityNotFoundException {
        if (username == null) {
            throw new ValidationException("Nama pengguna dan kata sandi wajib diisi");
        }
        if (username.isBlank()) {
            throw new ValidationException("Nama pengguna dan kata sandi wajib diisi");
        }
        if (password == null) {
            throw new ValidationException("Nama pengguna dan kata sandi wajib diisi");
        }
        if (password.isBlank()) {
            throw new ValidationException("Nama pengguna dan kata sandi wajib diisi");
        }
        User user = userRepository.findByUsername(username.trim())
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan"));
        if (!PasswordHasher.matches(password, user.getPasswordHash())) {
            throw new ValidationException("Nama pengguna atau kata sandi salah");
        }
        return user;
    }

    public User ensureRootAdmin(String username, String password) {
        if (username == null) {
            username = "admin";
        }
        if (username.isBlank()) {
            username = "admin";
        }
        if (password == null) {
            password = "admin";
        }
        if (password.isBlank()) {
            password = "admin";
        }
        User existing = userRepository.findByUsername(username).orElse(null);
        if (existing != null) {
            if (existing.getRole() != Role.ADMIN) {
                existing.setRole(Role.ADMIN);
                userRepository.save(existing);
            }
            return existing;
        }
        return userRepository.save(new User(null, username, PasswordHasher.hash(password),
                "Administrator", Role.ADMIN, null));
    }

    private void validate(String username, String password, String fullName)
            throws ValidationException {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Nama pengguna wajib diisi");
        }
        if (password == null) {
            throw new ValidationException("Kata sandi wajib diisi");
        }
        if (password.isBlank()) {
            throw new ValidationException("Kata sandi wajib diisi");
        }
        if (fullName == null) {
            throw new ValidationException("Nama lengkap wajib diisi");
        }
        if (fullName.isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi");
        }
    }
}
