package com.taller.security.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;
import com.taller.security.dto.ServiceOrderDtos.FaultResponse;
import com.taller.security.dto.ServiceOrderDtos.PartResponse;
import com.taller.security.dto.ServiceOrderDtos.PhotoResponse;
import com.taller.security.dto.ServiceOrderDtos.QuoteLineResponse;
import com.taller.security.dto.ServiceOrderDtos.QuoteResponse;
import com.taller.security.dto.ServiceOrderDtos.ServiceOrderResponse;
import com.taller.security.dto.ServiceOrderDtos.InspectionResponse;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

/** Genera el documento unificado de recepción y cotización sin persistir PDFs. */
@Service
public class OrderPdfService {
    private static final Color PRIMARY = Color.decode("#4C1D95");
    private static final Color PALE = Color.decode("#F3F0FF");
    private static final Color STRIPE = Color.decode("#F5F5F5");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("America/Mexico_City"));
    private static final NumberFormat MXN = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-MX"));
    private static final BaseFont REGULAR = loadFont("/fonts/DejaVuSans.ttf");
    private static final BaseFont BOLD = loadFont("/fonts/DejaVuSans-Bold.ttf");
    private final FileStorageService files;

    public OrderPdfService(FileStorageService files) {
        this.files = files;
    }

    /** El comprobante siempre muestra la última cotización vigente, si existe. */
    public byte[] receipt(ServiceOrderResponse order) {
        QuoteResponse current = order.quotes().isEmpty() ? null : order.quotes().getFirst();
        return render(order, current);
    }

    public byte[] quote(ServiceOrderResponse order, QuoteResponse quote) {
        return render(order, quote);
    }

    private byte[] render(ServiceOrderResponse order, QuoteResponse quote) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.LETTER, 42, 42, 36, 40);
            PdfWriter writer = PdfWriter.getInstance(document, output);
            writer.setPageEvent(new Footer(order.folio()));
            document.open();
            addHeader(document, order, quote);
            addClientAndVehicle(document, order);
            addReception(document, order);
            addService(document, order);
            addChecklist(document, order);
            addQuote(document, order, quote);
            signatures(document, quote == null ? "Nombre y firma del cliente" : "Nombre y firma del cliente – Acepto la cotización", quote == null ? "Recibió" : "Recibió / " + safe(order.mechanicName()));
            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("No se pudo generar el PDF de la orden", exception);
        }
    }

    private void addHeader(Document document, ServiceOrderResponse order, QuoteResponse quote) throws Exception {
        PdfPTable table = new PdfPTable(new float[]{3, 2});
        table.setWidthPercentage(100);
        PdfPCell workshop = cell();
        PdfPTable identity = new PdfPTable(new float[]{.45f, 3.55f});
        identity.setWidthPercentage(100);
        PdfPCell initials = body(initials(order.workshopName()), Element.ALIGN_CENTER, PRIMARY);
        initials.setFixedHeight(42);
        initials.setVerticalAlignment(Element.ALIGN_MIDDLE);
        initials.setPhrase(new Phrase(initials(order.workshopName()), font(13, true, Color.WHITE)));
        identity.addCell(initials);
        PdfPCell details = cell();
        details.setBorder(0);
        details.addElement(text(order.workshopName(), 12, true, Color.BLACK));
        details.addElement(text(safe(order.workshopLegalName()) + " · RFC " + safe(order.workshopRfc()), 7.5f, false, Color.DARK_GRAY));
        details.addElement(text(address(order), 7.5f, false, Color.DARK_GRAY));
        details.addElement(text("Tel. " + safe(order.workshopPhone()) + " · " + safe(order.workshopEmail()), 7.5f, false, Color.DARK_GRAY));
        identity.addCell(details);
        workshop.addElement(identity);
        PdfPCell documentBox = cell();
        documentBox.setBorderColor(PRIMARY);
        documentBox.setBorderWidth(1.2f);
        documentBox.setBackgroundColor(PALE);
        documentBox.addElement(text("ORDEN DE SERVICIO Y COTIZACIÓN", 10, true, PRIMARY));
        documentBox.addElement(text("Folio: " + quoteFolio(order, quote), 13, true, Color.BLACK));
        documentBox.addElement(text("Versión: " + (quote == null ? "Pendiente" : "V" + quote.versionNumber()), 8, false, Color.DARK_GRAY));
        documentBox.addElement(text("Emisión: " + DATE.format(quote == null ? order.openedAt() : quote.createdAt()), 8, false, Color.DARK_GRAY));
        documentBox.addElement(text("Estado: " + (quote == null ? "Cotización pendiente" : quote.status()), 8, true, PRIMARY));
        documentBox.addElement(text("Vigencia: " + (quote == null ? "Cotización pendiente" : DATE.format(quote.validUntil())), 8, false, Color.DARK_GRAY));
        table.addCell(workshop);
        table.addCell(documentBox);
        document.add(table);
        document.add(space());
    }

    private void addClientAndVehicle(Document document, ServiceOrderResponse order) throws Exception {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        PdfPCell client = section("Cliente");
        client.addElement(text("Nombre: " + order.customerName(), 8.5f, false, Color.BLACK));
        client.addElement(text("Teléfono: " + safe(order.customerPhone()), 8.5f, false, Color.BLACK));
        client.addElement(text("Correo: " + safe(order.customerEmail()), 8.5f, false, Color.BLACK));
        PdfPCell vehicle = section("Vehículo");
        vehicle.addElement(text(order.vehicleLabel() + " · " + order.vehicleYear(), 8.5f, false, Color.BLACK));
        vehicle.addElement(text("Color: " + safe(order.vehicleColor()) + " · Placas: " + safe(order.vehiclePlate()), 8.5f, false, Color.BLACK));
        vehicle.addElement(text("VIN: " + safe(order.vehicleVin()) + " · Kilometraje: " + safe(order.receivedMileage()), 8.5f, false, Color.BLACK));
        table.addCell(client);
        table.addCell(vehicle);
        document.add(table);
        document.add(space());
    }

    private void addReception(Document document, ServiceOrderResponse order) throws Exception {
        document.add(text("Recepción", 11, true, PRIMARY));
        PdfPTable intake = new PdfPTable(2);
        intake.setWidthPercentage(100);
        intake.setSplitRows(true);
        row(intake, "Entrada", DATE.format(order.openedAt()));
        row(intake, "Entrega estimada", DATE.format(order.estimatedDeliveryAt()));
        row(intake, "Entrega real", order.deliveredAt() == null ? "Pendiente" : DATE.format(order.deliveredAt()));
        row(intake, "Gasolina", fuel(order.fuelLevel()));
        row(intake, "Gato / llanta de refacción", yesNo(order.hasJack()) + " / " + yesNo(order.hasSpareTire()));
        row(intake, "Desperfectos", damages(order) + "; " + safe(order.damageDetails()));
        row(intake, "Objetos recibidos", safe(order.belongings()));
        document.add(intake);
        addPhotos(document, order.photos());
        document.add(space());
    }

    private void addPhotos(Document document, List<PhotoResponse> photos) throws Exception {
        document.add(text("Fotografías de recepción", 9.5f, true, PRIMARY));
        if (photos.isEmpty()) {
            document.add(text("Sin fotografías registradas.", 8, false, Color.DARK_GRAY));
            return;
        }
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setSplitRows(true);
        for (int index = 0; index < photos.size(); index++) {
            table.addCell(photoCell(photos.get(index), index + 1));
        }
        if (photos.size() % 2 != 0) {
            table.addCell(cell());
        }
        document.add(table);
    }

    private PdfPCell photoCell(PhotoResponse photo, int number) {
        PdfPCell cell = cell();
        cell.setMinimumHeight(48);
        files.readStoredImage(photo.photoPath()).ifPresentOrElse(bytes -> {
            try {
                Image image = Image.getInstance(bytes);
                image.scaleToFit(180, 36);
                image.setAlignment(Element.ALIGN_CENTER);
                cell.addElement(image);
            } catch (Exception ignored) {
                cell.addElement(text("Fotografía " + number + " no disponible", 8, false, Color.DARK_GRAY));
            }
        }, () -> cell.addElement(text("Fotografía " + number + " no disponible", 8, false, Color.DARK_GRAY)));
        cell.addElement(text("Evidencia " + number + " · " + DATE.format(photo.createdAt()), 7, false, Color.DARK_GRAY));
        return cell;
    }

    private void addService(Document document, ServiceOrderResponse order) throws Exception {
        document.add(text("Servicio", 11, true, PRIMARY));
        PdfPTable service = new PdfPTable(1);
        service.setWidthPercentage(100);
        PdfPCell details = cell();
        details.addElement(text("Tipo: " + order.serviceType() + " · Técnico responsable: " + safe(order.mechanicName()), 8.5f, false, Color.BLACK));
        details.addElement(text("Falla reportada: " + order.reportedIssue(), 8.5f, false, Color.BLACK));
        details.addElement(text("Trabajo a realizar: " + order.workDescription(), 8.5f, false, Color.BLACK));
        String diagnosis = order.faults().isEmpty() ? "Pendiente de diagnóstico." : String.join(" · ", order.faults().stream().map(this::faultText).toList());
        details.addElement(text("Diagnóstico: " + diagnosis, 8.5f, false, Color.BLACK));
        service.addCell(details);
        document.add(service);
        document.add(space());
    }

    private void addQuote(Document document, ServiceOrderResponse order, QuoteResponse quote) throws Exception {
        document.add(text("Cotización", 11, true, PRIMARY));
        if (quote == null) {
            document.add(text("Cotización pendiente.", 9, false, Color.DARK_GRAY));
            document.add(space());
            return;
        }
        PdfPTable concepts = new PdfPTable(new float[]{.35f, 2.3f, .85f, .8f, .5f, .85f, .8f, .9f});
        concepts.setWidthPercentage(100);
        concepts.setSplitRows(true);
        for (String heading : new String[]{"#", "Descripción", "Tipo", "Proporciona", "Cant.", "Pieza", "M. obra", "Importe"}) {
            concepts.addCell(header(heading));
        }
        int index = 1;
        BigDecimal extraSubtotal = BigDecimal.ZERO;
        for (QuoteLineResponse line : quote.lines()) {
            Color background = index % 2 == 0 ? STRIPE : Color.WHITE;
            concepts.addCell(body(String.valueOf(index), Element.ALIGN_CENTER, background));
            concepts.addCell(body(line.description(), Element.ALIGN_LEFT, background));
            concepts.addCell(body(quoteType(line.lineType()), Element.ALIGN_LEFT, background));
            concepts.addCell(body(line.providedBy() == null ? "—" : title(line.providedBy()), Element.ALIGN_LEFT, background));
            concepts.addCell(body(line.quantity().stripTrailingZeros().toPlainString(), Element.ALIGN_RIGHT, background));
            concepts.addCell(body(money(line.unitPrice()), Element.ALIGN_RIGHT, background));
            concepts.addCell(body(line.laborUnitPrice() == null ? "—" : money(line.laborUnitPrice()), Element.ALIGN_RIGHT, background));
            concepts.addCell(body(money(line.lineTotal()), Element.ALIGN_RIGHT, background));
            if ("TRABAJO_EXTRA".equals(line.lineType())) extraSubtotal = extraSubtotal.add(line.lineTotal());
            index++;
        }
        document.add(concepts);
        document.add(text("Subtotal de trabajos extra: " + money(extraSubtotal), 8.5f, true, Color.DARK_GRAY));
        addQuoteNotesAndTotals(document, order, quote);
    }

    private void addChecklist(Document document, ServiceOrderResponse order) throws Exception {
        document.add(text("Checklist de diagnóstico", 11, true, PRIMARY));
        if (order.inspections().isEmpty()) {
            document.add(text("Checklist pendiente de diagnóstico.", 8.5f, false, Color.DARK_GRAY));
            document.add(space());
            return;
        }
        PdfPTable table = new PdfPTable(new float[]{1.3f, 1.1f, 3.1f});
        table.setWidthPercentage(100); table.setSplitRows(true);
        table.addCell(header("Punto")); table.addCell(header("Resultado")); table.addCell(header("Comentario"));
        int index = 0;
        for (InspectionResponse item : order.inspections()) {
            Color background = index++ % 2 == 0 ? Color.WHITE : STRIPE;
            table.addCell(body(inspectionName(item.code()), Element.ALIGN_LEFT, background));
            table.addCell(body(inspectionResult(item.result().name()), Element.ALIGN_LEFT, background));
            table.addCell(body(safe(item.comment()), Element.ALIGN_LEFT, background));
        }
        document.add(table);
        document.add(text("Hallazgos generales: " + safe(order.diagnosisSummary()), 8.5f, false, Color.BLACK));
        document.add(space());
    }

    private String inspectionName(String code) {
        return switch (code) { case "FRENOS" -> "Frenos"; case "BOLSAS_AIRE" -> "Bolsas de aire"; case "ACEITE_LIQUIDOS" -> "Aceite y líquidos"; case "LUCES" -> "Luces"; case "LLANTAS_ROTACION" -> "Llantas y rotación"; case "FILTRO_AIRE" -> "Filtro de aire"; case "BATERIA" -> "Batería"; case "SUSPENSION" -> "Suspensión"; default -> "Otros"; };
    }
    private String inspectionResult(String value) { return switch (value) { case "REQUIERE_ATENCION" -> "Requiere atención"; default -> title(value); }; }

    private void addQuoteNotesAndTotals(Document document, ServiceOrderResponse order, QuoteResponse quote) throws Exception {
        PdfPTable lower = new PdfPTable(new float[]{3, 1.35f});
        lower.setWidthPercentage(100);
        PdfPCell notes = section("Importe con letra y condiciones");
        notes.addElement(text(amountInWords(quote.total()), 8.5f, true, Color.BLACK));
        notes.addElement(text("Precios en MXN. Sujeto a disponibilidad de piezas. Vigencia: " + validDays(quote) + " día(s). El trabajo inicia al aprobar la cotización.", 7.5f, false, Color.DARK_GRAY));
        notes.addElement(text(pieceNote(order.parts()), 7.5f, false, Color.DARK_GRAY));
        PdfPCell totals = cell();
        PdfPTable table = new PdfPTable(new float[]{1.5f, 1});
        table.setWidthPercentage(100);
        total(table, "Subtotal", money(quote.subtotal()), false);
        total(table, "IVA 16%", money(quote.tax()), false);
        total(table, "Total MXN", money(quote.total()), true);
        totals.addElement(table);
        lower.addCell(notes);
        lower.addCell(totals);
        document.add(lower);
        document.add(space());
    }

    private void signatures(Document document, String left, String right) throws Exception {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.addCell(signature(left));
        table.addCell(signature(right));
        document.add(table);
    }

    private PdfPCell signature(String label) { PdfPCell cell = cell(); cell.setHorizontalAlignment(Element.ALIGN_CENTER); cell.setPaddingTop(18); cell.addElement(text("____________________________", 9, false, Color.BLACK)); cell.addElement(text(label, 7.5f, false, Color.DARK_GRAY)); return cell; }
    private PdfPCell section(String title) { PdfPCell cell = cell(); cell.setBorderColor(PRIMARY); cell.addElement(text(title, 9.5f, true, PRIMARY)); return cell; }
    private PdfPCell cell() { PdfPCell cell = new PdfPCell(); cell.setPadding(4); cell.setBorderColor(Color.LIGHT_GRAY); return cell; }
    private PdfPCell header(String value) { PdfPCell cell = body(value, Element.ALIGN_CENTER, PRIMARY); cell.setPhrase(new Phrase(value, font(7.5f, true, Color.WHITE))); return cell; }
    private PdfPCell body(String value, int align, Color background) { PdfPCell cell = new PdfPCell(new Phrase(value == null ? "" : value, font(7.5f, false, Color.BLACK))); cell.setPadding(2.5f); cell.setHorizontalAlignment(align); cell.setVerticalAlignment(Element.ALIGN_MIDDLE); cell.setBackgroundColor(background); cell.setBorderColor(Color.LIGHT_GRAY); return cell; }
    private void row(PdfPTable table, String label, String value) { table.addCell(body(label, Element.ALIGN_LEFT, PALE)); table.addCell(body(value, Element.ALIGN_LEFT, Color.WHITE)); }
    private void total(PdfPTable table, String label, String value, boolean highlighted) { Color color = highlighted ? PRIMARY : PALE; Color textColor = highlighted ? Color.WHITE : Color.BLACK; PdfPCell left = body(label, Element.ALIGN_RIGHT, color); PdfPCell right = body(value, Element.ALIGN_RIGHT, color); left.setPhrase(new Phrase(label, font(8.5f, true, textColor))); right.setPhrase(new Phrase(value, font(8.5f, true, textColor))); table.addCell(left); table.addCell(right); }
    private Paragraph text(String value, float size, boolean bold, Color color) { return new Paragraph(value == null ? "" : value, font(size, bold, color)); }
    private Paragraph space() { return new Paragraph(" ", font(4, false, Color.WHITE)); }
    private Font font(float size, boolean bold, Color color) { return new Font(bold ? BOLD : REGULAR, size, bold ? Font.BOLD : Font.NORMAL, color); }
    private static BaseFont loadFont(String resource) { try (InputStream input = OrderPdfService.class.getResourceAsStream(resource)) { return BaseFont.createFont(resource, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, input.readAllBytes(), null); } catch (Exception exception) { throw new IllegalStateException("No se pudo cargar la tipografía PDF", exception); } }
    private String quoteFolio(ServiceOrderResponse order, QuoteResponse quote) { return quote == null ? order.folio() : quote.folio(); }
    private String address(ServiceOrderResponse order) { return String.join(", ", order.workshopStreet(), order.workshopNeighborhood(), order.workshopMunicipality(), order.workshopState(), order.workshopPostalCode()); }
    private String faultText(FaultResponse fault) { return fault.description() + (fault.diagnosis() == null ? "" : ": " + fault.diagnosis()); }
    private String pieceNote(List<PartResponse> parts) { if (parts.isEmpty()) return "Piezas: sin piezas registradas."; return "Piezas: " + String.join(" · ", parts.stream().map(part -> part.description() + " (" + title(part.suppliedBy()) + (part.returnOldPart() ? ", devolver pieza retirada" : "") + ")").toList()); }
    private String damages(ServiceOrderResponse order) { StringBuilder value = new StringBuilder(); if (order.damageDents()) value.append("Golpes, "); if (order.damageScratches()) value.append("Rayones, "); if (order.damageBrokenGlass()) value.append("Cristal roto, "); if (order.damageDamagedHeadlight()) value.append("Faro dañado, "); if (order.damageOther()) value.append("Otros, "); return value.isEmpty() ? "Sin desperfectos marcados" : value.substring(0, value.length() - 2); }
    private String fuel(String value) { return switch (value) { case "CUARTO" -> "1/4"; case "MITAD" -> "1/2"; case "TRES_CUARTOS" -> "3/4"; case "LLENO" -> "Lleno"; default -> "Reserva"; }; }
    private String quoteType(String value) { return switch (value) { case "PIEZA", "REFACCION" -> "Pieza"; case "TRABAJO_EXTRA", "TRABAJO" -> "Trabajo extra"; default -> "Mano de obra"; }; }
    private String title(String value) { return value == null || value.isBlank() ? "—" : value.substring(0, 1).toUpperCase(Locale.ROOT) + value.substring(1).toLowerCase(Locale.ROOT); }
    private String yesNo(boolean value) { return value ? "Sí" : "No"; }
    private String safe(Object value) { return value == null || value.toString().isBlank() ? "Sin dato" : value.toString(); }
    private String money(BigDecimal value) { return MXN.format(value == null ? BigDecimal.ZERO : value); }
    private long validDays(QuoteResponse quote) { return Math.max(0, Duration.between(quote.createdAt(), quote.validUntil()).toDays()); }
    private String initials(String name) { return java.util.Arrays.stream(safe(name).split("\\s+")).filter(word -> !word.isBlank()).limit(2).map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT)).reduce("", String::concat); }
    private String amountInWords(BigDecimal amount) { BigDecimal normalized = amount.setScale(2, RoundingMode.HALF_UP); long pesos = normalized.longValue(); int cents = normalized.remainder(BigDecimal.ONE).movePointRight(2).abs().intValue(); return numberWords(pesos).toUpperCase(Locale.ROOT) + " PESOS " + String.format(Locale.ROOT, "%02d", cents) + "/100 M.N."; }
    private String numberWords(long value) { if (value == 0) return "cero"; if (value < 0) return "menos " + numberWords(-value); if (value < 20) return new String[]{"", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve", "diez", "once", "doce", "trece", "catorce", "quince", "dieciséis", "diecisiete", "dieciocho", "diecinueve"}[(int) value]; if (value < 30) return value == 20 ? "veinte" : "veinti" + numberWords(value - 20); if (value < 100) { String[] tens = {"", "", "", "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa"}; return tens[(int) value / 10] + (value % 10 == 0 ? "" : " y " + numberWords(value % 10)); } if (value < 1000) { String prefix = value == 100 ? "cien" : (value / 100 == 1 ? "ciento" : new String[]{"", "", "doscientos", "trescientos", "cuatrocientos", "quinientos", "seiscientos", "setecientos", "ochocientos", "novecientos"}[(int) value / 100]); return prefix + (value % 100 == 0 ? "" : " " + numberWords(value % 100)); } if (value < 1_000_000) return numberWords(value / 1000) + " mil" + (value % 1000 == 0 ? "" : " " + numberWords(value % 1000)); return numberWords(value / 1_000_000) + " millón" + (value % 1_000_000 == 0 ? "" : " " + numberWords(value % 1_000_000)); }

    private static final class Footer extends PdfPageEventHelper {
        private final String folio;
        private PdfTemplate totalPages;
        private Footer(String folio) { this.folio = folio; }
        @Override public void onOpenDocument(PdfWriter writer, Document document) { totalPages = writer.getDirectContent().createTemplate(24, 12); }
        @Override public void onEndPage(PdfWriter writer, Document document) { ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_LEFT, new Phrase(folio + " · Presupuesto, no es comprobante fiscal · Página " + writer.getPageNumber() + " de ", new Font(REGULAR, 7, Font.NORMAL, Color.GRAY)), document.left(), 28, 0); writer.getDirectContent().addTemplate(totalPages, document.right() - 10, 25); }
        @Override public void onCloseDocument(PdfWriter writer, Document document) { ColumnText.showTextAligned(totalPages, Element.ALIGN_LEFT, new Phrase(String.valueOf(writer.getPageNumber() - 1), new Font(REGULAR, 7, Font.NORMAL, Color.GRAY)), 0, 0, 0); }
    }
}
