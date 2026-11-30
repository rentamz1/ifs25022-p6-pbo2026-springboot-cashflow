package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

public class PageCard extends VerticalLayout {
    public PageCard(String title, Component... content) {
        addClassName("page-card");
        setPadding(true);
        setSpacing(true);
        Span heading = new Span(title);
        heading.addClassName("page-card-title");
        add(heading);
        add(content);
    }
}
