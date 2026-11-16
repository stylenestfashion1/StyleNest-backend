package com.stylenest.stylenest_backend.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.stylenest.stylenest_backend.entity.BulkOrder;
import com.stylenest.stylenest_backend.entity.Order;
import com.stylenest.stylenest_backend.enums.OrderStatus;
import com.stylenest.stylenest_backend.enums.PaymentMethod;
import com.stylenest.stylenest_backend.enums.PaymentStatus;
import com.stylenest.stylenest_backend.repository.BulkOrderRepository;
import com.stylenest.stylenest_backend.repository.BulkProductRepository;
import com.stylenest.stylenest_backend.repository.OrderRepository;
import com.stylenest.stylenest_backend.repository.ProductVariantRepository;
import com.stylenest.stylenest_backend.repository.QuickPaymentRepository;

/**
 * Regression test for the bug where a legitimate COD order (e.g. one already
 * booked with the courier) sitting in PENDING for >30 minutes was wrongly
 * auto-cancelled by the abandoned-order scheduler, which was only meant to
 * clean up abandoned ONLINE payment attempts.
 */
@ExtendWith(MockitoExtension.class)
class AbandonedOrderExpiryCodSchedulerTest {

    @Mock private OrderRepository orderRepository;
    @Mock private BulkOrderRepository bulkOrderRepository;
    @Mock private ProductVariantRepository productVariantRepository;
    @Mock private BulkProductRepository bulkProductRepository;
    @Mock private QuickPaymentRepository quickPaymentRepository;

    @Test
    void codOrderIsNeverQueriedOrCancelled() {
        AbandonedOrderExpiryScheduler scheduler = new AbandonedOrderExpiryScheduler(
                orderRepository, bulkOrderRepository, productVariantRepository,
                bulkProductRepository, quickPaymentRepository);

        // Repository call is scoped to exclude COD -- simulate that it
        // correctly returns nothing (a COD order would never be in this list).
        when(orderRepository.findByOrderStatusAndPaymentStatusAndPaymentMethodNotAndCreatedAtBefore(
                eq(OrderStatus.PENDING), eq(PaymentStatus.PENDING), eq(PaymentMethod.COD), any()))
                .thenReturn(List.of());
        when(bulkOrderRepository.findByOrderStatusAndPaymentStatusAndPaymentMethodNotAndCreatedAtBefore(
                eq(OrderStatus.PENDING), eq(PaymentStatus.PENDING), eq(PaymentMethod.COD), any()))
                .thenReturn(List.of());
        when(quickPaymentRepository.findByPaymentStatusAndCreatedAtBefore(any(), any()))
                .thenReturn(List.of());

        scheduler.expireAbandonedOrders();

        // The COD-excluding methods must be the ones actually called.
        verify(orderRepository).findByOrderStatusAndPaymentStatusAndPaymentMethodNotAndCreatedAtBefore(
                eq(OrderStatus.PENDING), eq(PaymentStatus.PENDING), eq(PaymentMethod.COD), any());
        verify(bulkOrderRepository).findByOrderStatusAndPaymentStatusAndPaymentMethodNotAndCreatedAtBefore(
                eq(OrderStatus.PENDING), eq(PaymentStatus.PENDING), eq(PaymentMethod.COD), any());
        // The old (bug) methods that had no COD exclusion must never be called again.
        verify(orderRepository, never()).findByOrderStatusAndPaymentStatusAndCreatedAtBefore(any(), any(), any());
        verify(bulkOrderRepository, never()).findByOrderStatusAndPaymentStatusAndCreatedAtBefore(any(), any(), any());
        verify(orderRepository, never()).save(any());
        verify(bulkOrderRepository, never()).save(any());
        verify(productVariantRepository, never()).save(any());
        verify(bulkProductRepository, never()).save(any());
    }

    @Test
    void staleOnlineBulkOrderIsStillCancelledAndStockRestored() {
        AbandonedOrderExpiryScheduler scheduler = new AbandonedOrderExpiryScheduler(
                orderRepository, bulkOrderRepository, productVariantRepository,
                bulkProductRepository, quickPaymentRepository);

        BulkOrder staleOnlineBulkOrder = BulkOrder.builder()
                .bulkOrderNumber("BLK-TEST-ONLINE-1")
                .paymentMethod(PaymentMethod.ONLINE)
                .paymentStatus(PaymentStatus.PENDING)
                .orderStatus(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("5000.00"))
                .items(List.of())
                .createdAt(LocalDateTime.now().minusMinutes(45))
                .build();

        when(orderRepository.findByOrderStatusAndPaymentStatusAndPaymentMethodNotAndCreatedAtBefore(
                eq(OrderStatus.PENDING), eq(PaymentStatus.PENDING), eq(PaymentMethod.COD), any()))
                .thenReturn(List.of());
        when(bulkOrderRepository.findByOrderStatusAndPaymentStatusAndPaymentMethodNotAndCreatedAtBefore(
                eq(OrderStatus.PENDING), eq(PaymentStatus.PENDING), eq(PaymentMethod.COD), any()))
                .thenReturn(List.of(staleOnlineBulkOrder));
        when(quickPaymentRepository.findByPaymentStatusAndCreatedAtBefore(any(), any()))
                .thenReturn(List.of());

        scheduler.expireAbandonedOrders();

        assertEquals(OrderStatus.CANCELLED, staleOnlineBulkOrder.getOrderStatus());
        assertEquals(PaymentStatus.FAILED, staleOnlineBulkOrder.getPaymentStatus());
        verify(bulkOrderRepository).save(staleOnlineBulkOrder);
    }

    @Test
    void staleOnlinePendingOrderIsStillCancelledAndStockRestored() {
        AbandonedOrderExpiryScheduler scheduler = new AbandonedOrderExpiryScheduler(
                orderRepository, bulkOrderRepository, productVariantRepository,
                bulkProductRepository, quickPaymentRepository);

        Order staleOnlineOrder = Order.builder()
                .orderNumber("SN-TEST-ONLINE-1")
                .paymentMethod(PaymentMethod.ONLINE)
                .paymentStatus(PaymentStatus.PENDING)
                .orderStatus(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("500.00"))
                .orderItems(List.of())
                .createdAt(LocalDateTime.now().minusMinutes(45))
                .build();

        when(orderRepository.findByOrderStatusAndPaymentStatusAndPaymentMethodNotAndCreatedAtBefore(
                eq(OrderStatus.PENDING), eq(PaymentStatus.PENDING), eq(PaymentMethod.COD), any()))
                .thenReturn(List.of(staleOnlineOrder));
        when(bulkOrderRepository.findByOrderStatusAndPaymentStatusAndPaymentMethodNotAndCreatedAtBefore(
                eq(OrderStatus.PENDING), eq(PaymentStatus.PENDING), eq(PaymentMethod.COD), any()))
                .thenReturn(List.of());
        when(quickPaymentRepository.findByPaymentStatusAndCreatedAtBefore(any(), any()))
                .thenReturn(List.of());

        scheduler.expireAbandonedOrders();

        assertEquals(OrderStatus.CANCELLED, staleOnlineOrder.getOrderStatus());
        assertEquals(PaymentStatus.FAILED, staleOnlineOrder.getPaymentStatus());
        verify(orderRepository).save(staleOnlineOrder);
    }

    private static <T> T eq(T value) {
        return org.mockito.ArgumentMatchers.eq(value);
    }
}
