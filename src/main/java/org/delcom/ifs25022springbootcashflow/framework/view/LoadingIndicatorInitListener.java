package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import com.vaadin.flow.server.communication.IndexHtmlResponse;
import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

public class LoadingIndicatorInitListener implements VaadinServiceInitListener {
    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(LoadingIndicatorInitListener::customizeIndexHtml);
        event.getSource().addUIInitListener(uiEvent -> {
            uiEvent.getUI().getLoadingIndicatorConfiguration()
                    .setFirstDelay(150);
            uiEvent.getUI().getLoadingIndicatorConfiguration()
                    .setSecondDelay(600);
            uiEvent.getUI().getLoadingIndicatorConfiguration()
                    .setThirdDelay(1500);
        });
    }

    static void customizeIndexHtml(IndexHtmlResponse response) {
        Document document = response.getDocument();
        Element html = document.selectFirst("html");
        if (html != null) {
            html.attr("lang", "id");
        }

        Element head = document.head();
        Element title = head.selectFirst("title");
        if (title == null || title.text().isBlank()) {
            if (title == null) {
                title = head.appendElement("title");
            }
            title.text("Cashflow - Pengelolaan Keuangan");
        }

        Element description = head.selectFirst("meta[name=description]");
        if (description == null) {
            description = head.appendElement("meta").attr("name", "description");
        }
        if (description.attr("content").isBlank()) {
            description.attr("content",
                    "Aplikasi pencatat transaksi keuangan pribadi Cashflow untuk mengelola pemasukan, pengeluaran, dan saldo.");
        }

        if (head.selectFirst("link[rel=preload][href=/styles.css][as=style]") == null) {
            head.appendElement("link")
                    .attr("rel", "preload")
                    .attr("href", "/styles.css")
                    .attr("as", "style");
        }
        if (head.selectFirst("style[data-cashflow-critical]") == null) {
            head.appendElement("style")
                    .attr("data-cashflow-critical", "true")
                    .appendText("html,body,#outlet{min-height:100%;margin:0}"
                            + "body{background:#f8fafc;color:#17223b}"
                            + "#outlet{min-height:100vh}"
                            + ".auth-card,.page-card{background:#fff}");
        }

        if (head.selectFirst("script[data-cashflow-landmarks]") == null) {
            Element landmarkScript = head.appendElement("script")
                    .attr("data-cashflow-landmarks", "true");
            landmarkScript.appendChild(new DataNode("document.addEventListener('DOMContentLoaded',()=>{"
                            + "const attach=()=>{const indicator=document.querySelector('vaadin-connection-indicator');"
                            + "const main=document.querySelector('main,[role=\"main\"]');"
                            + "if(indicator&&main&& !main.contains(indicator))main.append(indicator);};"
                            + "attach();new MutationObserver(attach).observe(document.body,"
                            + "{childList:true,subtree:true});});"));
        }

        VaadinResponse vaadinResponse = response.getVaadinResponse();
        vaadinResponse.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        vaadinResponse.setHeader("Pragma", "no-cache");
    }
}
