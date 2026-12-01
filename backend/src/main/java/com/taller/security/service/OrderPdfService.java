package com.taller.security.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.taller.security.dto.ServiceOrderDtos.*;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Service;

/** Genera comprobantes bajo demanda; no persiste documentos ni datos en disco. */
@Service
public class OrderPdfService {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("America/Mexico_City"));
    public byte[] receipt(ServiceOrderResponse o) { return render(o, null); }
    public byte[] quote(ServiceOrderResponse o, QuoteResponse q) { return render(o, q); }
    private byte[] render(ServiceOrderResponse o, QuoteResponse q) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc=new Document(PageSize.LETTER,42,42,42,42); PdfWriter.getInstance(doc,out); doc.open();
            Font title=FontFactory.getFont(FontFactory.HELVETICA_BOLD,18,Color.decode("#4c1d95")); Font sub=FontFactory.getFont(FontFactory.HELVETICA_BOLD,11);
            doc.add(new Paragraph(q==null?"COMPROBANTE DE RECEPCIÓN":"COTIZACIÓN",title)); doc.add(new Paragraph("Taller mecánico · Orden: "+o.folio(),sub));
            if(q!=null) doc.add(new Paragraph("Cotización: "+q.folio()+" · Versión "+q.versionNumber()+" · Vigencia: "+DATE.format(q.validUntil())));
            doc.add(new Paragraph("Fecha: "+DATE.format(o.openedAt()))); doc.add(Chunk.NEWLINE);
            table(doc,new String[]{"Cliente","Vehículo","Taller"},new String[]{o.customerName()+"\n"+o.customerPhone()+" · "+o.customerEmail(),o.vehicleLabel()+"\nVIN: "+o.vehicleVin()+" · "+o.vehicleColor(),o.workshopName()});
            doc.add(new Paragraph("Reporte del cliente: "+o.reportedIssue(),sub)); doc.add(new Paragraph("Servicio: "+o.serviceType()+" · Prioridad: "+o.priority()));
            if(q==null){doc.add(new Paragraph("Recepción",sub));doc.add(new Paragraph("Kilometraje: "+(o.receivedMileage()==null?"Sin dato":o.receivedMileage())+" · Gasolina: "+safe(o.fuelLevel())));doc.add(new Paragraph("Golpes/rayones: "+safe(o.vehicleCondition())));doc.add(new Paragraph("Objetos en vehículo: "+safe(o.belongings())));doc.add(new Paragraph("Observaciones: "+safe(o.generalNotes())));doc.add(new Paragraph("Trabajos solicitados",sub));for(WorkResponse w:o.works())doc.add(new Paragraph("• "+w.description()));doc.add(Chunk.NEWLINE);doc.add(new Paragraph("Firma del cliente: __________________________________________"));}
            else {doc.add(new Paragraph("Fallas encontradas",sub));for(FaultResponse f:o.faults())doc.add(new Paragraph("• "+f.description()+": "+safe(f.diagnosis())));PdfPTable t=new PdfPTable(new float[]{1,4,1,2,2});t.setWidthPercentage(100);for(String h:new String[]{"Tipo","Concepto","Cant.","P. unitario","Importe"})t.addCell(head(h));for(QuoteLineResponse l:q.lines()){t.addCell(l.lineType());t.addCell(l.description());t.addCell(l.quantity().toPlainString());t.addCell(money(l.unitPrice()));t.addCell(money(l.lineTotal()));}doc.add(t);doc.add(new Paragraph("Subtotal: "+money(q.subtotal())+"\nIVA (16%): "+money(q.tax())+"\nTotal: "+money(q.total()),sub));doc.add(Chunk.NEWLINE);doc.add(new Paragraph("Firma de aceptación del cliente: ______________________________"));}
            doc.close(); return out.toByteArray();
        } catch(Exception e){throw new IllegalStateException("No se pudo generar el PDF de la orden",e);}
    }
    private void table(Document d,String[] h,String[] v)throws DocumentException{PdfPTable t=new PdfPTable(h.length);t.setWidthPercentage(100);for(String x:h)t.addCell(head(x));for(String x:v)t.addCell(x);d.add(t);d.add(Chunk.NEWLINE);} private PdfPCell head(String x){PdfPCell c=new PdfPCell(new Phrase(x));c.setBackgroundColor(Color.decode("#ede9fe"));return c;} private String safe(String s){return s==null||s.isBlank()?"Sin dato":s;} private String money(BigDecimal n){return "$"+n.setScale(2).toPlainString();}
}
