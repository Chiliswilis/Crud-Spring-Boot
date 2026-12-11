package edu.tecmm.ksllg.crudspringboot.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.tecmm.ksllg.crudspringboot.dto.CustomerRequest;
import edu.tecmm.ksllg.crudspringboot.dto.CustomerResponse;
import edu.tecmm.ksllg.crudspringboot.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * CRUD de customers.
 * GET -> ROLE_USER o ROLE_ADMIN | POST, PUT, DELETE -> solo ROLE_ADMIN (ver SecurityConfig).
 */
@RestController
@RequestMapping("/api/v0/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping("/all")
    public List<CustomerResponse> getAllCustomers() {
        return customerService.getAllCustomers();
    }

    /** Si el id no es numérico Spring responde 400; si no existe, 404. */
    @GetMapping("/{id}")
    public CustomerResponse getCustomerById(@PathVariable("id") Long id) {
        return customerService.getCustomerById(id);
    }

    @PostMapping("/create")
    public ResponseEntity<CustomerResponse> createCustomer(@Valid @RequestBody CustomerRequest request) {
        CustomerResponse created = customerService.createCustomer(request);
        return ResponseEntity.created(URI.create("/api/v0/customers/" + created.id())).body(created);
    }

    @PutMapping("/update/{id}")
    public CustomerResponse updateCustomer(@PathVariable("id") Long id, @Valid @RequestBody CustomerRequest request) {
        return customerService.updateCustomer(id, request);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> deleteCustomer(@PathVariable("id") Long id) {
        customerService.deleteCustomer(id);
        return ResponseEntity.noContent().build();
    }
}
