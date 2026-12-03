package com.smilezevil.hotelbooking.report;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.FontStyle;
import com.openhtmltopdf.outputdevice.helper.ExternalResourceControlPriority;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.smilezevil.hotelbooking.exception.ReportGenerationException;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import freemarker.template.TemplateExceptionHandler;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.util.Map;
import java.util.TimeZone;

@Component
public class PdfRenderer {

    static final String TEMPLATES = "/reports";

    private final Configuration freemarker;
    private final ReportFonts fonts;

    public PdfRenderer(DocumentProperties properties, ReportFonts fonts) {
        this.freemarker = freemarker(properties);
        this.fonts = fonts;
    }

    public byte[] render(String templateName, String modelName, Object model) {
        String html = html(templateName, Map.of(modelName, model));
        return pdf(templateName, html);
    }

    String html(String templateName, Map<String, Object> model) {
        try {
            Template template = freemarker.getTemplate(templateName);
            StringWriter out = new StringWriter();
            template.process(model, out);
            return out.toString();
        } catch (IOException | TemplateException e) {
            throw new ReportGenerationException("Не вдалося підготувати документ за шаблоном " + templateName, e);
        }
    }

    byte[] pdf(String templateName, String html) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFont(fonts::regular, ReportFonts.FAMILY, 400, FontStyle.NORMAL, true);
            builder.useFont(fonts::bold, ReportFonts.FAMILY, 700, FontStyle.NORMAL, true);
            builder.useExternalResourceAccessControl((uri, type) -> false,
                    ExternalResourceControlPriority.RUN_BEFORE_RESOLVING_URI);
            builder.useExternalResourceAccessControl((uri, type) -> false,
                    ExternalResourceControlPriority.RUN_AFTER_RESOLVING_URI);
            builder.withProducer("hotel-booking");
            builder.withHtmlContent(html, null);
            builder.toStream(out);
            builder.run();
        } catch (Exception e) {
            throw new ReportGenerationException("Не вдалося перетворити документ " + templateName + " на PDF", e);
        }
        return out.toByteArray();
    }

    private static Configuration freemarker(DocumentProperties properties) {
        Configuration configuration = new Configuration(Configuration.VERSION_2_3_35);
        configuration.setClassForTemplateLoading(PdfRenderer.class, TEMPLATES);
        configuration.setDefaultEncoding("UTF-8");
        configuration.setLocale(properties.locale());
        configuration.setTimeZone(TimeZone.getTimeZone(properties.zone()));
        configuration.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        configuration.setLogTemplateExceptions(false);
        configuration.setWrapUncheckedExceptions(true);
        configuration.setFallbackOnNullLoopVariable(false);
        return configuration;
    }
}