package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.router.QueryParameters;
import java.util.Map;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25022springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25022springbootcashflow.usecase.UserUseCase;

@Route(value = "users", layout = MainLayout.class)
@PageTitle("Pengguna - Cashflow")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {
    private final IUserRepository userRepository;
    private final UserUseCase userUseCase;

    public UsersView(IUserRepository userRepository, UserUseCase userUseCase) {
        this.userRepository = userRepository;
        this.userUseCase = userUseCase;
        getElement().setAttribute("role", "main");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        User current = AuthSession.currentUser(userRepository);
        if (current == null) {
            event.forwardTo(LoginView.class);
            return;
        }
        if (!current.isAdmin()) {
            event.forwardTo(FinanceView.class);
            return;
        }
        if (getComponentCount() == 0) {
            build();
        }
    }

    private void build() {
        Grid<User> grid = new Grid<>(User.class, false);
        grid.addColumn(User::getId).setHeader("ID");
        grid.addColumn(User::getUsername).setHeader("Nama pengguna");
        grid.addColumn(User::getFullName).setHeader("Nama lengkap");
        grid.addColumn(user -> user.getRole().name()).setHeader("Peran");
        grid.addComponentColumn(user -> {
            Button open = new Button("Lihat transaksi", event -> getUI().ifPresent(ui ->
                    ui.navigate(UserTransactionsView.class,
                            QueryParameters.simple(Map.of("userId", String.valueOf(user.getId()))))));
            open.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            return open;
        }).setHeader("Tindakan");
        grid.setItems(userUseCase.listUsers());
        GridStyles.fixed(grid, "420px");
        add(new PageCard("Daftar Pengguna", grid));
    }
}
