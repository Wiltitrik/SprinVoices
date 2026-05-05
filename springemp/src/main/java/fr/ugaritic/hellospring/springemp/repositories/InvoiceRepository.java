package fr.ugaritic.hellospring.springemp.repositories;

import fr.ugaritic.hellospring.springemp.models.Invoice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @EntityGraph(attributePaths = {"customer", "rows", "rows.product"})
    List<Invoice> findByCustomerId(Long customerId);

    @EntityGraph(attributePaths = {"customer", "rows", "rows.product"})
    Optional<Invoice> findWithDetailsById(Long id);

    @Override
    @EntityGraph(attributePaths = {"customer", "rows", "rows.product"})
    List<Invoice> findAll();
}

