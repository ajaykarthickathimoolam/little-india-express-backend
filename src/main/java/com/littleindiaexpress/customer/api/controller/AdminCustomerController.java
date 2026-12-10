package com.littleindiaexpress.customer.api.controller;

import com.littleindiaexpress.customer.application.dto.CustomerSummaryResponse;
import com.littleindiaexpress.customer.application.port.in.ManageCustomerUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/customers")
public class AdminCustomerController {

    private final ManageCustomerUseCase customers;

    public AdminCustomerController(ManageCustomerUseCase customers) {
        this.customers = customers;
    }

    @GetMapping
    public List<CustomerSummaryResponse> list() {
        return customers.listCustomers();
    }
}
