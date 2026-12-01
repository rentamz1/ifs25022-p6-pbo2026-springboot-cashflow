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

@Route("login")
@PageTitle("Masuk - Cashflow")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {
    private final IUserRepository userRepository;

    public LoginView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.userRepository = userRepository;
        getElement().setAttribute("role", "main");
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        setSizeFull();
        addClassNames("auth-view", "login-view");

        TextField username = new TextField("Nama pengguna");
        username.getElement().executeJs("this.inputElement.id = $0", "login-username");
        username.setPlaceholder("Masukkan nama pengguna");
        PasswordField password = new PasswordField("Kata sandi");
        password.getElement().executeJs("this.inputElement.id = $0", "login-password");
        password.setPlaceholder("Masukkan kata sandi");
        Button submit = new Button("Masuk");
        submit.setId("login-submit");
        submit.addThemeNames("primary");
        submit.addClickShortcut(Key.ENTER);
        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setWidthFull();
        progress.setVisible(false);

        submit.addClickListener(event -> {
            String usernameValue = username.getValue();
            String passwordValue = password.getValue();
            UI ui = UI.getCurrent();
            submit.setEnabled(false);
            progress.setVisible(true);
            CompletableFuture.supplyAsync(() -> {
                try {
                    return authUseCase.login(usernameValue, passwordValue);
                } catch (DomainException exception) {
                    throw new CompletionException(exception);
                }
            }).whenComplete((user, error) -> ui.access(() -> {
                progress.setVisible(false);
                submit.setEnabled(true);
                if (error != null) {
                    Throwable cause = error.getCause() == null ? error : error.getCause();
                    String message = cause instanceof DomainException
                            ? cause.getMessage() : "Gagal masuk. Silakan coba kembali.";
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

        H1 title = new H1("Selamat datang kembali");
        title.addClassName("auth-title");
        Span subtitle = new Span("Masuk untuk melihat ringkasan keuangan Anda.");
        subtitle.addClassName("auth-subtitle");
        Span keyboardHint = new Span("Tekan Enter untuk masuk");
        keyboardHint.addClassName("login-keyboard-hint");
        RouterLink registerLink = new RouterLink("Daftar akun baru", RegisterView.class);
        registerLink.addClassName("auth-link");
        VerticalLayout form = new VerticalLayout(brand, title, subtitle, username, password,
                progress, submit, keyboardHint, registerLink);
        form.addClassNames("auth-card", "login-card");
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
