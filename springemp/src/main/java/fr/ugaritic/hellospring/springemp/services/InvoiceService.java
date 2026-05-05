package fr.ugaritic.hellospring.springemp.services;

import fr.ugaritic.hellospring.springemp.models.Customer;
import fr.ugaritic.hellospring.springemp.models.Invoice;
import fr.ugaritic.hellospring.springemp.models.InvoiceRow;
import fr.ugaritic.hellospring.springemp.models.InvoiceStatus;
import fr.ugaritic.hellospring.springemp.models.Product;
import fr.ugaritic.hellospring.springemp.repositories.CustomerRepository;
import fr.ugaritic.hellospring.springemp.repositories.InvoiceRepository;
import fr.ugaritic.hellospring.springemp.repositories.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            CustomerRepository customerRepository,
            ProductRepository productRepository
    ) {
        this.invoiceRepository = invoiceRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public Invoice createInvoice(Long customerId) {
        Customer customer = customerRepository.findById(customerId).orElseThrow();

        Invoice invoice = new Invoice();
        invoice.setCustomer(customer);
        invoice.setStatus(InvoiceStatus.CREATED);
        invoice.setCreatedAt(LocalDateTime.now());
        return invoiceRepository.save(invoice);
    }

    @Transactional
    public Invoice addProductToInvoice(Long invoiceId, Long productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be > 0.");
        }

        Invoice invoice = invoiceRepository.findWithDetailsById(invoiceId).orElseThrow();
        if (invoice.getStatus() != InvoiceStatus.CREATED) {
            throw new IllegalStateException("Cannot add products when invoice is " + invoice.getStatus());
        }

        Product product = productRepository.findById(productId).orElseThrow();

        Optional<InvoiceRow> existing = invoice.getRows().stream()
                .filter(r -> r.getProduct() != null && productId.equals(r.getProduct().getId()))
                .findFirst();

        if (existing.isPresent()) {
            InvoiceRow row = existing.get();
            row.setQuantity((row.getQuantity() == null ? 0 : row.getQuantity()) + quantity);
        } else {
            InvoiceRow row = new InvoiceRow();
            row.setInvoice(invoice);
            row.setProduct(product);
            row.setQuantity(quantity);
            invoice.getRows().add(row);
        }

        return invoiceRepository.save(invoice);
    }

    @Transactional
    public Invoice invoiceInvoice(Long invoiceId) {
        Invoice invoice = invoiceRepository.findById(invoiceId).orElseThrow();
        if (invoice.getStatus() != InvoiceStatus.CREATED) {
            throw new IllegalStateException("Only a CREATED invoice can be invoiced.");
        }
        invoice.setStatus(InvoiceStatus.INVOICED);
        invoice.setInvoicedAt(LocalDateTime.now());
        return invoiceRepository.save(invoice);
    }

    @Transactional
    public Invoice payInvoice(Long invoiceId) {
        Invoice invoice = invoiceRepository.findById(invoiceId).orElseThrow();
        if (invoice.getStatus() != InvoiceStatus.INVOICED) {
            throw new IllegalStateException("Only an INVOICED invoice can be paid.");
        }
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaidAt(LocalDateTime.now());
        return invoiceRepository.save(invoice);
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateTotal(Invoice invoice) {
        if (invoice.getRows() == null) return BigDecimal.ZERO;

        return invoice.getRows().stream()
                .map(row -> {
                    if (row.getProduct() == null || row.getProduct().getPrice() == null) return BigDecimal.ZERO;
                    int qty = row.getQuantity() == null ? 0 : row.getQuantity();
                    return row.getProduct().getPrice().multiply(BigDecimal.valueOf(qty));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}

