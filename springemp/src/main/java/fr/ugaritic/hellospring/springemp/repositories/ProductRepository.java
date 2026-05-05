package fr.ugaritic.hellospring.springemp.repositories;

import fr.ugaritic.hellospring.springemp.models.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
}

