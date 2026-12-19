package net.riyad.creditservice.repository;

import net.riyad.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    Optional<CreditRequest> findByReference(String reference);
    boolean existsByReference(String reference);
    List<CreditRequest> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<CreditRequest> findAllByOrderByCreatedAtDesc();
}
