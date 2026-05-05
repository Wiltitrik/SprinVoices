package fr.ugaritic.hellospring.springemp.controllers;

import fr.ugaritic.hellospring.springemp.models.Customer;
import fr.ugaritic.hellospring.springemp.models.Invoice;
import fr.ugaritic.hellospring.springemp.repositories.CustomerRepository;
import fr.ugaritic.hellospring.springemp.repositories.InvoiceRepository;
import fr.ugaritic.hellospring.springemp.repositories.ProductRepository;
import fr.ugaritic.hellospring.springemp.services.InvoicePdfService;
import fr.ugaritic.hellospring.springemp.services.InvoiceService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@Controller
@RequestMapping("/invoices")
public class InvoicePageController {

    private final InvoiceRepository invoiceRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final InvoiceService invoiceService;
    private final InvoicePdfService invoicePdfService;

    public InvoicePageController(
            InvoiceRepository invoiceRepository,
            CustomerRepository customerRepository,
            ProductRepository productRepository,
            InvoiceService invoiceService,
            InvoicePdfService invoicePdfService
    ) {
        this.invoiceRepository = invoiceRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.invoiceService = invoiceService;
        this.invoicePdfService = invoicePdfService;
    }

    @GetMapping
    public String list(Authentication auth, Model model) {
        boolean isAdmin = isAdmin(auth);
        var invoices = isAdmin
                ? invoiceRepository.findAll()
                : invoiceRepository.findByCustomerId(currentCustomer(auth).getId());

        model.addAttribute("invoices", invoices);
        model.addAttribute("isAdmin", isAdmin);

        if (isAdmin) {
            model.addAttribute("customers", customerRepository.findAll());
        }
        return "invoices";
    }

    @PostMapping
    public String create(Authentication auth, @RequestParam("customerId") Long customerId) {
        requireAdmin(auth);
        invoiceService.createInvoice(customerId);
        return "redirect:/invoices";
    }

    @GetMapping("/{id}")
    public String details(Authentication auth, @PathVariable Long id, Model model) {
        boolean isAdmin = isAdmin(auth);
        Invoice invoice = invoiceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!isAdmin && !invoiceBelongsToCurrentCustomer(invoice, auth)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        BigDecimal total = invoiceService.calculateTotal(invoice);
        model.addAttribute("invoice", invoice);
        model.addAttribute("total", total);
        model.addAttribute("isAdmin", isAdmin);
        if (isAdmin) {
            model.addAttribute("products", productRepository.findAll());
        }
        return "invoice-details";
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(Authentication auth, @PathVariable Long id) {
        boolean isAdmin = isAdmin(auth);
        Invoice invoice = invoiceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!isAdmin && !invoiceBelongsToCurrentCustomer(invoice, auth)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        var total = invoiceService.calculateTotal(invoice);
        byte[] pdf = invoicePdfService.renderInvoicePdf(invoice, total);

        String filename = "facture-" + invoice.getId() + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(pdf);
    }

    @PostMapping("/{id}/add-product")
    public String addProduct(
            Authentication auth,
            @PathVariable Long id,
            @RequestParam("productId") Long productId,
            @RequestParam("quantity") Integer quantity
    ) {
        requireAdmin(auth);
        invoiceService.addProductToInvoice(id, productId, quantity == null ? 0 : quantity);
        return "redirect:/invoices/" + id;
    }

    @PostMapping("/{id}/invoice")
    public String invoice(Authentication auth, @PathVariable Long id) {
        requireAdmin(auth);
        invoiceService.invoiceInvoice(id);
        return "redirect:/invoices/" + id;
    }

    @PostMapping("/{id}/pay")
    public String pay(Authentication auth, @PathVariable Long id) {
        requireAdmin(auth);
        invoiceService.payInvoice(id);
        return "redirect:/invoices/" + id;
    }

    private Customer currentCustomer(Authentication auth) {
        return customerRepository.findByUsernameIgnoreCase(auth.getName()).orElseThrow();
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void requireAdmin(Authentication auth) {
        if (!isAdmin(auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private boolean invoiceBelongsToCurrentCustomer(Invoice invoice, Authentication auth) {
        Customer current = currentCustomer(auth);
        return invoice.getCustomer() != null
                && invoice.getCustomer().getId() != null
                && invoice.getCustomer().getId().equals(current.getId());
    }
}

