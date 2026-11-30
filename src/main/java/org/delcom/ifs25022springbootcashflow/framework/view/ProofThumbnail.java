package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.component.Component;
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
        image.addClassName("proof-thumbnail");
        image.getElement().setAttribute("title", "Klik untuk memperbesar bukti");
        image.addClickListener(event -> new ImagePreviewDialog(source).open());
        return image;
    }
}
