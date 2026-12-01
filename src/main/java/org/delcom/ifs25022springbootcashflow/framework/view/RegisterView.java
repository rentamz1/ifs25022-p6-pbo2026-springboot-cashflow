package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.delcom.ifs25022springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25022springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25022springbootcashflow.usecase.AuthUseCase;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

@Route("register")
@PageTitle("Daftar - Cashflow")
public class RegisterView extends VerticalLayout implements BeforeEnterObserver {
    private final IUserRepository userRepository;

    public RegisterView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.userRepository = userRepository;
        getElement().setAttribute("role", "main");
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        setSizeFull();
        addClassNames("auth-view", "register-view");
        TextField username = new TextField("Nama pengguna");
        username.setId("register-username");
        username.setPlaceholder("Buat nama pengguna");
        TextField fullName = new TextField("Nama lengkap");
        fullName.setId("register-full-name");
        fullName.setPlaceholder("Nama yang akan ditampilkan");
        PasswordField password = new PasswordField("Kata sandi");
        password.setId("register-password");
        password.setPlaceholder("Buat kata sandi");
        Button submit = new Button("Daftar");
        submit.setId("register-submit");
        submit.addThemeNames("primary");
        submit.addClickShortcut(Key.ENTER);
        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setWidthFull();
        progress.setVisible(false);
        submit.addClickListener(event -> {
            String usernameValue = username.getValue();
            String passwordValue = password.getValue();
            String fullNameValue = fullName.getValue();
            UI ui = UI.getCurrent();
            submit.setEnabled(false);
            progress.setVisible(true);
            CompletableFuture.supplyAsync(() -> {
                try {
                    return authUseCase.register(usernameValue, passwordValue, fullNameValue);
                } catch (DomainException exception) {
                    throw new CompletionException(exception);
                }
            }).whenComplete((user, error) -> ui.access(() -> {
                progress.setVisible(false);
                submit.setEnabled(true);
                if (error != null) {
                    Throwable cause = error.getCause() == null ? error : error.getCause();
                    String message = cause instanceof DomainException
                            ? cause.getMessage() : "Gagal membuat akun. Silakan coba kembali.";
                    Notification notification = Notification.show(message, 3000,
                            Notification.Position.TOP_CENTER);
                    notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
                    return;
                }
                AuthSession.login(user);
                ui.navigate("");
            }));
        });
        Span brandMark = new Span("C");
        brandMark.addClassName("login-brand-mark");
        Span brandName = new Span("Cashflow");
        brandName.addClassName("login-brand-name");
        Span brandCaption = new Span("PENGELOLAAN KEUANGAN");
        brandCaption.addClassName("login-brand-caption");
        Div brandCopy = new Div(brandName, brandCaption);
        brandCopy.addClassName("login-brand-copy");
        Div brand = new Div(brandMark, brandCopy);
        brand.addClassName("login-brand");

        H1 title = new H1("Mulai kelola keuangan");
        title.addClassName("auth-title");
        Span subtitle = new Span("Buat akun untuk mencatat pemasukan dan pengeluaran Anda.");
        subtitle.addClassName("auth-subtitle");
        RouterLink loginLink = new RouterLink("Sudah punya akun? Masuk", LoginView.class);
        loginLink.addClassName("auth-link");
        Span keyboardHint = new Span("Tekan Enter untuk membuat akun");
        keyboardHint.addClassName("login-keyboard-hint");
        VerticalLayout form = new VerticalLayout(brand, title, subtitle, username, fullName,
                password, progress, submit, keyboardHint, loginLink);
        form.addClassNames("auth-card", "register-card");
        form.setWidth("min(100%, 420px)");
        submit.addClassName("auth-submit");
        add(form);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.currentUser(userRepository) != null) {
            event.forwardTo("");
        }
    }
}
