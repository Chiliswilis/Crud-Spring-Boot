package edu.tecmm.ksllg.crudspringboot.dto;

import edu.tecmm.ksllg.crudspringboot.model.Customer;

public record CustomerResponse(Long id, String name, Integer age) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getName(), customer.getAge());
    }
}
