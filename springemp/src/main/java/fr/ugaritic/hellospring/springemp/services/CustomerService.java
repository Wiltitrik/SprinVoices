package fr.ugaritic.hellospring.springemp.services;

import fr.ugaritic.hellospring.springemp.models.Customer;
import fr.ugaritic.hellospring.springemp.repositories.CustomerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    public CustomerService(CustomerRepository customerRepository, PasswordEncoder passwordEncoder) {
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Customer save(Customer incoming) {
        if (incoming.getId() == null) {
            if (incoming.getPassword() == null || incoming.getPassword().isBlank()) {
                throw new IllegalArgumentException("Password is required for a new customer.");
            }
            incoming.setPassword(passwordEncoder.encode(incoming.getPassword()));
            return customerRepository.save(incoming);
        }

        Customer existing = customerRepository.findById(incoming.getId()).orElseThrow();
        existing.setName(incoming.getName());
        existing.setCorporateName(incoming.getCorporateName());
        existing.setAddress(incoming.getAddress());
        existing.setZipcode(incoming.getZipcode());
        existing.setCity(incoming.getCity());
        existing.setDelay(incoming.getDelay());
        existing.setUsername(incoming.getUsername());
        existing.setRole(incoming.getRole());

        if (incoming.getPassword() != null && !incoming.getPassword().isBlank()) {
            existing.setPassword(passwordEncoder.encode(incoming.getPassword()));
        }

        return customerRepository.save(existing);
    }
}

