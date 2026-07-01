package com.sportbet.payment.controller;

import com.sportbet.payment.domain.dto.PaymentCallbackDTO;
import com.sportbet.payment.domain.vo.PaymentCallbackVO;
import com.sportbet.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "PaymentCallback", description = "第三方支付回调（无JWT）")
@RestController
@RequestMapping("/third/payment")
public class PaymentCallbackController {

    private final PaymentService paymentService;

    public PaymentCallbackController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Operation(summary = "支付成功异步回调")
    @PostMapping("/callback")
    public PaymentCallbackVO callback(@Valid @RequestBody PaymentCallbackDTO request,
                                      HttpServletRequest httpRequest) {
        return paymentService.handleCallback(request, resolveClientIp(httpRequest));
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
