package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;

public final class ProofThumbnail {
    private ProofThumbnail() {
    }

    public static Component create(String proofPath) {
        if (proofPath == null || proofPath.isBlank()) {
            Span empty = new Span("-");
            empty.addClassName("proof-empty");
            return empty;
        }
        String source = "/uploads/" + proofPath;
        Image image = new Image(source, "Bukti transaksi");
        image.setAlt("Bukti transaksi");
        image.addClassName("proof-thumbnail");
        Button preview = new Button(image, event -> new ImagePreviewDialog(source).open());
        preview.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        preview.addClassName("proof-thumbnail-button");
        preview.getElement().setAttribute("aria-label", "Perbesar bukti transaksi");
        preview.getElement().setAttribute("title", "Klik untuk memperbesar bukti");
        return preview;
    }
}
