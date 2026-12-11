package edu.tecmm.ksllg.crudspringboot.service;

import java.util.List;

import edu.tecmm.ksllg.crudspringboot.dto.CustomerRequest;
import edu.tecmm.ksllg.crudspringboot.dto.CustomerResponse;

public interface CustomerService {

    List<CustomerResponse> getAllCustomers();

    CustomerResponse getCustomerById(Long id);

    CustomerResponse createCustomer(CustomerRequest request);

    CustomerResponse updateCustomer(Long id, CustomerRequest request);

    void deleteCustomer(Long id);
}
