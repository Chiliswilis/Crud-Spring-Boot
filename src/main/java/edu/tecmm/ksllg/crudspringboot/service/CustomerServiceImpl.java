package edu.tecmm.ksllg.crudspringboot.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.tecmm.ksllg.crudspringboot.dto.CustomerRequest;
import edu.tecmm.ksllg.crudspringboot.dto.CustomerResponse;
import edu.tecmm.ksllg.crudspringboot.exception.ResourceNotFoundException;
import edu.tecmm.ksllg.crudspringboot.model.Customer;
import edu.tecmm.ksllg.crudspringboot.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor // inyección por constructor en lugar de @Autowired en el campo
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;

    @Override
    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllCustomers() {
        return customerRepository.findAll().stream().map(CustomerResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long id) {
        return CustomerResponse.from(findCustomer(id));
    }

    @Override
    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {
        Customer customer = new Customer();
        apply(customer, request);
        return CustomerResponse.from(customerRepository.save(customer));
    }

    /** Antes, si el id no existía, saveAndFlush creaba un registro nuevo; ahora responde 404. */
    @Override
    @Transactional
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        Customer customer = findCustomer(id);
        apply(customer, request);
        return CustomerResponse.from(customerRepository.save(customer));
    }

    @Override
    @Transactional
    public void deleteCustomer(Long id) {
        customerRepository.delete(findCustomer(id));
    }

    private Customer findCustomer(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    private static void apply(Customer customer, CustomerRequest request) {
        customer.setName(request.name().trim());
        customer.setAge(request.age());
    }
}
