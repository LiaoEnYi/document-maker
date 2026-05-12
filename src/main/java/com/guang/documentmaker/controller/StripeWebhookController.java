package com.guang.documentmaker.controller;

import com.guang.documentmaker.service.PaymentService;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * @Author L.
 * @Date 2026/5/12 11:15
 * @Description TODO
 * @Version 1.0
 */
@RestController
@RequestMapping("/webhook")
@Slf4j
@Hidden // 此接口不需要展示在接口文档，因为它是由stripe主动调用，而不是前端调用
public class StripeWebhookController {
    @Resource
    private PaymentService paymentService;

    @PostMapping("/stripe")
    public String handleStripeWebhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String sigHeader
    ) {
        try {
            Event event = paymentService.constructEvent(payload, sigHeader);
            log.info("收到 Stripe Webhook 事件, type={}", event.getType());
            switch (event.getType()) {
                case "checkout.session.completed":
                    Session session = (Session) event.getDataObjectDeserializer()
                            .getObject()
                            .orElseThrow(() -> new RuntimeException("无法解析Session对象"));
                    paymentService.handlePaymentSuccess(session);
                    break;
                case "checkout.session.async_payment_succeeded":
                    // 异步支付成功
                    Session asyncSession = (Session) event.getDataObjectDeserializer()
                            .getObject()
                            .orElseThrow(() -> new RuntimeException("无法解析 Session 对象"));
                    paymentService.handlePaymentSuccess(asyncSession);
                    break;
                default:
                    log.info("未处理的事件类型: {}", event.getType());
                    break;
            }
            return "success";
        } catch (Exception e) {
            log.error("处理 Stripe Webhook 失败", e);
            return "error";
        }
    }
}
