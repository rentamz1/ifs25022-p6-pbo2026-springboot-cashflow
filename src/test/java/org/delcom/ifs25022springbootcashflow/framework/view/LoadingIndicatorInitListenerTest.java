package org.delcom.ifs25022springbootcashflow.framework.view;

import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.communication.IndexHtmlResponse;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class LoadingIndicatorInitListenerTest {
    @Test
    void addsLocalizedMetadataAndCacheHeadersToBootstrapHtml() {
        Document document = Jsoup.parse(
                "<!doctype html><html><head></head><body><div id=\"outlet\"></div></body></html>");
        VaadinResponse vaadinResponse = mock(VaadinResponse.class);
        IndexHtmlResponse response = new IndexHtmlResponse(
                mock(VaadinRequest.class), vaadinResponse, document);

        LoadingIndicatorInitListener.customizeIndexHtml(response);

        assertEquals("id", document.selectFirst("html").attr("lang"));
        assertEquals("Cashflow - Pengelolaan Keuangan",
                document.selectFirst("title").text());
        assertEquals("Aplikasi pencatat transaksi keuangan pribadi Cashflow untuk mengelola pemasukan, pengeluaran, dan saldo.",
                document.selectFirst("meta[name=description]").attr("content"));
        assertNotNull(document.selectFirst("link[rel=preload][href=/styles.css][as=style]"));
        assertNotNull(document.selectFirst("style[data-cashflow-critical]"));
        assertTrue(document.selectFirst("script[data-cashflow-landmarks]")
                .data().contains("&&"));
        verify(vaadinResponse).setHeader(
                "Cache-Control", "no-cache, no-store, must-revalidate");
        verify(vaadinResponse).setHeader("Pragma", "no-cache");
    }

    @Test
    void preservesExistingMetadataAndDoesNotDuplicateBootstrapHints() {
        Document document = Jsoup.parse("""
                <!doctype html><html lang="en"><head>
                <title>Old title</title><meta name="description" content="Old description">
                <link rel="preload" href="/styles.css" as="style">
                <style data-cashflow-critical="true">old</style>
                </head><body></body></html>
                """);
        IndexHtmlResponse response = new IndexHtmlResponse(
                mock(VaadinRequest.class), mock(VaadinResponse.class), document);

        LoadingIndicatorInitListener.customizeIndexHtml(response);

        assertEquals(1, document.select("title").size());
        assertEquals("Old title", document.selectFirst("title").text());
        assertEquals(1, document.select("meta[name=description]").size());
        assertEquals("Old description",
                document.selectFirst("meta[name=description]").attr("content"));
        assertEquals(1, document.select("link[rel=preload][href=/styles.css][as=style]").size());
        assertEquals(1, document.select("style[data-cashflow-critical]").size());
    }
}
