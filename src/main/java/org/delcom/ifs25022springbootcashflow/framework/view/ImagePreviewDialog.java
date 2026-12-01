package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

public class ImagePreviewDialog extends Dialog {
    private final Image image;
    private boolean enlarged;

    public ImagePreviewDialog(String src) {
        setWidth("720px");
        setHeaderTitle("Pratinjau Bukti");
        Span badge = new Span("BUKTI");
        badge.addClassName("dialog-badge");
        getHeader().add(badge);

        image = new Image(src, "Bukti transaksi");
        image.setAlt("Bukti transaksi");
        image.setWidth("100%");
        image.getStyle().set("max-height", "65vh").set("object-fit", "contain");
        image.getStyle().set("cursor", "pointer");
        image.addClickListener(event -> toggleScale());

        VerticalLayout content = new VerticalLayout(image);
        content.setAlignItems(FlexComponent.Alignment.CENTER);
        add(content);

        Button shrink = new Button("Perkecil", event -> setScale(false));
        Button enlarge = new Button("Perbesar", event -> setScale(true));
        Button close = new Button("Tutup", event -> close());
        close.addThemeNames("primary");
        HorizontalLayout footer = new HorizontalLayout(shrink, enlarge, close);
        footer.setWidthFull();
        footer.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        footer.addClassName("modal-footer");
        getFooter().add(footer);
    }

    private void toggleScale() {
        setScale(!enlarged);
    }

    private void setScale(boolean enlarged) {
        this.enlarged = enlarged;
        image.getStyle().set("transform", enlarged ? "scale(1.8)" : "scale(1.0)");
    }
}

