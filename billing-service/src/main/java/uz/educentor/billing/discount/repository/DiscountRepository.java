package uz.educentor.billing.discount.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.educentor.billing.discount.entity.Discount;

import java.util.List;
import java.util.UUID;

public interface DiscountRepository extends JpaRepository<Discount, UUID> {

    List<Discount> findByStudentIdOrderByValidFromDesc(UUID studentId);
}
