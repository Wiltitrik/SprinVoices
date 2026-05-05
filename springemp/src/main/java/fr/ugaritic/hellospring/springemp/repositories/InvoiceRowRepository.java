package fr.ugaritic.hellospring.springemp.repositories;

import fr.ugaritic.hellospring.springemp.models.InvoiceRow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InvoiceRowRepository extends JpaRepository<InvoiceRow, Long> {
    List<InvoiceRow> findByInvoiceId(Long invoiceId);
}

