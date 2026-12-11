package edu.tecmm.ksllg.crudspringboot.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import edu.tecmm.ksllg.crudspringboot.model.Customer;

@Repository 
public interface CustomerRepository extends JpaRepository<Customer, Long> {

}
