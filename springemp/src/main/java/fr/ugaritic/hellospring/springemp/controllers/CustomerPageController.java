package fr.ugaritic.hellospring.springemp.controllers;

import fr.ugaritic.hellospring.springemp.models.Customer;
import fr.ugaritic.hellospring.springemp.repositories.CustomerRepository;
import fr.ugaritic.hellospring.springemp.services.CustomerService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/customers")
public class CustomerPageController {

    private final CustomerRepository repo;
    private final CustomerService customerService;

    public CustomerPageController(CustomerRepository repo, CustomerService customerService) {
        this.repo = repo;
        this.customerService = customerService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("customers", repo.findAll());
        return "customers";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("customer", new Customer());
        model.addAttribute("roles", Customer.CustomerRole.values());
        return "customer-form";
    }

    @PostMapping
    public String save(@ModelAttribute("customer") Customer customer) {
        customerService.save(customer);
        return "redirect:/customers";
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        Customer customer = repo.findById(id).orElseThrow();
        customer.setPassword("");
        model.addAttribute("customer", customer);
        model.addAttribute("roles", Customer.CustomerRole.values());
        return "customer-form";
    }

    @GetMapping("/delete/{id}")
    public String delete(@PathVariable Long id) {
        repo.deleteById(id);
        return "redirect:/customers";
    }

    @PostMapping("/delete/{id}")
    public String deletePost(@PathVariable Long id) {
        repo.deleteById(id);
        return "redirect:/customers";
    }
}

