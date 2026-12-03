package edu.sge.facturacion;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** Genera el RECIBO DE PAGO en PDF con la librería OpenPDF. */
@Component
public class ReciboPdf {

    private static final DecimalFormat DINERO = new DecimalFormat("RD$ #,##0.00");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a");
    private static final Color AZUL = new Color(25, 64, 120);

    private final EstudianteCliente estudiantes;

    public ReciboPdf(EstudianteCliente estudiantes) {
        this.estudiantes = estudiantes;
    }

    public byte[] generar(Map<String, Object> recibo, List<Map<String, Object>> detalle) {
        // Nombre y matrícula del estudiante (vienen de OTRO microservicio)
        String estudiante = "Estudiante #" + recibo.get("estudianteId");
        try {
            Map<String, Object> e = estudiantes.estudiante((Integer) recibo.get("estudianteId"));
            estudiante = e.get("nombre") + " " + e.get("apellido") + "  -  Matrícula " + e.get("matricula");
        } catch (Exception ignorar) {
            // si estudiante-service no responde, el recibo sale igual con el id
        }

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.LETTER, 50, 50, 50, 50);
        PdfWriter.getInstance(doc, salida);
        doc.open();

        Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, AZUL);
        Font negrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
        Font normal = FontFactory.getFont(FontFactory.HELVETICA, 11);
        Font blanco = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);

        doc.add(new Paragraph("Sistema de Gestión Estudiantil", titulo));
        doc.add(new Paragraph("RECIBO DE PAGO  " + recibo.get("numero"), negrita));
        doc.add(new Paragraph(" "));

        PdfPTable datos = new PdfPTable(new float[]{1.2f, 3f});
        datos.setWidthPercentage(100);
        fila(datos, "Fecha:", ((LocalDateTime) recibo.get("fecha")).format(FECHA), negrita, normal);
        fila(datos, "Estudiante:", estudiante, negrita, normal);
        fila(datos, "Factura:", recibo.get("facturaNumero") + " - " + recibo.get("facturaDescripcion"), negrita, normal);
        fila(datos, "Método de pago:", recibo.get("metodo") + (recibo.get("referencia") != null ? " (Ref. " + recibo.get("referencia") + ")" : ""), negrita, normal);
        doc.add(datos);
        doc.add(new Paragraph(" "));

        PdfPTable tabla = new PdfPTable(new float[]{4f, 1f, 1.6f, 1.6f});
        tabla.setWidthPercentage(100);
        for (String h : new String[]{"Descripción", "Cant.", "Precio", "Subtotal"}) {
            PdfPCell c = new PdfPCell(new Phrase(h, blanco));
            c.setBackgroundColor(AZUL);
            c.setPadding(6);
            tabla.addCell(c);
        }
        for (Map<String, Object> d : detalle) {
            tabla.addCell(celda(String.valueOf(d.get("descripcion")), normal, Element.ALIGN_LEFT));
            tabla.addCell(celda(String.valueOf(d.get("cantidad")), normal, Element.ALIGN_CENTER));
            tabla.addCell(celda(DINERO.format(d.get("precioUnitario")), normal, Element.ALIGN_RIGHT));
            tabla.addCell(celda(DINERO.format(d.get("subtotal")), normal, Element.ALIGN_RIGHT));
        }
        doc.add(tabla);
        doc.add(new Paragraph(" "));

        PdfPTable totales = new PdfPTable(new float[]{3f, 1.6f});
        totales.setWidthPercentage(60);
        totales.setHorizontalAlignment(Element.ALIGN_RIGHT);
        total(totales, "Total factura", DINERO.format(recibo.get("facturaTotal")), normal);
        total(totales, "MONTO PAGADO", DINERO.format(recibo.get("monto")), negrita);
        total(totales, "Balance restante", DINERO.format(recibo.get("balanceRestante")), normal);
        doc.add(totales);

        doc.add(new Paragraph(" "));
        Paragraph pie = new Paragraph("Estado de la factura: " + recibo.get("facturaEstado")
                + ".  Este recibo fue generado electrónicamente.", FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9, Color.GRAY));
        doc.add(pie);
        doc.close();
        return salida.toByteArray();
    }

    private static void fila(PdfPTable t, String etiqueta, String valor, Font fe, Font fv) {
        PdfPCell a = new PdfPCell(new Phrase(etiqueta, fe));
        PdfPCell b = new PdfPCell(new Phrase(valor, fv));
        a.setBorder(Rectangle.NO_BORDER);
        b.setBorder(Rectangle.NO_BORDER);
        a.setPadding(3);
        b.setPadding(3);
        t.addCell(a);
        t.addCell(b);
    }

    private static PdfPCell celda(String texto, Font f, int alineacion) {
        PdfPCell c = new PdfPCell(new Phrase(texto, f));
        c.setHorizontalAlignment(alineacion);
        c.setPadding(5);
        return c;
    }

    private static void total(PdfPTable t, String etiqueta, String valor, Font f) {
        PdfPCell a = celda(etiqueta, f, Element.ALIGN_LEFT);
        PdfPCell b = celda(valor, f, Element.ALIGN_RIGHT);
        t.addCell(a);
        t.addCell(b);
    }
}
