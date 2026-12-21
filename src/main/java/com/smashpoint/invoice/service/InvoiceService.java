package com.smashpoint.invoice.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.smashpoint.common.ApiException;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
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

public interface InvoiceService {

    public InvoiceDownload invoice(Order order);

    public InvoiceDownload packingSlip(Order order);

    public InvoiceDownload pickList(Order order);

    public byte[] complaintAcknowledgement(String ticketNumber, String customerName, String contact, String orderNumber, String category, String subject, String description, String slaDue);
}
