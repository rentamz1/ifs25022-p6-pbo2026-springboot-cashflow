package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLayout;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25022springbootcashflow.domain.entity.User;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25022springbootcashflow.framework.auth.AuthSession;

public class MainLayout extends AppLayout implements RouterLayout, BeforeEnterObserver {
    private final IUserRepository userRepository;
    private final Avatar avatar = new Avatar();
    private final Span userName = new Span();
    private final Span userRole = new Span();

    public MainLayout(IUserRepository userRepository) {
        this.userRepository = userRepository;
        Icon mark = VaadinIcon.WALLET.create();
        mark.addClassName("brand-mark");
        mark.getElement().setAttribute("aria-hidden", "true");
        H1 title = new H1("Cashflow");
        title.addClassName("app-title");
        Span subtitle = new Span("Keuangan lebih tertata");
        subtitle.addClassName("app-subtitle");
        VerticalLayout brandCopy = new VerticalLayout(title, subtitle);
        brandCopy.setPadding(false);
        brandCopy.setSpacing(false);
        HorizontalLayout header = new HorizontalLayout(mark, brandCopy);
        header.addClassName("app-navbar");
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.expand(brandCopy);
        User current = AuthSession.currentUser(userRepository);
        if (current != null) {
            avatar.addClassName("nav-avatar");
            userName.addClassName("nav-user-name");
            userRole.addClassName("nav-user-role");
            VerticalLayout userCopy = new VerticalLayout(userName, userRole);
            userCopy.addClassName("nav-user-copy");
            userCopy.setPadding(false);
            userCopy.setSpacing(false);
            HorizontalLayout userBadge = new HorizontalLayout(avatar, userCopy);
            userBadge.addClassName("nav-user");
            userBadge.setAlignItems(FlexComponent.Alignment.CENTER);
            ContextMenu menu = new ContextMenu(userBadge);
            menu.setOpenOnClick(true);
            menu.addItem("Profil", event ->
                    getUI().ifPresent(ui -> ui.navigate(ProfileView.class)));
            menu.addItem("Keluar", event -> {
                AuthSession.logout();
                getUI().ifPresent(ui -> ui.navigate(LoginView.class));
            });
            refreshUserProfile(current);
            header.add(userBadge);
        }
        DrawerToggle drawerToggle = new DrawerToggle();
        drawerToggle.getElement().setAttribute("aria-label", "Buka atau tutup menu navigasi");
        header.addComponentAsFirst(drawerToggle);
        Header navbarHeader = new Header(header);
        addToNavbar(navbarHeader);
        // Landmark "navigation": judul bagian dan semua tautan menu berada di dalam <nav>
        Nav navigation = new Nav();
        navigation.addClassName("nav-menu");
        navigation.getElement().setAttribute("aria-label", "Navigasi utama");
        Span sectionTitle = new Span("MENU UTAMA");
        sectionTitle.addClassName("nav-section-title");
        navigation.add(sectionTitle);
        navigation.add(navLink("Beranda", FinanceView.class));
        navigation.add(navLink("Profil", ProfileView.class));
        if (current != null && current.isAdmin()) {
            navigation.add(navLink("Pengguna", UsersView.class));
            navigation.add(navLink("Transaksi Pengguna", UserTransactionsView.class));
        }
        addToDrawer(navigation);
    }

    public void refreshUserProfile(User user) {
        String displayName = user.getFullName() == null || user.getFullName().isBlank()
                ? user.getUsername() : user.getFullName();
        userName.setText(displayName);
        userRole.setText(user.isAdmin() ? "Administrator" : "Pengguna");
        avatar.setName(displayName);
        avatar.setImage(user.getPhotoPath() == null || user.getPhotoPath().isBlank()
                ? "" : "/uploads/" + user.getPhotoPath());
    }

    @Override
    public void setContent(Component content) {
        super.setContent(new Main(content));
    }

    private RouterLink navLink(String label, Class<? extends com.vaadin.flow.component.Component> target) {
        RouterLink link = new RouterLink(label, target);
        link.addClassName("nav-link");
        return link;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.currentUser(userRepository) == null) {
            event.forwardTo(LoginView.class);
        }
    }
}
