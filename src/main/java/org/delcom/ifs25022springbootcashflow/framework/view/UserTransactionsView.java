package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25022springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25022springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.delcom.ifs25022springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25022springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25022springbootcashflow.usecase.FinanceUseCase;

import java.util.List;

@Route(value = "user-transactions", layout = MainLayout.class)
@PageTitle("Transaksi Pengguna - Cashflow")
public class UserTransactionsView extends VerticalLayout implements BeforeEnterObserver {
    private final IUserRepository userRepository;
    private final FinanceUseCase financeUseCase;
    private final Grid<Transaction> grid = new Grid<>(Transaction.class, false);
    private final Div balanceCard = new Div();
    private ComboBox<User> userBox;

    public UserTransactionsView(IUserRepository userRepository, FinanceUseCase financeUseCase) {
        this.userRepository = userRepository;
        this.financeUseCase = financeUseCase;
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
        event.getLocation().getQueryParameters().getSingleParameter("userId").ifPresent(value -> {
            try {
                int id = Integer.parseInt(value);
                userRepository.findById(id).ifPresent(userBox::setValue);
            } catch (NumberFormatException ignored) {
                // parameter tidak valid diabaikan
            }
        });
    }

    private void build() {
        userBox = new ComboBox<>("Pengguna");
        userBox.setItems(userRepository.findAll());
        userBox.setItemLabelGenerator(User::getUsername);

        grid.addColumn(Transaction::getId).setHeader("ID").setAutoWidth(true);
        grid.addColumn(Transaction::getDescription).setHeader("Keterangan").setFlexGrow(1);
        grid.addColumn(transaction -> "Rp " + FinancePresenter.formatAmount(transaction.getAmount()))
                .setHeader("Jumlah").setAutoWidth(true);
        grid.addColumn(transaction -> transaction.getType() == TransactionType.INCOME
                ? "Pemasukan" : "Pengeluaran").setHeader("Jenis").setAutoWidth(true);
        grid.addColumn(transaction -> FinancePresenter.formatDateTime(transaction.getCreatedAt()))
                .setHeader("Waktu").setAutoWidth(true);
        grid.addComponentColumn(transaction -> ProofThumbnail.create(transaction.getProofPath()))
                .setHeader("Bukti").setAutoWidth(true).setFlexGrow(0);
        GridStyles.fixed(grid, "420px");

        showBalance(null);
        userBox.addValueChangeListener(event -> showUser(event.getValue()));
        add(new PageCard("Transaksi Pengguna", userBox, balanceCard, grid));
    }

    private void showUser(User selected) {
        if (selected == null) {
            grid.setItems(List.of());
            showBalance(null);
            return;
        }
        try {
            grid.setItems(financeUseCase.listTransactions(selected.getId()));
            showBalance(financeUseCase.getBalance(selected.getId()));
        } catch (DomainException exception) {
            grid.setItems(List.of());
            showBalance(null);
            Notification notification = Notification.show(exception.getMessage(), 3000,
                    Notification.Position.TOP_CENTER);
            notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private void showBalance(Long balance) {
        balanceCard.removeAll();
        balanceCard.addClassNames("summary-card", "balance-card");
        Span label = new Span("Saldo");
        label.addClassName("summary-label");
        Span value = new Span(balance == null ? "Pilih pengguna untuk melihat saldo"
                : "Rp " + FinancePresenter.formatAmount(balance));
        value.addClassName("summary-value");
        Div copy = new Div(label, value);
        copy.addClassName("summary-copy");
        Div iconWrap = new Div(VaadinIcon.WALLET.create());
        iconWrap.addClassName("summary-icon-wrap");
        balanceCard.add(iconWrap, copy);
    }
}
