package fr.ugaritic.hellospring.springemp.controllers;

import fr.ugaritic.hellospring.springemp.models.Customer;
import fr.ugaritic.hellospring.springemp.models.InvoiceStatus;
import fr.ugaritic.hellospring.springemp.repositories.CustomerRepository;
import fr.ugaritic.hellospring.springemp.repositories.InvoiceRepository;
import fr.ugaritic.hellospring.springemp.services.InvoiceService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;

@Controller
@RequestMapping("/client")
public class ClientDashboardController {

    private final CustomerRepository customerRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceService invoiceService;

    public ClientDashboardController(
            CustomerRepository customerRepository,
            InvoiceRepository invoiceRepository,
            InvoiceService invoiceService
    ) {
        this.customerRepository = customerRepository;
        this.invoiceRepository = invoiceRepository;
        this.invoiceService = invoiceService;
    }

    @GetMapping
    public String dashboard(Authentication auth, Model model) {
        Customer customer = customerRepository.findByUsernameIgnoreCase(auth.getName()).orElseThrow();
        var invoices = invoiceRepository.findByCustomerId(customer.getId());

        var invoiceViews = invoices.stream()
                .map(inv -> new ClientInvoiceLine(
                        inv.getId(),
                        inv.getCreatedAt(),
                        invoiceService.calculateTotal(inv),
                        inv.getStatus()
                ))
                .sorted(Comparator.comparing(ClientInvoiceLine::getDate, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .toList();

        BigDecimal totalBalance = invoiceViews.stream()
                .map(ClientInvoiceLine::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal pendingTotal = invoiceViews.stream()
                .filter(v -> v.getStatus() != InvoiceStatus.PAID)
                .map(ClientInvoiceLine::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal paidTotal = invoiceViews.stream()
                .filter(v -> v.getStatus() == InvoiceStatus.PAID)
                .map(ClientInvoiceLine::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long pendingCount = invoiceViews.stream().filter(v -> v.getStatus() != InvoiceStatus.PAID).count();

        model.addAttribute("customer", customer);
        model.addAttribute("invoices", invoiceViews);
        model.addAttribute("total", totalBalance);
        model.addAttribute("aPayer", pendingTotal);
        model.addAttribute("payees", paidTotal);
        model.addAttribute("nbAPayer", pendingCount);

        return "client-dashboard";
    }

    private static final class ClientInvoiceLine {
        private final Long id;
        private final LocalDateTime date;
        private final BigDecimal amount;
        private final InvoiceStatus status;

        private ClientInvoiceLine(Long id, LocalDateTime date, BigDecimal amount, InvoiceStatus status) {
            this.id = id;
            this.date = date;
            this.amount = amount;
            this.status = status;
        }

        public Long getId() {
            return id;
        }

        public LocalDateTime getDate() {
            return date;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public InvoiceStatus getStatus() {
            return status;
        }
    }
}
