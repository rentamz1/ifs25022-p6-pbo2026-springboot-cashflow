package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;

public final class GridStyles {
    private GridStyles() {
    }

    public static <T> void apply(Grid<T> grid) {
        grid.addClassName("cashflow-grid");
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
    }

    public static <T> void fill(Grid<T> grid) {
        apply(grid);
        grid.setSizeFull();
        grid.setMinHeight("280px");
    }

    public static <T> void fixed(Grid<T> grid, String height) {
        apply(grid);
        grid.setHeight(height);
    }
}
