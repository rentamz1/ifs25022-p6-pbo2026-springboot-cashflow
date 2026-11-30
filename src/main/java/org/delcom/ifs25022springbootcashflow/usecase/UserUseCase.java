package org.delcom.ifs25022springbootcashflow.usecase;

import org.delcom.ifs25022springbootcashflow.domain.PasswordHasher;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.delcom.ifs25022springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25022springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;

import java.util.List;

public class UserUseCase {
    private final IUserRepository userRepository;

    public UserUseCase(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<User> listUsers() {
        return userRepository.findAll();
    }

    public User getUser(Integer userId) throws ValidationException, EntityNotFoundException {
        requireId(userId);
        return userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan"));
    }

    public User updateProfile(Integer userId, String fullName, String photoPath)
            throws ValidationException, EntityNotFoundException {
        requireId(userId);
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi");
        }
        User user = getUser(userId);
        user.setFullName(fullName.trim());
        user.setPhotoPath(photoPath);
        return userRepository.save(user);
    }

    public User changePassword(Integer userId, String oldPassword, String newPassword)
            throws ValidationException, EntityNotFoundException {
        requireId(userId);
        User user = getUser(userId);
        if (oldPassword == null || !PasswordHasher.matches(oldPassword, user.getPasswordHash())) {
            throw new ValidationException("Kata sandi lama salah");
        }
        if (newPassword == null) {
            throw new ValidationException("Kata sandi baru wajib diisi");
        }
        if (newPassword.isBlank()) {
            throw new ValidationException("Kata sandi baru wajib diisi");
        }
        user.setPasswordHash(PasswordHasher.hash(newPassword));
        return userRepository.save(user);
    }

    public void deleteUser(Integer userId) throws ValidationException, EntityNotFoundException {
        requireId(userId);
        getUser(userId);
        userRepository.deleteById(userId);
    }

    private void requireId(Integer id) throws ValidationException {
        if (id == null || id <= 0) {
            throw new ValidationException("ID tidak valid");
        }
    }
}
