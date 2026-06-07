package com.example.bank.controller;

import com.example.bank.dto.CreateCustomerRequest;
import com.example.bank.dto.CustomerResponse;
import com.example.bank.dto.MoveRegionRequest;
import com.example.bank.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {
    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CreateCustomerRequest request) {
        return customerService.createCustomer(request);
    }

    @GetMapping("/{customerId}")
    public CustomerResponse getById(@PathVariable Long customerId) {
        return customerService.getCustomer(customerId);
    }

    @GetMapping("/search")
    public CustomerResponse getByEmail(@RequestParam String email) {
        return customerService.getCustomerByEmail(email);
    }

    @PatchMapping("/{customerId}/region")
    public CustomerResponse moveRegion(@PathVariable Long customerId,
                                       @Valid @RequestBody MoveRegionRequest request) {
        return customerService.moveCustomerRegion(customerId, request);
    }
}
