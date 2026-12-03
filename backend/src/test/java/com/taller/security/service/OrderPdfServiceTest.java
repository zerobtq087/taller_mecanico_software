package com.taller.security.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import com.taller.security.dto.ServiceOrderDtos.FaultResponse;
import com.taller.security.dto.ServiceOrderDtos.PartResponse;
import com.taller.security.dto.ServiceOrderDtos.PhotoResponse;
import com.taller.security.dto.ServiceOrderDtos.QuoteLineResponse;
import com.taller.security.dto.ServiceOrderDtos.QuoteResponse;
import com.taller.security.dto.ServiceOrderDtos.ServiceOrderResponse;
import com.taller.security.dto.ServiceOrderDtos.WorkResponse;
import com.taller.security.model.ServiceFaultStatus;
import com.taller.security.model.ServiceOrderStatus;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OrderPdfServiceTest {
    @TempDir
    Path storage;

    @Test
    void generatesReceptionAndQuotePdf() throws Exception {
        Instant now = Instant.parse("2026-12-01T18:00:00Z");
        BufferedImage image = new BufferedImage(160, 80, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, 0x4C1D95);
        ImageIO.write(image, "png", storage.resolve("foto-prueba.png").toFile());
        QuoteResponse quote = new QuoteResponse(1L, "OR-2026-000001-V1", 1, "APROBADA", null, "PORTAL", now, "Cliente de prueba", now.plusSeconds(86400), new BigDecimal("630.00"), new BigDecimal("100.80"), new BigDecimal("730.80"), now, List.of(
                new QuoteLineResponse(1L, "PIEZA", "Balatas delanteras", "TALLER", BigDecimal.ONE, new BigDecimal("100.00"), new BigDecimal("15.00"), new BigDecimal("115.00")),
                new QuoteLineResponse(2L, "PIEZA", "Aceite aportado", "CLIENTE", BigDecimal.ONE, BigDecimal.ZERO, new BigDecimal("15.00"), new BigDecimal("15.00")),
                new QuoteLineResponse(3L, "MANO_OBRA", "Cambio de balatas", null, BigDecimal.ONE, new BigDecimal("300.00"), null, new BigDecimal("300.00")),
                new QuoteLineResponse(4L, "TRABAJO_EXTRA", "Alineación", null, BigDecimal.ONE, new BigDecimal("200.00"), null, new BigDecimal("200.00"))
        ));
        ServiceOrderResponse order = new ServiceOrderResponse(1L, "OR-2026-000001", 1L, "Cliente de prueba", "7711234567", "cliente@example.test", 1L, "Marca Modelo ABC-123", "1FMSK8FH0PGB00001", "Azul", 2023, "Versión", "ABC-123", 1L, "Taller mecánico", "Taller Mecánico SA de CV", "TME010101AB1", "Calle 1", "Centro", "Tula", "Hidalgo", "42800", "7730000000", "taller@example.test", 2L, "Técnico de prueba", "Recepcionista", "Revisión", "REVISION", "NORMAL", 100, "MITAD", true, true, false, true, false, false, false, "Rayón leve", "Revisión y ajuste", "Sin objetos", "", "Sin hallazgos críticos", now.plusSeconds(86400), null, ServiceOrderStatus.COTIZADA, now, now, null, List.of(new WorkResponse(1L, "Alineación")), List.of(new PartResponse(1L, "Balatas delanteras", 1, "TALLER", true), new PartResponse(2L, "Aceite aportado", 1, "CLIENTE", false)), List.of(new PhotoResponse(1L, "foto-prueba.png", "Recepcionista", now)), List.of(new FaultResponse(1L, "Falla", "Diagnóstico", ServiceFaultStatus.DIAGNOSTICADA, "Técnico", now, now)), List.of(), List.of(quote));
        OrderPdfService service = new OrderPdfService(new FileStorageService(storage.toString(), ""));
        byte[] receipt = service.receipt(order);
        byte[] quotePdf = service.quote(order, quote);
        assertTrue(new String(receipt, 0, 4).startsWith("%PDF"));
        assertTrue(new String(quotePdf, 0, 4).startsWith("%PDF"));
        if (Boolean.getBoolean("writePdfExamples")) {
            Path examples = Path.of("..", "output", "pdf");
            Files.createDirectories(examples);
            Files.write(examples.resolve("ejemplo-comprobante-recepcion.pdf"), receipt);
            Files.write(examples.resolve("ejemplo-cotizacion.pdf"), quotePdf);
        }
    }
}
