package com.guang.documentmaker.service;

import com.guang.documentmaker.model.entity.PaymentRecord;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;

import com.stripe.model.checkout.Session;

import java.util.List;

/**
 * @Author L.
 * @Date 2026/5/12 9:54
 * @Description 支付服务
 * @Version 1.0
 */
public interface PaymentService {

    String createVipPaymentSession(Long userId) throws StripeException;

    void handlePaymentSuccess(Session session);

    boolean handleRefund(Long userId, String reason)  throws StripeException;

    Event constructEvent(String payload, String sigHeader) throws Exception;

    List<PaymentRecord> getPaymentRecords(Long userId);
}
