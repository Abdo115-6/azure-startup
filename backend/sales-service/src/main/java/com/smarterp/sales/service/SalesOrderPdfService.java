package com.smarterp.sales.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.smarterp.sales.dto.SalesOrderDto;
import com.smarterp.sales.dto.SalesOrderLineDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;

@Service
@RequiredArgsConstructor
public class SalesOrderPdfService {

    private final SalesOrderService salesOrderService;

    public byte[] generateOrderPdf(Long orderId) {
        SalesOrderDto order = salesOrderService.getOrderDetail(orderId);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, output);
            document.open();
            document.add(new Paragraph("SmartERP — Facture / ordre #" + order.getId()));
            document.add(new Paragraph("Statut : " + order.getStatus()));
            document.add(new Paragraph("Date : " + order.getOrderDate()));
            document.add(new Paragraph("Client : " + (order.getPartnerName() == null ? "N/A" : order.getPartnerName())));

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            addCell(table, "Produit", true);
            addCell(table, "SKU", true);
            addCell(table, "Quantité", true);
            addCell(table, "Prix", true);
            addCell(table, "Sous-total", true);
            for (SalesOrderLineDto line : order.getLines()) {
                addCell(table, line.getProductName() == null ? "Produit #" + line.getProductId() : line.getProductName(), false);
                addCell(table, line.getProductSku() == null ? "-" : line.getProductSku(), false);
                addCell(table, String.valueOf(line.getQuantity()), false);
                addCell(table, String.valueOf(line.getUnitPrice()), false);
                addCell(table, String.valueOf(line.getSubtotal()), false);
            }
            document.add(table);
            document.add(new Paragraph("Montant total : " + order.getTotalAmount()));
            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Impossible de générer le PDF de la commande", exception);
        }
    }

    private void addCell(PdfPTable table, String value, boolean header) {
        PdfPCell cell = new PdfPCell(new Phrase(value));
        if (header) {
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        }
        table.addCell(cell);
    }
}
