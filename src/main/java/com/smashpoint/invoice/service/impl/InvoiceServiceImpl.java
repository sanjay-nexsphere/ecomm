package com.smashpoint.invoice.service.impl;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.smashpoint.common.ApiException;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.invoice.service.*;
import com.smashpoint.invoice.service.InvoiceService;
import com.smashpoint.order.beans.InvoiceDownload;
import com.smashpoint.order.entities.AddressSnapshot;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.payment.entities.PaymentMethod;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InvoiceServiceImpl implements InvoiceService {

    private final ContentService contentService;

    private static final Color INK = new Color(24, 32, 28);
    private static final Color MUTED = new Color(95, 105, 99);
    private static final Color LIME = new Color(200, 241, 53);
    private static final Color SOFT = new Color(243, 246, 240);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy")
            .withZone(ZoneId.of("Asia/Kolkata"));
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, h:mm a")
            .withZone(ZoneId.of("Asia/Kolkata"));

    @Transactional(readOnly = true)
    public InvoiceDownload invoice(Order order) {
        requireInvoiceNumber(order);
        StoreSettings settings = contentService.settings();
        byte[] bytes = buildInvoice(order, settings);
        return new InvoiceDownload("SmashPoint-Invoice-" + safeFile(order.getInvoiceNumber())
                + ".pdf", bytes);
    }

    @Transactional(readOnly = true)
    public InvoiceDownload packingSlip(Order order) {
        StoreSettings settings = contentService.settings();
        byte[] bytes = buildPackingSlip(order, settings);
        return new InvoiceDownload("SmashPoint-PackingSlip-" + order.getOrderNumber()
                + ".pdf", bytes);
    }

    @Transactional(readOnly = true)
    public InvoiceDownload pickList(Order order) {
        byte[] bytes = buildPickList(order);
        return new InvoiceDownload("SmashPoint-PickList-" + order.getOrderNumber()
                + ".pdf", bytes);
    }

    public byte[] complaintAcknowledgement(String ticketNumber, String customerName, String contact,
                                           String orderNumber, String category, String subject,
                                           String description, String slaDue) {
        StoreSettings settings = contentService.settings();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = page(out, "Complaint - " + ticketNumber);
            header(document, settings, "Complaint acknowledgement");
            Paragraph title = new Paragraph(ticketNumber, font(18, Font.BOLD, INK));
            title.setSpacingBefore(4);
            title.setSpacingAfter(2);
            document.add(title);
            document.add(new Paragraph("Received on " + DATE.format(java.time.Instant.now())
                    + " · Grievance response due by " + slaDue, font(9, Font.NORMAL, MUTED)));

            PdfPTable meta = new PdfPTable(new float[]{1, 2});
            meta.setWidthPercentage(100);
            meta.setSpacingBefore(12);
            meta.setSpacingAfter(12);
            addMeta(meta, "Customer", customerName);
            addMeta(meta, "Contact", contact);
            addMeta(meta, "Order", orderNumber == null ? "—" : orderNumber);
            addMeta(meta, "Category", category);
            addMeta(meta, "Subject", subject);
            document.add(meta);

            document.add(sectionTitle("Your complaint"));
            Paragraph body = new Paragraph(description, font(10, Font.NORMAL, INK));
            body.setLeading(15);
            document.add(body);

            document.add(sectionTitle("What happens next"));
            List<String> steps = List.of(
                    "A grievance officer will review your complaint and acknowledge it within 48 hours.",
                    "We will keep you updated on this ticket until it is resolved.",
                    "If you are not satisfied with the resolution, you can escalate to our Grievance Officer "
                            + settings.getGrievanceOfficerName() + " at " + settings.getGrievanceOfficerEmail()
                            + " or " + settings.getGrievanceOfficerPhone() + ".",
                    "You can also register a complaint with the National Consumer Helpline at " + settings.getNchUrl() + ".");
            for (String step : steps) {
                Paragraph paragraph = new Paragraph("•  " + step, font(10, Font.NORMAL, INK));
                paragraph.setLeading(15);
                paragraph.setIndentationLeft(8);
                document.add(paragraph);
            }

            document.add(sectionTitle("Grievance officer"));
            document.add(new Paragraph(settings.getGrievanceOfficerName() + "\n"
                    + settings.getGrievanceOfficerAddress() + "\n"
                    + settings.getGrievanceOfficerEmail() + " · " + settings.getGrievanceOfficerPhone(),
                    font(9, Font.NORMAL, MUTED)));
            footer(document, settings);
            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "PDF_FAILED", "The complaint acknowledgement could not be generated.");
        }
    }

    private byte[] buildInvoice(Order order, StoreSettings settings) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = page(out, "Invoice " + order.getInvoiceNumber());
            header(document, settings, "Tax invoice");

            PdfPTable meta = new PdfPTable(new float[]{1, 1, 1, 1});
            meta.setWidthPercentage(100);
            meta.setSpacingBefore(8);
            meta.setSpacingAfter(12);
            addMeta(meta, "Invoice number", order.getInvoiceNumber());
            addMeta(meta, "Invoice date", DATE.format(order.getInvoiceDate() == null
                    ? java.time.Instant.now() : order.getInvoiceDate()));
            addMeta(meta, "Order number", order.getOrderNumber());
            addMeta(meta, "Order date", order.getPlacedAt() == null ? "—" : DATE.format(order.getPlacedAt()));
            addMeta(meta, "Place of supply", order.getPlaceOfSupply() == null
                    ? "—" : order.getPlaceOfSupply());
            addMeta(meta, "Payment", paymentLabel(order));
            meta.addCell(emptyCell());
            meta.addCell(emptyCell());
            document.add(meta);

            PdfPTable addresses = new PdfPTable(new float[]{1, 1});
            addresses.setWidthPercentage(100);
            addresses.setSpacingAfter(12);
            addresses.addCell(addressCell("Billed to", order.getBillingAddress() == null
                    ? order.getShippingAddress() : order.getBillingAddress(), order.getContactEmail(),
                    order.getContactPhone()));
            addresses.addCell(addressCell("Shipped to", order.getShippingAddress(), null, null));
            document.add(addresses);

            PdfPTable items = new PdfPTable(new float[]{0.35f, 3.2f, 0.6f, 0.9f, 0.9f, 1.1f, 0.8f, 1.0f, 1.0f});
            items.setWidthPercentage(100);
            items.setHeaderRows(1);
            headerCell(items, "#");
            headerCell(items, "Item");
            headerCell(items, "Qty");
            headerCell(items, "Rate");
            headerCell(items, "Discount");
            headerCell(items, "Taxable value");
            headerCell(items, "GST");
            headerCell(items, "CGST / SGST");
            headerCell(items, "Line total");

            boolean intraState = sameState(order, settings);
            int index = 0;
            for (OrderItem item : order.getItems()) {
                index++;
                bodyCell(items, String.valueOf(index), Element.ALIGN_CENTER);
                bodyCell(items, item.getProductName() + "\n" + item.getSku()
                        + (item.getHsnCode() == null ? "" : " · HSN " + item.getHsnCode()), Element.ALIGN_LEFT);
                bodyCell(items, String.valueOf(item.getQuantity()), Element.ALIGN_CENTER);
                bodyCell(items, money(item.getUnitPrice()), Element.ALIGN_RIGHT);
                bodyCell(items, money(item.getDiscountShare()), Element.ALIGN_RIGHT);
                bodyCell(items, money(item.getTaxableValue()), Element.ALIGN_RIGHT);
                bodyCell(items, item.getTaxRate() + "%", Element.ALIGN_CENTER);
                long half = Math.round(item.getTaxAmount() / 2.0);
                bodyCell(items, intraState
                        ? money(half) + " + " + money(item.getTaxAmount() - half)
                        : money(item.getTaxAmount()) + " IGST", Element.ALIGN_RIGHT);
                bodyCell(items, money(item.getLineTotal()), Element.ALIGN_RIGHT);
            }
            document.add(items);

            PdfPTable totals = new PdfPTable(new float[]{1.4f, 0.6f});
            totals.setWidthPercentage(45);
            totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.setSpacingBefore(8);
            addTotal(totals, "Items subtotal", money(order.getSubtotal()), false);
            if (order.getDiscount() > 0) {
                addTotal(totals, "Coupon discount"
                        + (order.getCouponCode() == null ? "" : " (" + order.getCouponCode() + ")"),
                        "- " + money(order.getDiscount()), false);
            }
            addTotal(totals, "Shipping", order.getShippingFee() == 0 ? "Free" : money(order.getShippingFee()), false);
            if (order.getCodFee() > 0) {
                addTotal(totals, "COD handling", money(order.getCodFee()), false);
            }
            addTotal(totals, "Total (incl. GST)", money(order.getTotal()), true);
            document.add(totals);

            document.add(sectionTitle("Tax summary"));
            PdfPTable tax = new PdfPTable(new float[]{1, 1.4f, 1, 1, 1});
            tax.setWidthPercentage(100);
            headerCell(tax, "GST rate");
            headerCell(tax, "Taxable value");
            headerCell(tax, intraState ? "CGST" : "IGST");
            headerCell(tax, intraState ? "SGST" : "—");
            headerCell(tax, "Total tax");
            long taxable = order.getItems().stream().mapToLong(OrderItem::getTaxableValue).sum();
            long taxTotal = order.getItems().stream().mapToLong(OrderItem::getTaxAmount).sum();
            long halfTax = Math.round(taxTotal / 2.0);
            bodyCell(tax, "As per item rates", Element.ALIGN_LEFT);
            bodyCell(tax, money(taxable), Element.ALIGN_RIGHT);
            bodyCell(tax, intraState ? money(halfTax) : money(taxTotal), Element.ALIGN_RIGHT);
            bodyCell(tax, intraState ? money(taxTotal - halfTax) : "—", Element.ALIGN_RIGHT);
            bodyCell(tax, money(taxTotal), Element.ALIGN_RIGHT);
            document.add(tax);

            Paragraph note = new Paragraph("All prices are inclusive of GST. Tax amounts are shown for "
                    + "information and to comply with GST invoice requirements. Amounts are in Indian Rupees. "
                    + "This is a computer-generated invoice.", font(8, Font.NORMAL, MUTED));
            note.setSpacingBefore(8);
            note.setLeading(12);
            document.add(note);

            document.add(sectionTitle("Declaration"));
            Paragraph declaration = new Paragraph("We declare that this invoice shows the actual price of the "
                    + "goods described and that all particulars are true and correct. Goods once sold are subject "
                    + "to the returns and exchanges policy published at " + settings.getStoreName() + ". "
                    + "For assistance, contact " + settings.getSupportEmail() + " or "
                    + settings.getSupportPhone() + ".", font(8, Font.NORMAL, MUTED));
            declaration.setLeading(12);
            document.add(declaration);

            PdfPTable sign = new PdfPTable(1);
            sign.setWidthPercentage(40);
            sign.setHorizontalAlignment(Element.ALIGN_RIGHT);
            sign.setSpacingBefore(22);
            PdfPCell signCell = new PdfPCell(new Phrase("For " + settings.getLegalName()
                    + "\n\nAuthorised signatory", font(9, Font.NORMAL, INK)));
            signCell.setBorder(Rectangle.NO_BORDER);
            signCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            sign.addCell(signCell);
            document.add(sign);

            footer(document, settings);
            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "PDF_FAILED", "The GST invoice could not be generated.");
        }
    }

    private byte[] buildPackingSlip(Order order, StoreSettings settings) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = page(out, "Packing slip " + order.getOrderNumber());
            header(document, settings, "Packing slip");
            document.add(new Paragraph(order.getOrderNumber() + " · "
                    + (order.getPlacedAt() == null ? "" : DATE.format(order.getPlacedAt())),
                    font(10, Font.NORMAL, MUTED)));

            PdfPTable addresses = new PdfPTable(new float[]{1, 1});
            addresses.setWidthPercentage(100);
            addresses.setSpacingBefore(12);
            addresses.setSpacingAfter(12);
            addresses.addCell(addressCell("Ship to", order.getShippingAddress(), order.getContactPhone(),
                    order.getContactEmail()));
            addresses.addCell(addressCell("Delivery instructions", order.getShippingAddress(),
                    order.getCustomerNote() == null ? "No special instructions" : order.getCustomerNote(), null));
            document.add(addresses);

            PdfPTable items = new PdfPTable(new float[]{0.5f, 4, 1});
            items.setWidthPercentage(100);
            headerCell(items, "#");
            headerCell(items, "Item");
            headerCell(items, "Qty");
            int index = 0;
            for (OrderItem item : order.getItems()) {
                index++;
                bodyCell(items, String.valueOf(index), Element.ALIGN_CENTER);
                bodyCell(items, item.getProductName() + "\nSKU " + item.getSku()
                        + (item.getOptionSummary() == null ? "" : "\n" + item.getOptionSummary()), Element.ALIGN_LEFT);
                bodyCell(items, String.valueOf(item.getQuantity()), Element.ALIGN_CENTER);
            }
            document.add(items);

            document.add(sectionTitle("Packing checklist"));
            for (String step : List.of("Verify each SKU and quantity against this slip.",
                    "Check product condition, accessories and warranty card.",
                    "Include the GST invoice in the parcel.",
                    "Seal the parcel and hand it to the courier partner.")) {
                Paragraph paragraph = new Paragraph("☐  " + step, font(10, Font.NORMAL, INK));
                paragraph.setLeading(17);
                paragraph.setIndentationLeft(8);
                document.add(paragraph);
            }
            footer(document, settings);
            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "PDF_FAILED", "The packing slip could not be generated.");
        }
    }

    private byte[] buildPickList(Order order) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = page(out, "Pick list " + order.getOrderNumber());
            document.add(new Paragraph("SMASHPOINT", font(20, Font.BOLD, INK)));
            document.add(new Paragraph("Warehouse pick list", font(14, Font.BOLD, MUTED)));
            document.add(new Paragraph(order.getOrderNumber() + " · "
                    + (order.getPlacedAt() == null ? "" : DATE_TIME.format(order.getPlacedAt())),
                    font(10, Font.NORMAL, MUTED)));

            PdfPTable items = new PdfPTable(new float[]{0.5f, 1.3f, 3, 0.8f, 1.6f, 0.6f});
            items.setWidthPercentage(100);
            items.setSpacingBefore(14);
            headerCell(items, "#");
            headerCell(items, "SKU");
            headerCell(items, "Product");
            headerCell(items, "Qty");
            headerCell(items, "Inventory / warehouse");
            headerCell(items, "Picked");
            int index = 0;
            for (OrderItem item : order.getItems()) {
                index++;
                bodyCell(items, String.valueOf(index), Element.ALIGN_CENTER);
                bodyCell(items, item.getSku(), Element.ALIGN_LEFT);
                bodyCell(items, item.getProductName(), Element.ALIGN_LEFT);
                bodyCell(items, String.valueOf(item.getQuantity()), Element.ALIGN_CENTER);
                bodyCell(items, (item.getInventoryId() == null ? "Unassigned" : "#" + item.getInventoryId())
                        + (item.getWarehouseId() == null ? "" : " · warehouse " + item.getWarehouseId()),
                        Element.ALIGN_LEFT);
                bodyCell(items, "☐", Element.ALIGN_CENTER);
            }
            document.add(items);
            document.add(new Paragraph("\nPicked by: ____________________    Checked by: ____________________"
                    + "\n\nPacked by: ____________________    Date: ____________________",
                    font(10, Font.NORMAL, INK)));
            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "PDF_FAILED", "The pick list could not be generated.");
        }
    }

    private Document page(ByteArrayOutputStream out, String title) throws DocumentException {
        Document document = new Document(PageSize.A4, 34, 34, 34, 40);
        PdfWriter.getInstance(document, out);
        document.addTitle(title);
        document.addAuthor("SmashPoint");
        document.open();
        return document;
    }

    private void header(Document document, StoreSettings settings, String documentType) throws DocumentException {
        PdfPTable header = new PdfPTable(new float[]{3, 2});
        header.setWidthPercentage(100);
        PdfPCell brand = new PdfPCell();
        brand.setBorder(Rectangle.NO_BORDER);
        Paragraph name = new Paragraph("SMASHPOINT", font(22, Font.BOLD, INK));
        name.setSpacingAfter(2);
        brand.addElement(name);
        brand.addElement(new Paragraph(settings.getLegalName(), font(9, Font.BOLD, MUTED)));
        brand.addElement(new Paragraph(settings.getAddressLine1()
                + (settings.getAddressLine2() == null ? "" : ", " + settings.getAddressLine2())
                + "\n" + settings.getCity() + ", " + settings.getState() + " " + settings.getPincode()
                + "\nGSTIN: " + settings.getGstin() + " · CIN: " + settings.getCin(),
                font(8, Font.NORMAL, MUTED)));
        header.addCell(brand);

        PdfPCell right = new PdfPCell();
        right.setBorder(Rectangle.NO_BORDER);
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph type = new Paragraph(documentType.toUpperCase(), font(15, Font.BOLD, INK));
        type.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(type);
        Paragraph support = new Paragraph(settings.getSupportEmail() + "\n"
                + settings.getSupportPhone() + "\n" + settings.getStoreName() + " · "
                + settings.getCity(), font(8, Font.NORMAL, MUTED));
        support.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(support);
        header.addCell(right);

        document.add(header);
        PdfPTable rule = new PdfPTable(1);
        rule.setWidthPercentage(100);
        PdfPCell line = new PdfPCell(new Phrase(" "));
        line.setBackgroundColor(LIME);
        line.setBorder(Rectangle.NO_BORDER);
        line.setFixedHeight(3);
        rule.addCell(line);
        rule.setSpacingAfter(12);
        document.add(rule);
    }

    private void footer(Document document, StoreSettings settings) throws DocumentException {
        Paragraph footer = new Paragraph("SmashPoint Sports Private Limited · " + settings.getSupportEmail()
                + " · " + settings.getSupportPhone() + "\nGrievance officer: "
                + settings.getGrievanceOfficerName() + " · " + settings.getGrievanceOfficerEmail()
                + "\nThis document was generated electronically for order records and customer care.",
                font(7, Font.NORMAL, MUTED));
        footer.setSpacingBefore(18);
        footer.setLeading(10);
        document.add(footer);
    }

    private PdfPCell addressCell(String label, AddressSnapshot address, String extra1, String extra2) {
        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(new Color(222, 228, 220));
        cell.setPadding(8);
        cell.setBackgroundColor(SOFT);
        cell.addElement(new Paragraph(label.toUpperCase(), font(7, Font.BOLD, MUTED)));
        if (address == null) {
            cell.addElement(new Paragraph("Not provided", font(9, Font.NORMAL, INK)));
            return cell;
        }
        Paragraph name = new Paragraph(address.getFullName() + "\n" + address.singleLine(),
                font(9, Font.NORMAL, INK));
        name.setLeading(13);
        cell.addElement(name);
        if (address.getPhone() != null && !address.getPhone().isBlank()) {
            cell.addElement(new Paragraph("Phone: " + address.getPhone(), font(8, Font.NORMAL, MUTED)));
        }
        if (extra1 != null && !extra1.isBlank()) {
            cell.addElement(new Paragraph(extra1, font(8, Font.NORMAL, MUTED)));
        }
        if (extra2 != null && !extra2.isBlank()) {
            cell.addElement(new Paragraph(extra2, font(8, Font.NORMAL, MUTED)));
        }
        return cell;
    }

    private void addMeta(PdfPTable table, String label, String value) {
        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(new Color(228, 233, 226));
        cell.setPadding(7);
        cell.addElement(new Paragraph(label.toUpperCase(), font(7, Font.BOLD, MUTED)));
        cell.addElement(new Paragraph(value == null ? "—" : value, font(9, Font.NORMAL, INK)));
        table.addCell(cell);
    }

    private void addTotal(PdfPTable table, String label, String value, boolean highlight) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label,
                font(highlight ? 10 : 9, highlight ? Font.BOLD : Font.NORMAL, INK)));
        labelCell.setBorder(highlight ? Rectangle.TOP : Rectangle.NO_BORDER);
        labelCell.setBorderColor(INK);
        labelCell.setPadding(4);
        table.addCell(labelCell);
        PdfPCell valueCell = new PdfPCell(new Phrase(value,
                font(highlight ? 11 : 9, Font.BOLD, INK)));
        valueCell.setBorder(highlight ? Rectangle.TOP : Rectangle.NO_BORDER);
        valueCell.setBorderColor(INK);
        valueCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        valueCell.setPadding(4);
        table.addCell(valueCell);
    }

    private Paragraph sectionTitle(String text) {
        Paragraph paragraph = new Paragraph(text, font(11, Font.BOLD, INK));
        paragraph.setSpacingBefore(14);
        paragraph.setSpacingAfter(6);
        return paragraph;
    }

    private PdfPCell emptyCell() {
        PdfPCell cell = new PdfPCell(new Phrase(""));
        cell.setBorder(Rectangle.NO_BORDER);
        return cell;
    }

    private void headerCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font(7, Font.BOLD, INK)));
        cell.setBackgroundColor(SOFT);
        cell.setBorderColor(new Color(214, 220, 212));
        cell.setPadding(6);
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        table.addCell(cell);
    }

    private void bodyCell(PdfPTable table, String text, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text, font(8, Font.NORMAL, INK)));
        cell.setBorderColor(new Color(232, 236, 230));
        cell.setPadding(5);
        cell.setHorizontalAlignment(alignment);
        table.addCell(cell);
    }

    private Font font(float size, int style, Color color) {
        Font font = FontFactory.getFont(FontFactory.HELVETICA, size, style, color);
        return font;
    }

    private String money(long paise) {
        BigDecimal rupees = BigDecimal.valueOf(paise).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return "Rs. " + new DecimalFormat("#,##0.00").format(rupees);
    }

    private String paymentLabel(Order order) {
        if (order.getPaymentMethod() == null) {
            return "—";
        }
        if (order.getPaymentMethod() == PaymentMethod.COD) {
            return "Cash on delivery";
        }
        return order.getPaymentMethod().name() + " · " + order.getPaymentStatus().name();
    }

    private boolean sameState(Order order, StoreSettings settings) {
        return order.getShippingAddress() != null
                && order.getShippingAddress().getState() != null
                && settings.getState() != null
                && order.getShippingAddress().getState().equalsIgnoreCase(settings.getState());
    }

    private void requireInvoiceNumber(Order order) {
        if (order.getInvoiceNumber() == null || order.getInvoiceNumber().isBlank()) {
            throw ApiException.badRequest("The invoice is generated once the order is confirmed.");
        }
    }

    private String safeFile(String value) {
        return value.replaceAll("[^A-Za-z0-9._-]", "-");
    }
}
