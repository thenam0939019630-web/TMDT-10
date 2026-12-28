package com.group4.ecommerceplatform.services.payment.impl;

import com.group4.ecommerceplatform.config.MomoConfig;
import com.group4.ecommerceplatform.dto.MomoIPNRequest;
import com.group4.ecommerceplatform.dto.MomoPaymentRequest;
import com.group4.ecommerceplatform.dto.MomoPaymentResponse;
import com.group4.ecommerceplatform.entities.Order;
import com.group4.ecommerceplatform.repositories.OrderRepository;
import com.group4.ecommerceplatform.services.payment.MomoPaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.security.MessageDigest;
import org.springframework.transaction.annotation.Transactional;
import com.group4.ecommerceplatform.entities.TransactionHistory;
import com.group4.ecommerceplatform.repositories.TransactionHistoryRepository;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import com.group4.ecommerceplatform.services.client.CouponClientService;
import java.util.UUID;

/**
 * Implementation của MomoPaymentService
 */
@Service
public class MomoPaymentServiceImpl implements MomoPaymentService {

    @Autowired
    private MomoConfig momoConfig;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private TransactionHistoryRepository transactionHistoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired(required = false)
    private CouponClientService couponClientService;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public String createPaymentUrl(Order order) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException(
                    "Cổng thanh toán MoMo chưa được cấu hình (thiếu biến môi trường MOMO_PARTNER_CODE / MOMO_ACCESS_KEY / MOMO_SECRET_KEY). Vui lòng chọn thanh toán khi nhận hàng (COD)."
            );
        }

        // Validate order
        if (order == null || order.getOrderCode() == null || order.getId() == null
                || !"MOMO".equals(order.getPaymentMethod()) || !"PENDING".equals(order.getPaymentStatus())
                || order.getFinalPrice() == null || order.getFinalPrice().signum() <= 0) {
            throw new IllegalArgumentException("Đơn hàng không hợp lệ");
        }

        // Tạo requestId và orderId unique
        String requestId = UUID.randomUUID().toString();
        String orderId = order.getOrderCode();
        String amount = Long.toString(order.getFinalPrice().longValueExact());
        String orderInfo = "Thanh toán đơn hàng " + orderId;

        // Tạo raw signature
        String rawSignature = String.format(
            "accessKey=%s&amount=%s&extraData=&ipnUrl=%s&orderId=%s&orderInfo=%s&partnerCode=%s&redirectUrl=%s&requestId=%s&requestType=%s",
            momoConfig.getAccessKey(),
            amount,
            momoConfig.getNotifyUrl(),
            orderId,
            orderInfo,
            momoConfig.getPartnerCode(),
            momoConfig.getReturnUrl(),
            requestId,
            momoConfig.getRequestType()
        );

        // Tạo signature
        String signature = signHmacSHA256(rawSignature, momoConfig.getSecretKey());

        // Tạo request
        MomoPaymentRequest request = new MomoPaymentRequest();
        request.setPartnerCode(momoConfig.getPartnerCode());
        request.setAccessKey(momoConfig.getAccessKey());
        request.setRequestId(requestId);
        request.setAmount(amount);
        request.setOrderId(orderId);
        request.setOrderInfo(orderInfo);
        request.setRedirectUrl(momoConfig.getReturnUrl());
        request.setIpnUrl(momoConfig.getNotifyUrl());
        request.setRequestType(momoConfig.getRequestType());
        request.setExtraData("");
        request.setLang("vi");
        request.setSignature(signature);

        // Gọi API MoMo
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<MomoPaymentRequest> entity = new HttpEntity<>(request, headers);


        try {
            ResponseEntity<MomoPaymentResponse> response = restTemplate.exchange(
                momoConfig.getEndpoint(),
                HttpMethod.POST,
                entity,
                MomoPaymentResponse.class
            );

            MomoPaymentResponse momoResponse = response.getBody();

            if (momoResponse == null) {
                throw new RuntimeException("Không nhận được phản hồi từ MoMo");
            }

            if (momoResponse.getResultCode() == 0) {
                if (momoResponse.getPayUrl() == null || !momoResponse.getPayUrl().startsWith("https://")) {
                    throw new IllegalStateException("URL thanh toán MoMo không hợp lệ");
                }
                return momoResponse.getPayUrl();
            } else {
                throw new RuntimeException("Lỗi từ MoMo: " + momoResponse.getMessage());
            }

        } catch (Exception e) {
            throw new RuntimeException("Không thể tạo thanh toán MoMo: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public boolean handleIPNCallback(MomoIPNRequest ipnRequest) {
        if (!isConfigured() || ipnRequest == null || ipnRequest.getAmount() == null
                || ipnRequest.getTransId() == null || ipnRequest.getResultCode() == null
                || ipnRequest.getResponseTime() == null || ipnRequest.getOrderId() == null
                || !momoConfig.getPartnerCode().equals(ipnRequest.getPartnerCode())) {
            return false;
        }
        try {

            // Verify signature
            String rawSignature = String.format(
                "accessKey=%s&amount=%d&extraData=%s&message=%s&orderId=%s&orderInfo=%s&orderType=%s&partnerCode=%s&payType=%s&requestId=%s&responseTime=%d&resultCode=%d&transId=%d",
                momoConfig.getAccessKey(),
                ipnRequest.getAmount(),
                ipnRequest.getExtraData(),
                ipnRequest.getMessage(),
                ipnRequest.getOrderId(),
                ipnRequest.getOrderInfo(),
                ipnRequest.getOrderType(),
                ipnRequest.getPartnerCode(),
                ipnRequest.getPayType(),
                ipnRequest.getRequestId(),
                ipnRequest.getResponseTime(),
                ipnRequest.getResultCode(),
                ipnRequest.getTransId()
            );

            if (!verifySignature(rawSignature, ipnRequest.getSignature())) {
                return false;
            }

            Order order = orderRepository.findByOrderCodeForUpdate(ipnRequest.getOrderId()).orElse(null);
            if (order == null || !"MOMO".equals(order.getPaymentMethod())
                    || order.getFinalPrice().compareTo(BigDecimal.valueOf(ipnRequest.getAmount())) != 0) {
                return false;
            }
            String transactionCode = Long.toString(ipnRequest.getTransId());
            var existing = transactionHistoryRepository.findByOrderIdAndTransactionCode(order.getId(), transactionCode);
            if (existing.isPresent()) {
                return existing.get().getOrder().getId().equals(order.getId())
                        && existing.get().getStatus().equals(ipnRequest.getResultCode() == 0 ? "SUCCESS" : "FAILED");
            }
            if (!"PENDING".equals(order.getPaymentStatus())) {
                return false;
            }
            LocalDateTime now = LocalDateTime.now();
            TransactionHistory history = new TransactionHistory();
            history.setOrder(order);
            history.setTransactionCode(transactionCode);
            history.setPaymentGateway("MOMO");
            history.setAmount(order.getFinalPrice());
            if (ipnRequest.getResultCode() == 0) {
                order.setPaymentStatus("PAID");
                order.setPaidAt(now);
                history.setStatus("SUCCESS");
                history.setPaidAt(now);
            } else {
                order.setPaymentStatus("FAILED");
                order.setShippingStatus("CANCELLED");
                history.setStatus("FAILED");
                for (var detail : order.getOrderDetails().stream()
                        .sorted(java.util.Comparator.comparing(com.group4.ecommerceplatform.entities.OrderDetail::getProductId)).toList()) {
                    var product = productRepository.findByIdForUpdate(detail.getProductId()).orElseThrow();
                    product.setStockQuantity(Math.addExact(product.getStockQuantity(), detail.getQuantity()));
                    productRepository.save(product);
                }
                if (order.getCoupon() != null && couponClientService != null) {
                    couponClientService.releaseCouponUsage(order.getCoupon().getId());
                }
            }
            transactionHistoryRepository.save(history);
            orderRepository.save(order);
            return true;

        } catch (Exception e) {
            throw new IllegalStateException("Không thể xử lý callback MoMo", e);
        }
    }

    @Override
    public Order handleReturnUrl(String orderId, Integer resultCode) {
        return orderRepository.findByOrderCode(orderId).orElse(null);
    }

    @Override
    public boolean verifySignature(String rawSignature, String signature) {
        try {
            String generatedSignature = signHmacSHA256(rawSignature, momoConfig.getSecretKey());
            return signature != null && MessageDigest.isEqual(
                    generatedSignature.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isConfigured() {
        return momoConfig != null
                && momoConfig.getPartnerCode() != null && !momoConfig.getPartnerCode().isBlank()
                && momoConfig.getAccessKey() != null && !momoConfig.getAccessKey().isBlank()
                && momoConfig.getSecretKey() != null && !momoConfig.getSecretKey().isBlank()
                && momoConfig.getEndpoint() != null && !momoConfig.getEndpoint().isBlank();
    }

    /**
     * Tạo HMAC SHA256 signature
     */
    private String signHmacSHA256(String data, String secretKey) throws Exception {
        Mac hmacSHA256 = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKeySpec = new SecretKeySpec(
            secretKey.getBytes(StandardCharsets.UTF_8),
            "HmacSHA256"
        );
        hmacSHA256.init(secretKeySpec);
        byte[] hash = hmacSHA256.doFinal(data.getBytes(StandardCharsets.UTF_8));

        // Convert to hex string
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
