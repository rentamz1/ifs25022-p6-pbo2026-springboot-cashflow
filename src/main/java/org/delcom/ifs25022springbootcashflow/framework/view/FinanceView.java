package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25022springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25022springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25022springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25022springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25022springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.delcom.ifs25022springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25022springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25022springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25022springbootcashflow.usecase.FinanceUseCase;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Keuangan - Cashflow")
public class FinanceView extends VerticalLayout {
    private record FinanceSnapshot(List<Transaction> visibleTransactions, long balance,
                                   long income, long expenses, int transactionCount) {
    }

    private final FinanceUseCase financeUseCase;
    private final IUserRepository userRepository;
    private final FinanceAiUseCase aiUseCase;
    private final FileStorage fileStorage;
    private final Grid<Transaction> grid = new Grid<>(Transaction.class, false);
    private final TextField search = new TextField();
    private final ComboBox<TransactionTypeFilter> typeFilter = new ComboBox<>("Jenis");
    private final ComboBox<SortOption> sort = new ComboBox<>("Urutan");
    private final HorizontalLayout summary = new HorizontalLayout();
    private long refreshGeneration;

    public FinanceView(FinanceUseCase financeUseCase, IUserRepository userRepository,
                       FinanceAiUseCase aiUseCase, FileStorage fileStorage) {
        this.financeUseCase = financeUseCase;
        this.userRepository = userRepository;
        this.aiUseCase = aiUseCase;
        this.fileStorage = fileStorage;

        getElement().setAttribute("role", "main");
        setSizeFull();
        addClassName("finance-view");
        summary.addClassName("summary-grid");
        summary.setWidthFull();
        summary.setSpacing(false);
        search.setLabel("Cari keterangan");
        search.setPlaceholder("Cari keterangan...");
        search.setClearButtonVisible(true);
        Icon searchIcon = VaadinIcon.SEARCH.create();
        searchIcon.getElement().setAttribute("aria-hidden", "true");
        search.setPrefixComponent(searchIcon);
        typeFilter.setItems(TransactionTypeFilter.values());
        typeFilter.setItemLabelGenerator(TransactionTypeFilter::label);
        typeFilter.setValue(TransactionTypeFilter.ALL);
        sort.setItems(SortOption.values());
        sort.setItemLabelGenerator(SortOption::getLabel);
        sort.setValue(SortOption.NEWEST_FIRST);

        search.addValueChangeListener(event -> refresh());
        typeFilter.addValueChangeListener(event -> refresh());
        sort.addValueChangeListener(event -> refresh());

        grid.addColumn(Transaction::getId).setHeader("ID").setAutoWidth(true);
        grid.addColumn(Transaction::getDescription).setHeader("Keterangan").setFlexGrow(1);
        grid.addComponentColumn(transaction -> {
            Span amount = new Span(formatCurrency(transaction.getAmount()));
            amount.addClassName("currency-value");
            return amount;
        }).setHeader("Jumlah").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(transaction -> {
            boolean income = transaction.getType() == TransactionType.INCOME;
            Span badge = new Span(income ? "Pemasukan" : "Pengeluaran");
            badge.getElement().setAttribute("theme", income ? "badge success" : "badge error");
            return badge;
        }).setHeader("Jenis").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(transaction -> FinancePresenter.formatDateTime(transaction.getCreatedAt()))
                .setHeader("Waktu").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(transaction -> ProofThumbnail.create(transaction.getProofPath()))
                .setHeader("Bukti").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(transaction -> {
            Button edit = new Button(VaadinIcon.EDIT.create(), event -> openEditor(transaction));
            edit.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            edit.getElement().setAttribute("title", "Ubah transaksi");
            edit.getElement().setAttribute("aria-label", "Ubah transaksi");
            Button delete = new Button(VaadinIcon.TRASH.create(), event -> openDelete(transaction));
            delete.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);
            delete.getElement().setAttribute("title", "Hapus transaksi");
            delete.getElement().setAttribute("aria-label", "Hapus transaksi");
            HorizontalLayout actions = new HorizontalLayout(edit, delete);
            actions.addClassName("row-actions");
            actions.setSpacing(false);
            return actions;
        }).setHeader("Tindakan");
        GridStyles.fill(grid);

        Button add = new Button("Tambah transaksi", event -> openEditor(null));
        add.setIcon(VaadinIcon.PLUS.create());
        add.addThemeNames("primary");
        Button ai = new Button("Generate AI", event -> openAiDialog());
        ai.setIcon(VaadinIcon.MAGIC.create());
        ai.addThemeNames("success");
        HorizontalLayout toolbar = new HorizontalLayout(search, typeFilter, sort, add, ai);
        toolbar.addClassName("transaction-toolbar");
        toolbar.setWidthFull();
        User currentUser = AuthSession.currentUser(userRepository);
        String pageTitle = currentUser == null ? "Keuangan Anda"
                : "Halo, " + currentUser.getFullName();
        H2 heading = new H2(pageTitle);
        heading.addClassName("page-heading");
        Span introduction = new Span("Pantau pemasukan, pengeluaran, dan saldo dalam satu tempat.");
        introduction.addClassName("page-introduction");
        VerticalLayout intro = new VerticalLayout(heading, introduction);
        intro.addClassName("page-intro");
        intro.setPadding(false);
        intro.setSpacing(false);
        PageCard listCard = new PageCard("Daftar Transaksi", toolbar, grid);
        listCard.setFlexGrow(1, grid);
        listCard.setMinHeight("420px");
        add(intro, new PageCard("Ringkasan Keuangan", summary), listCard);
        setFlexGrow(1, listCard);
        Span loadingSummary = new Span("Memuat ringkasan keuangan...");
        loadingSummary.getElement().setAttribute("role", "status");
        summary.add(loadingSummary);
        refresh();
    }

    private void refresh() {
        User user = AuthSession.currentUser(userRepository);
        if (user == null) {
            return;
        }

        int userId = user.getId();
        String searchValue = search.getValue();
        TransactionTypeFilter selectedType = typeFilter.getValue();
        SortOption selectedSort = sort.getValue();
        long requestGeneration = ++refreshGeneration;
        UI ui = UI.getCurrent();

        CompletableFuture.supplyAsync(() -> {
            try {
                List<Transaction> visible = financeUseCase.listTransactions(userId, searchValue,
                        selectedType, selectedSort);
                List<Transaction> all = financeUseCase.listTransactions(userId);
                long balance = financeUseCase.getBalance(userId);
                long income = 0;
                long expense = 0;
                for (Transaction transaction : all) {
                    if (transaction.getType() == TransactionType.INCOME) {
                        income += transaction.getAmount();
                    } else {
                        expense += transaction.getAmount();
                    }
                }
                return new FinanceSnapshot(visible, balance, income, expense, all.size());
            } catch (DomainException exception) {
                throw new CompletionException(exception);
            }
        }).whenComplete((snapshot, error) -> ui.access(() -> {
            if (requestGeneration != refreshGeneration) {
                return;
            }
            if (error != null) {
                notify(errorMessage(error, "Gagal memuat data keuangan"),
                        NotificationVariant.LUMO_ERROR);
                return;
            }
            grid.setItems(snapshot.visibleTransactions());
            summary.removeAll();
            summary.add(card("Saldo", snapshot.balance()),
                    card("Pemasukan", snapshot.income()),
                    card("Pengeluaran", snapshot.expenses()),
                    card("Jumlah Transaksi", snapshot.transactionCount()));
        }));
    }

    private Div card(String title, long value) {
        Div card = new Div();
        card.addClassName("summary-card");
        card.addClassName(switch (title) {
            case "Saldo" -> "balance-card";
            case "Pemasukan" -> "income-card";
            case "Pengeluaran" -> "expense-card";
            default -> "count-card";
        });
        Span label = new Span(title);
        label.addClassName("summary-label");
        Icon icon = switch (title) {
            case "Pemasukan" -> VaadinIcon.ARROW_UP.create();
            case "Pengeluaran" -> VaadinIcon.ARROW_DOWN.create();
            case "Jumlah Transaksi" -> VaadinIcon.LIST.create();
            default -> VaadinIcon.WALLET.create();
        };
        icon.addClassName("summary-icon");
        icon.getElement().setAttribute("aria-hidden", "true");
        icon.addClassName(switch (title) {
            case "Pemasukan" -> "income-icon";
            case "Pengeluaran" -> "expense-icon";
            case "Jumlah Transaksi" -> "count-icon";
            default -> "balance-icon";
        });
        Div iconWrap = new Div(icon);
        iconWrap.addClassName("summary-icon-wrap");
        String displayValue = title.equals("Jumlah Transaksi")
                ? String.format("%,d transaksi", value)
                : "Rp " + FinancePresenter.formatAmount(value);
        Span amount = new Span(displayValue);
        amount.addClassName("summary-value");
        Div copy = new Div(label, amount);
        copy.addClassName("summary-copy");
        card.add(iconWrap, copy);
        return card;
    }

    private String formatCurrency(long amount) {
        return "Rp " + FinancePresenter.formatAmount(amount);
    }

    private void notify(String message, NotificationVariant variant) {
        Notification notification = Notification.show(message, 3000,
                Notification.Position.TOP_CENTER);
        notification.addThemeVariants(variant);
    }

    private void openEditor(Transaction existing) {
        User user = AuthSession.currentUser(userRepository);
        if (user == null) return;
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(existing == null ? "Tambah Transaksi" : "Ubah Transaksi");
        addDialogBadge(dialog, "TRANSAKSI");
        dialog.setWidth("min(560px, 95vw)");
        TextField description = new TextField("Keterangan");
        TextField amount = new TextField("Jumlah");
        ComboBox<TransactionType> type = new ComboBox<>("Jenis");
        type.setItems(TransactionType.values());
        type.setItemLabelGenerator(value -> value == TransactionType.INCOME
                ? "Pemasukan" : "Pengeluaran");
        MemoryBuffer buffer = new MemoryBuffer();
        Upload upload = new Upload(buffer);
        upload.setUploadButton(new Button("Pilih bukti transaksi"));
        upload.setDropLabel(new Span("Letakkan bukti transaksi di sini"));
        upload.setAcceptedFileTypes("image/jpeg", "image/png", "image/webp");
        if (existing != null) {
            description.setValue(existing.getDescription());
            amount.setValue(Long.toString(existing.getAmount()));
            type.setValue(existing.getType());
        }
        final String[] proofPath = {existing == null ? null : existing.getProofPath()};
        upload.addSucceededListener(event -> {
            Path temp = null;
            try {
                String safeFilename = safeUploadFilename(event.getMIMEType());
                temp = Files.createTempFile("cashflow-", ".upload");
                Files.copy(buffer.getInputStream(), temp,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                proofPath[0] = fileStorage.store(temp, safeFilename);
            } catch (Exception exception) {
                notify("Gagal mengunggah bukti", NotificationVariant.LUMO_ERROR);
            } finally {
                if (temp != null) {
                    try {
                        Files.deleteIfExists(temp);
                    } catch (Exception ignored) {
                        notify("File sementara bukti tidak dapat dibersihkan",
                                NotificationVariant.LUMO_ERROR);
                    }
                }
            }
        });
        ProgressBar saveProgress = createProgressBar();
        Button save = new Button("Simpan");
        Button cancel = new Button("Batal", event -> dialog.close());
        cancel.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        UI ui = UI.getCurrent();
        save.addClickListener(event -> {
            long value;
            try {
                value = amount.getValue() == null || amount.getValue().isBlank()
                        ? 0 : Long.parseLong(amount.getValue().trim());
            } catch (NumberFormatException exception) {
                notify("Jumlah harus berupa angka", NotificationVariant.LUMO_ERROR);
                return;
            }
            save.setEnabled(false);
            cancel.setEnabled(false);
            saveProgress.setVisible(true);
            CompletableFuture.runAsync(() -> {
                try {
                    if (existing == null) {
                        financeUseCase.create(user.getId(), description.getValue(), value,
                                type.getValue(), proofPath[0]);
                    } else {
                        financeUseCase.update(user.getId(), existing.getId(),
                                description.getValue(), value, type.getValue(), proofPath[0]);
                    }
                } catch (DomainException exception) {
                    throw new CompletionException(exception);
                }
            }).whenComplete((ignored, error) -> ui.access(() -> {
                saveProgress.setVisible(false);
                save.setEnabled(true);
                cancel.setEnabled(true);
                if (error != null) {
                    notify(errorMessage(error, "Gagal menyimpan transaksi"),
                            NotificationVariant.LUMO_ERROR);
                    return;
                }
                dialog.close();
                refresh();
                notify(existing == null ? "Transaksi berhasil ditambahkan"
                        : "Transaksi berhasil diperbarui", NotificationVariant.LUMO_SUCCESS);
            }));
        });
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        VerticalLayout content = new VerticalLayout(description, amount, type, upload, saveProgress);
        content.addClassName("transaction-form");
        content.setPadding(false);
        content.setWidthFull();
        dialog.add(content);
        HorizontalLayout footer = new HorizontalLayout(cancel, save);
        footer.setWidthFull();
        footer.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        footer.addClassName("modal-footer");
        dialog.getFooter().add(footer);
        dialog.open();
    }

    private void openDelete(Transaction transaction) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Konfirmasi Hapus");
        addDialogBadge(dialog, "KONFIRMASI");
        ProgressBar progress = createProgressBar();
        dialog.add(new VerticalLayout(
                new Span("Hapus transaksi \"" + transaction.getDescription() + "\"?"), progress));
        Button cancel = new Button("Batal", event -> dialog.close());
        Button delete = new Button("Hapus");
        UI ui = UI.getCurrent();
        delete.addClickListener(event -> {
            User user = AuthSession.currentUser(userRepository);
            if (user != null) {
                delete.setEnabled(false);
                cancel.setEnabled(false);
                progress.setVisible(true);
                CompletableFuture.runAsync(() -> {
                    try {
                        financeUseCase.delete(user.getId(), transaction.getId());
                    } catch (DomainException exception) {
                        throw new CompletionException(exception);
                    }
                }).whenComplete((ignored, error) -> ui.access(() -> {
                    progress.setVisible(false);
                    delete.setEnabled(true);
                    cancel.setEnabled(true);
                    if (error != null) {
                        notify(errorMessage(error, "Gagal menghapus transaksi"),
                                NotificationVariant.LUMO_ERROR);
                        return;
                    }
                    dialog.close();
                    refresh();
                    notify("Transaksi berhasil dihapus", NotificationVariant.LUMO_SUCCESS);
                }));
            }
        });
        delete.addThemeVariants(ButtonVariant.LUMO_ERROR);
        HorizontalLayout footer = new HorizontalLayout(cancel, delete);
        footer.setWidthFull();
        footer.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        footer.addClassName("modal-footer");
        dialog.getFooter().add(footer);
        dialog.open();
    }

    private void openAiDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Buat Transaksi dengan AI");
        addDialogBadge(dialog, "ASISTEN AI");
        dialog.setWidth("min(760px, 96vw)");
        TextArea prompt = new TextArea("Ceritakan transaksi");
        prompt.setPlaceholder("Contoh: Gaji 5 juta\nMakan siang dua puluh lima ribu");
        prompt.setWidthFull();
        prompt.setMinHeight("100px");
        Span guidance = new Span("Sebutkan keterangan dan nominal. Periksa draf sebelum menyimpan.");
        guidance.addClassName("ai-guidance");
        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setVisible(false);
        ProgressBar saveProgress = createProgressBar();
        Grid<AiGeneratedTransaction> preview = new Grid<>(AiGeneratedTransaction.class, false);
        preview.setSelectionMode(Grid.SelectionMode.MULTI);
        preview.addColumn(AiGeneratedTransaction::getDescription).setHeader("Keterangan");
        preview.addComponentColumn(item -> new Span(formatCurrency(item.getAmount())))
                .setHeader("Jumlah");
        preview.addColumn(item -> item.getType() == TransactionType.INCOME
                ? "Pemasukan" : "Pengeluaran").setHeader("Jenis");
        GridStyles.apply(preview);
        preview.setHeight("240px");
        preview.setVisible(false);
        final List<AiGeneratedTransaction> generated = new ArrayList<>();
        Span resultStatus = new Span();
        resultStatus.addClassName("ai-result-status");
        UI ui = UI.getCurrent();
        Button generate = new Button("Hasilkan draf");
        generate.setIcon(VaadinIcon.MAGIC.create());
        generate.addThemeNames("primary");
        Button save = new Button("Simpan pilihan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.setEnabled(false);
        generate.addClickListener(event -> {
            String description = prompt.getValue();
            if (description == null || description.isBlank()) {
                notify("Ceritakan transaksi yang ingin dicatat", NotificationVariant.LUMO_ERROR);
                prompt.focus();
                return;
            }
            generated.clear();
            preview.deselectAll();
            preview.setVisible(false);
            resultStatus.setText("AI sedang menyiapkan draf transaksi...");
            save.setEnabled(false);
            generate.setEnabled(false);
            progress.setVisible(true);
            CompletableFuture.supplyAsync(() -> aiUseCase.generateTransactions(description.trim()))
                    .whenComplete((items, error) -> ui.access(() -> {
                        if (!dialog.isOpened()) {
                            return;
                        }
                        progress.setVisible(false);
                        generate.setEnabled(true);
                        if (error != null) {
                            Throwable cause = error.getCause() == null ? error : error.getCause();
                            String errorMessage = cause.getMessage();
                            if (errorMessage == null || errorMessage.isBlank()) {
                                errorMessage = "Draf belum dapat dibuat. Periksa koneksi atau konfigurasi layanan AI.";
                            }
                            resultStatus.setText(errorMessage);
                            notify(errorMessage, NotificationVariant.LUMO_ERROR);
                            return;
                        }
                        generated.clear();
                        generated.addAll(items == null ? List.of() : items);
                        preview.setItems(generated);
                        generated.forEach(preview::select);
                        preview.setVisible(!generated.isEmpty());
                        save.setEnabled(!generated.isEmpty());
                        resultStatus.setText(generated.isEmpty()
                                ? "Tidak ada transaksi dengan nominal yang dapat dikenali."
                                : generated.size() + " draf ditemukan. Pilih transaksi yang ingin disimpan.");
                    }));
        });
        save.addClickListener(event -> {
            User user = AuthSession.currentUser(userRepository);
            if (user == null) return;
            List<AiGeneratedTransaction> selected = List.copyOf(preview.getSelectedItems());
            if (selected.isEmpty()) {
                notify("Pilih setidaknya satu draf untuk disimpan", NotificationVariant.LUMO_ERROR);
                return;
            }
            save.setEnabled(false);
            generate.setEnabled(false);
            saveProgress.setVisible(true);
            CompletableFuture.supplyAsync(() -> {
                try {
                    return aiUseCase.saveGeneratedTransactions(user.getId(), selected);
                } catch (DomainException exception) {
                    throw new CompletionException(exception);
                }
            }).whenComplete((result, error) -> ui.access(() -> {
                saveProgress.setVisible(false);
                generate.setEnabled(true);
                if (error != null) {
                    save.setEnabled(!generated.isEmpty());
                    notify(errorMessage(error, "Gagal menyimpan draf transaksi"),
                            NotificationVariant.LUMO_ERROR);
                    return;
                }
                dialog.close();
                refresh();
                notify(result.size() + " transaksi berhasil disimpan",
                        NotificationVariant.LUMO_SUCCESS);
            }));
        });
        Button close = new Button("Tutup", event -> dialog.close());
        close.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        HorizontalLayout footer = new HorizontalLayout(close, generate, save);
        footer.setWidthFull();
        footer.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        footer.addClassName("modal-footer");
        VerticalLayout content = new VerticalLayout(prompt, guidance, progress, saveProgress,
                resultStatus, preview);
        content.addClassName("ai-content");
        content.setPadding(false);
        content.setWidthFull();
        dialog.add(content);
        dialog.getFooter().add(footer);
        dialog.open();
        prompt.focus();
    }

    private void addDialogBadge(Dialog dialog, String label) {
        Span badge = new Span(label);
        badge.addClassName("dialog-badge");
        dialog.getHeader().add(badge);
    }

    private String safeUploadFilename(String mimeType) {
        if (mimeType == null) {
            throw new IllegalArgumentException("Jenis berkas tidak diketahui");
        }
        return switch (mimeType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> "proof.jpg";
            case "image/png" -> "proof.png";
            case "image/webp" -> "proof.webp";
            default -> throw new IllegalArgumentException("Jenis berkas tidak didukung");
        };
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
}
