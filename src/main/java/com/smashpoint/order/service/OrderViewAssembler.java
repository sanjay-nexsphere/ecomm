package com.smashpoint.order.service;

import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.AddressView;
import com.smashpoint.order.beans.CustomerSummary;
import com.smashpoint.order.beans.EventView;
import com.smashpoint.order.beans.ItemView;
import com.smashpoint.order.beans.OrderListItem;
import com.smashpoint.order.beans.OrderView;
import com.smashpoint.order.beans.PaymentSummary;
import com.smashpoint.order.beans.RefundSummary;
import com.smashpoint.order.beans.ShipmentView;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.entities.OrderItemStatus;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.Shipment;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.repository.ShipmentRepository;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.Refund;
import com.smashpoint.payment.repository.PaymentRepository;
import com.smashpoint.payment.repository.RefundRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

public interface OrderViewAssembler {

    public OrderView assemble(Order order, boolean includeHistory);

    public OrderListItem listItem(Order order);
}
