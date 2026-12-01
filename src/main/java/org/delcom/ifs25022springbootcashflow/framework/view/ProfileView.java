package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.PageTitle;
import org.delcom.ifs25022springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.delcom.ifs25022springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25022springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25022springbootcashflow.usecase.UserUseCase;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil - Cashflow")
public class ProfileView extends VerticalLayout {
    public ProfileView(IUserRepository repository, UserUseCase userUseCase,
                       FileStorage fileStorage) {
        getElement().setAttribute("role", "main");
        User user = AuthSession.currentUser(repository);
        TextField fullName = new TextField("Nama lengkap",
                user == null ? "" : user.getFullName());
        PasswordField oldPassword = new PasswordField("Kata sandi lama");
        PasswordField newPassword = new PasswordField("Kata sandi baru");
        String initialPhotoPath = user == null ? null : user.getPhotoPath();
        String[] photoPath = {initialPhotoPath};
        Image photo = new Image(initialPhotoPath == null ? "" : "/uploads/" + initialPhotoPath,
                "Foto profil");
        photo.setAlt("Foto profil");
        photo.addClassName("profile-photo-preview");
        photo.setVisible(initialPhotoPath != null && !initialPhotoPath.isBlank());

        MemoryBuffer buffer = new MemoryBuffer();
        Upload photoUpload = new Upload(buffer);
        photoUpload.setUploadButton(new Button("Pilih foto profil"));
        photoUpload.setDropLabel(new Span("Letakkan foto profil di sini"));
        photoUpload.setAcceptedFileTypes("image/jpeg", "image/png");
        photoUpload.setMaxFiles(1);
        photoUpload.setMaxFileSize(5 * 1024 * 1024);
        ProgressBar uploadProgress = createProgressBar();
        ProgressBar profileProgress = createProgressBar();
        ProgressBar passwordProgress = createProgressBar();
        photoUpload.addStartedListener(event -> uploadProgress.setVisible(true));
        photoUpload.addSucceededListener(event -> {
            Path temporary = null;
            uploadProgress.setVisible(false);
            try {
                String contentType = event.getMIMEType().toLowerCase(Locale.ROOT);
                if (!contentType.equals("image/jpeg") && !contentType.equals("image/png")) {
                    throw new IllegalArgumentException("Foto profil harus berupa JPEG atau PNG");
                }
                temporary = Files.createTempFile("cashflow-profile-", ".upload");
                Files.copy(buffer.getInputStream(), temporary,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                if (ImageIO.read(temporary.toFile()) == null) {
                    throw new IllegalArgumentException("Berkas yang diunggah bukan gambar yang valid");
                }
                String safeFilename = contentType.equals("image/png") ? "profile.png" : "profile.jpg";
                photoPath[0] = fileStorage.store(temporary, safeFilename);
                photo.setSrc("/uploads/" + photoPath[0]);
                photo.setVisible(true);
                showNotification("Foto berhasil diunggah. Simpan profil untuk menerapkan perubahan.",
                        NotificationVariant.LUMO_SUCCESS);
            } catch (Exception exception) {
                showNotification(exception.getMessage() == null
                                ? "Gagal mengunggah foto profil" : exception.getMessage(),
                        NotificationVariant.LUMO_ERROR);
            } finally {
                if (temporary != null) {
                    try {
                        Files.deleteIfExists(temporary);
                    } catch (Exception ignored) {
                        showNotification("File sementara foto tidak dapat dibersihkan",
                                NotificationVariant.LUMO_ERROR);
                    }
                }
            }
        });
        photoUpload.addFailedListener(event -> {
            uploadProgress.setVisible(false);
            showNotification("Gagal mengunggah foto profil", NotificationVariant.LUMO_ERROR);
        });

        Button saveProfile = new Button("Simpan profil");
        saveProfile.addClickListener(event -> {
            if (user == null) return;
            String name = fullName.getValue();
            String selectedPhoto = photoPath[0];
            UI ui = UI.getCurrent();
            saveProfile.setEnabled(false);
            profileProgress.setVisible(true);
            CompletableFuture.supplyAsync(() -> {
                try {
                    return userUseCase.updateProfile(user.getId(), name, selectedPhoto);
                } catch (DomainException exception) {
                    throw new CompletionException(exception);
                }
            }).whenComplete((savedUser, error) -> ui.access(() -> {
                profileProgress.setVisible(false);
                saveProfile.setEnabled(true);
                if (error != null) {
                    showNotification(errorMessage(error, "Gagal menyimpan profil"),
                            NotificationVariant.LUMO_ERROR);
                    return;
                }
                user.setFullName(savedUser.getFullName());
                user.setPhotoPath(savedUser.getPhotoPath());
                getParent().filter(MainLayout.class::isInstance)
                        .map(MainLayout.class::cast)
                        .ifPresent(layout -> layout.refreshUserProfile(savedUser));
                showNotification("Profil berhasil diperbarui", NotificationVariant.LUMO_SUCCESS);
            }));
        });
        saveProfile.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button changePassword = new Button("Ubah kata sandi");
        changePassword.addClickListener(event -> {
            if (user == null) return;
            String oldValue = oldPassword.getValue();
            String newValue = newPassword.getValue();
            UI ui = UI.getCurrent();
            changePassword.setEnabled(false);
            passwordProgress.setVisible(true);
            CompletableFuture.runAsync(() -> {
                try {
                    userUseCase.changePassword(user.getId(), oldValue, newValue);
                } catch (DomainException exception) {
                    throw new CompletionException(exception);
                }
            }).whenComplete((ignored, error) -> ui.access(() -> {
                passwordProgress.setVisible(false);
                changePassword.setEnabled(true);
                if (error != null) {
                    showNotification(errorMessage(error, "Gagal mengubah kata sandi"),
                            NotificationVariant.LUMO_ERROR);
                    return;
                }
                oldPassword.clear();
                newPassword.clear();
                showNotification("Kata sandi berhasil diubah", NotificationVariant.LUMO_SUCCESS);
            }));
        });
        changePassword.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        add(new PageCard("Profil", photo, photoUpload, uploadProgress, fullName, profileProgress,
                saveProfile, oldPassword, newPassword, passwordProgress, changePassword));
    }

    private ProgressBar createProgressBar() {
        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setWidthFull();
        progress.setVisible(false);
        return progress;
    }

    private String errorMessage(Throwable error, String fallback) {
        Throwable cause = error.getCause() == null ? error : error.getCause();
        return cause instanceof DomainException && cause.getMessage() != null
                ? cause.getMessage() : fallback;
    }

    private void showNotification(String message, NotificationVariant variant) {
        Notification notification = Notification.show(message, 3000,
                Notification.Position.TOP_CENTER);
        notification.addThemeVariants(variant);
    }
}
