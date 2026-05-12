package com.guang.documentmaker.service.impl;

import com.guang.documentmaker.config.StripeConfig;
import com.guang.documentmaker.constant.UserConstant;
import com.guang.documentmaker.exception.BusinessException;
import com.guang.documentmaker.exception.ErrorCode;
import com.guang.documentmaker.exception.ThrowUtils;
import com.guang.documentmaker.mapper.PaymentRecordMapper;
import com.guang.documentmaker.mapper.UserMapper;
import com.guang.documentmaker.model.enmus.PaymentStatusEnum;
import com.guang.documentmaker.model.enmus.ProductTypeEnum;
import com.guang.documentmaker.model.entity.PaymentRecord;
import com.guang.documentmaker.model.entity.User;
import com.guang.documentmaker.service.PaymentService;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.update.UpdateWrapper;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.Refund;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import com.stripe.param.RefundCreateParams;
import com.stripe.param.checkout.SessionCreateParams;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @Author L.
 * @Date 2026/5/12 10:03
 * @Description TODO
 * @Version 1.0
 */
@Slf4j
@Service
public class PaymentServiceImpl implements PaymentService {

    private final static String CURRENCY_USD = "usd";
    private final static long CENTS_MULTIPLIER = 100L;

    @Resource
    private StripeConfig stripeConfig;

    @Resource
    private UserMapper userMapper;

    @Resource
    private PaymentRecordMapper paymentRecordMapper;

    @Override
    public String createVipPaymentSession(Long userId) throws StripeException {
        User user = getUserOrThrow(userId);
        validateNotVip(user);
        ProductTypeEnum productType = ProductTypeEnum.VIP_PERMANENT;
        Session session = createStripeSession(userId, productType);

        return session.getUrl();
    }

    private Session createStripeSession(Long userId, ProductTypeEnum productType) throws StripeException {
        long price = productType.getPrice().multiply(new BigDecimal(CENTS_MULTIPLIER)).longValue();

        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(stripeConfig.getSuccessUrl())
                .setCancelUrl(stripeConfig.getCancelUrl())
                .addLineItem(buildLineItem(productType, price))
                .putMetadata("userId", String.valueOf(userId))
                .putMetadata("productType", productType.getValue())
                .build();
        return Session.create(params);
    }

    private SessionCreateParams.LineItem buildLineItem(ProductTypeEnum productType, long price) {
        return SessionCreateParams.LineItem.builder()
                .setPriceData(
                        SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(CURRENCY_USD)
                                .setUnitAmount(price)
                                .setProductData(
                                        SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                .setName(productType.getDescription())
                                                .setDescription("解锁全部功能，终生有效")
                                                .build()
                                )
                                .build()
                )
                .setQuantity(1L)
                .build();
    }

    private void validateNotVip(User user) {
        if (UserConstant.VIP_ROLE.equals(user.getUserRole())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "您已经是永久会员");
        }
    }

    private User getUserOrThrow(Long userId) {
        User user = userMapper.selectOneById(userId);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handlePaymentSuccess(Session session) {
        String sessionId = session.getId();
        String userId = session.getMetadata().get("userId");
        String paymentIntentId = session.getPaymentIntent();
        PaymentRecord record = findPaymentRecordBySessionId(sessionId);
        if (record == null) {
            log.warn("支付记录不存在，sessionId={}", sessionId);
            return;
        }
        // 幂等性检查
        if (PaymentStatusEnum.SUCCEEDED.getValue().equals(record.getStatus())) {
            log.info("支付记录已处理, sessionId={}", sessionId);
            return;
        }
        updatePaymentStatus(record.getId(), PaymentStatusEnum.SUCCEEDED, paymentIntentId);
        upgradeUserToVip(Long.valueOf(userId));
        log.info("支付成功，用户已升级为 VIP, userId={}, sessionId={}", userId, sessionId);

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean handleRefund(Long userId, String reason) throws StripeException {
        User user = getUserOrThrow(userId);
        validateIsVip(user);
        PaymentRecord paymentRecord = findLastestSuccessfulPayment(userId);
        ThrowUtils.throwIf(paymentRecord == null, ErrorCode.NOT_FOUND_ERROR, "未找到支付记录");
        ThrowUtils.throwIf(paymentRecord.getStripePaymentIntentId() == null, ErrorCode.OPERATION_ERROR, "支付记录无效");
        Refund refund = createStripeRefund(paymentRecord.getStripePaymentIntentId());
        if (!"success".equals(refund.getStatus())) {
            return false;
        }
        updateRefundRecord(paymentRecord.getId(), reason);
        revokeVipStatus(userId);
        log.info("退款成功，已取消 VIP 身份, userId={}, refundId={}", userId, refund.getId());
        return true;
    }

    @Override
    public Event constructEvent(String payload, String sigHeader) throws Exception {
        return Webhook.constructEvent(payload, sigHeader, stripeConfig.getWebhookSecret());
    }

    @Override
    public List<PaymentRecord> getPaymentRecords(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("userId", userId)
                .orderBy("createTime", false);
        return paymentRecordMapper.selectListByQuery(queryWrapper);
    }

    private void upgradeUserToVip(Long userId) {
        User user = User.builder()
                .id(userId)
                .vipTime(LocalDateTime.now())
                .userRole(UserConstant.VIP_ROLE)
                .build();
        userMapper.update(user);
    }

    private void updatePaymentStatus(Long id, PaymentStatusEnum paymentStatus, String paymentIntentId) {
        PaymentRecord paymentRecord = PaymentRecord.builder()
                .id(id)
                .stripePaymentIntentId(paymentIntentId)
                .status(paymentStatus.getValue())
                .build();
        paymentRecordMapper.update(paymentRecord);
    }

    private PaymentRecord findPaymentRecordBySessionId(String sessionId) {
        return paymentRecordMapper.selectOneByQuery(QueryWrapper.create()
                .eq("stripeSessionId", sessionId)
        );
    }

    private void revokeVipStatus(Long userId) {
        User user = User.builder()
                .id(userId)
                .userRole(UserConstant.DEFAULT_ROLE)
                .vipTime(null)
                .build();
        userMapper.update(user);
    }

    private void updateRefundRecord(Long id, String reason) {
        PaymentRecord paymentRecord = PaymentRecord.builder()
                .id(id)
                .status(PaymentStatusEnum.REFUNDED.getValue())
                .refundReason(reason)
                .refundTime(LocalDateTime.now())
                .build();
        paymentRecordMapper.update(paymentRecord);
    }

    private Refund createStripeRefund(String stripePaymentIntentId) throws StripeException {
        RefundCreateParams params = RefundCreateParams.builder()
                .setPaymentIntent(stripePaymentIntentId)
                .setReason(RefundCreateParams.Reason.REQUESTED_BY_CUSTOMER)
                .build();
        return Refund.create(params);
    }

    private PaymentRecord findLastestSuccessfulPayment(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("userId", userId)
                .eq("status", PaymentStatusEnum.SUCCEEDED.getValue())
                .eq("productType", ProductTypeEnum.VIP_PERMANENT.getValue())
                .orderBy("createTime", false) // 降序排列取第一个就是最近的支付记录
                .limit(1);
        return paymentRecordMapper.selectOneByQuery(queryWrapper);
    }

    private void validateIsVip(User user) {
        if (!UserConstant.VIP_ROLE.equals(user.getUserRole())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "你不是VIP无法退款");
        }
    }
}
