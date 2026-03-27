package com.example.payment_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.payment_service.dto.ExecuteRequest;
import com.example.payment_service.dto.GenericResponse;
import com.example.payment_service.dto.ReverseRequest;
import com.example.payment_service.service.PaymentService;

@RestController
@RequestMapping("/payments")
public class PaymentController {
    
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/execute")
    public ResponseEntity<GenericResponse> execute(@RequestBody ExecuteRequest req) {
        paymentService.executePayment(req);
        return ResponseEntity.ok(new GenericResponse("OK", "executed"));
    }

    @PostMapping("/reverse")
    public ResponseEntity<GenericResponse> reverse(@RequestBody ReverseRequest req) {
        paymentService.reversePayment(req);
        return ResponseEntity.ok(new GenericResponse("REVERSED", "reversed"));
    }
}
