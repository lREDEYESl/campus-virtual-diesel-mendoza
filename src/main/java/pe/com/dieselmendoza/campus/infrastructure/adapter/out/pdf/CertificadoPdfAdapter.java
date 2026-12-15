package pe.com.dieselmendoza.campus.infrastructure.adapter.out.pdf;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.model.DatosCertificado;
import pe.com.dieselmendoza.campus.domain.port.out.GeneradorCertificadoPort;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import javax.imageio.ImageIO;

@Service
public class CertificadoPdfAdapter implements GeneradorCertificadoPort {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color MARINO = new Color(0x0F, 0x17, 0x2A);
    private static final Color AZUL = new Color(0x1E, 0x56, 0xA0);
    private static final Color ROJO = new Color(0xE3, 0x1E, 0x24);
    private static final String LOGO = "logo-diesel-mendoza.png";

    private final String urlBase;

    public CertificadoPdfAdapter(@Value("${app.base-url:http://localhost:8080}") String urlBase) {
        this.urlBase = urlBase.replaceAll("/+$", "");
    }

    @Override
    public byte[] generar(DatosCertificado constancia) {
        String verificacion = urlBase + "/verificar/" + constancia.codigoVerificacion();
        try {
            byte[] qr = qr(verificacion);
            return documento(constancia, verificacion, qr);
        } catch (IOException | WriterException ex) {
            throw new IllegalStateException("No se pudo generar el certificado PDF.", ex);
        }
    }

    private static byte[] qr(String url) throws WriterException, IOException {
        BitMatrix matriz = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 220, 220);
        BufferedImage imagen = MatrixToImageWriter.toBufferedImage(matriz);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(imagen, "PNG", png);
        return png.toByteArray();
    }

    private static byte[] documento(DatosCertificado constancia, String verificacion, byte[] qr) throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4.rotate(), 52, 52, 48, 46);
        PdfWriter escritor = PdfWriter.getInstance(documento, salida);
        documento.open();
        marco(escritor);
        Image logo = logo();
        if (logo != null) {
            logo.scaleToFit(300, 56);
            logo.setSpacingAfter(4);
            logo.setAlignment(Element.ALIGN_CENTER);
            documento.add(logo);
        }
        documento.add(parrafo("DIESEL MENDOZA S.A.C. - CAMPUS VIRTUAL ESPECIALIZADO HUANCAYO", 13, Font.BOLD, MARINO, Element.ALIGN_CENTER, 0));
        documento.add(parrafo("LABORATORIO DIESEL MENDOZA - HUANCAYO", 10, Font.BOLD, AZUL, Element.ALIGN_CENTER, 4));
        documento.add(linea());
        documento.add(parrafo("CERTIFICADO DE COMPETENCIA TÉCNICA", 20, Font.BOLD, MARINO, Element.ALIGN_CENTER, 14));
        documento.add(parrafo("El Laboratorio Diesel Mendoza certifica que el colaborador", 11, Font.NORMAL, new Color(51, 65, 85), Element.ALIGN_CENTER, 8));
        documento.add(parrafo(constancia.nombreColaborador(), 18, Font.BOLD, MARINO, Element.ALIGN_CENTER, 2));
        documento.add(parrafo(
                "DNI/CE " + constancia.documento() + "  ·  Área: " + constancia.puesto(),
                11, Font.NORMAL, new Color(51, 65, 85), Element.ALIGN_CENTER, 8));
        documento.add(parrafo(
                "ha aprobado satisfactoriamente el programa de capacitación técnica:",
                11, Font.NORMAL, new Color(51, 65, 85), Element.ALIGN_CENTER, 6));
        documento.add(parrafo(constancia.cursoNombre(), 14, Font.BOLD, AZUL, Element.ALIGN_CENTER, 4));
        documento.add(parrafo(
                constancia.cursoCodigo() + " - " + constancia.cursoNivel(),
                11, Font.BOLD, MARINO, Element.ALIGN_CENTER, 10));

        PdfPTable pie = new PdfPTable(new float[]{3.2f, 1.3f});
        pie.setWidthPercentage(100);
        pie.addCell(datos(constancia));
        pie.addCell(qrCelda(qr, constancia.codigoVerificacion(), verificacion));
        documento.add(pie);
        documento.close();
        return salida.toByteArray();
    }

    private static Image logo() {
        try (java.io.InputStream entrada = new org.springframework.core.io.ClassPathResource(LOGO).getInputStream()) {
            return Image.getInstance(entrada.readAllBytes());
        } catch (IOException | com.lowagie.text.BadElementException ex) {
            return null;
        }
    }

    private static PdfPCell datos(DatosCertificado constancia) {
        boolean vigente = constancia.vigente();
        PdfPCell celda = new PdfPCell();
        celda.setBorder(0);
        celda.setPadding(6);
        celda.addElement(parrafo("Fecha de emisión: " + constancia.fechaEmision().format(FECHA), 10, Font.NORMAL, MARINO, Element.ALIGN_LEFT, 2));
        String vencimiento = constancia.fechaVencimiento() == null ? "Sin vencimiento" : constancia.fechaVencimiento().format(FECHA);
        celda.addElement(parrafo("Fecha de vencimiento: " + vencimiento, 10, Font.NORMAL, MARINO, Element.ALIGN_LEFT, 2));
        celda.addElement(parrafo("Estado: " + (vigente ? "VIGENTE" : "VENCIDA"), 12, Font.BOLD, vigente ? new Color(21, 128, 61) : ROJO, Element.ALIGN_LEFT, 8));
        celda.addElement(parrafo("_______________________________", 11, Font.NORMAL, MARINO, Element.ALIGN_LEFT, 10));
        celda.addElement(parrafo("Ing. Carlos Mendoza - Jefatura de Laboratorio y Taller Huancayo", 10, Font.BOLD, MARINO, Element.ALIGN_LEFT, 0));
        return celda;
    }

    private static PdfPCell qrCelda(byte[] png, String codigo, String verificacion) throws IOException {
        Image imagen = Image.getInstance(png);
        imagen.scaleAbsolute(118, 118);
        PdfPCell celda = new PdfPCell();
        celda.setBorder(0);
        celda.setHorizontalAlignment(Element.ALIGN_CENTER);
        celda.setPadding(4);
        celda.addElement(imagen);
        celda.addElement(parrafo(codigo, 9, Font.BOLD, MARINO, Element.ALIGN_CENTER, 4));
        celda.addElement(parrafo(verificacion, 7, Font.NORMAL, new Color(71, 85, 105), Element.ALIGN_CENTER, 0));
        return celda;
    }

    private static Paragraph parrafo(String texto, int tamano, int estilo, Color color, int alineacion, float espacioAntes) {
        Font fuente = new Font(Font.HELVETICA, tamano, estilo, color);
        Paragraph parrafo = new Paragraph(texto, fuente);
        parrafo.setAlignment(alineacion);
        parrafo.setSpacingBefore(espacioAntes);
        return parrafo;
    }

    private static PdfPTable linea() {
        PdfPTable tabla = new PdfPTable(1);
        tabla.setWidthPercentage(100);
        PdfPCell celda = new PdfPCell(new Phrase(""));
        celda.setFixedHeight(4f);
        celda.setBackgroundColor(ROJO);
        celda.setBorder(0);
        tabla.addCell(celda);
        tabla.setSpacingBefore(8f);
        tabla.setSpacingAfter(4f);
        return tabla;
    }

    private static void marco(PdfWriter escritor) {
        PdfContentByte lienzo = escritor.getDirectContent();
        float ancho = PageSize.A4.rotate().getWidth();
        float alto = PageSize.A4.rotate().getHeight();
        lienzo.setColorStroke(AZUL);
        lienzo.setLineWidth(10f);
        lienzo.rectangle(14, 14, ancho - 28, alto - 28);
        lienzo.stroke();
        lienzo.setColorStroke(ROJO);
        lienzo.setLineWidth(2.5f);
        lienzo.rectangle(24, 24, ancho - 48, alto - 48);
        lienzo.stroke();
    }
}
