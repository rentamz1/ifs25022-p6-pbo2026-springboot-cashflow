package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;

public class LoadingIndicatorInitListener implements VaadinServiceInitListener {
    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiEvent -> {
            uiEvent.getUI().getLoadingIndicatorConfiguration()
                    .setFirstDelay(150);
            uiEvent.getUI().getLoadingIndicatorConfiguration()
                    .setSecondDelay(600);
            uiEvent.getUI().getLoadingIndicatorConfiguration()
                    .setThirdDelay(1500);
        });
    }
}
