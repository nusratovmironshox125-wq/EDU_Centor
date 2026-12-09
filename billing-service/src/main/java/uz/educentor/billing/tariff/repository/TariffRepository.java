package uz.educentor.billing.tariff.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.educentor.billing.tariff.entity.Tariff;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TariffRepository extends JpaRepository<Tariff, UUID> {

    Optional<Tariff> findFirstByGroupIdAndValidFromLessThanEqualOrderByValidFromDesc(UUID groupId, String period);

    Optional<Tariff> findByGroupIdAndValidFrom(UUID groupId, String validFrom);

    List<Tariff> findByGroupIdOrderByValidFromDesc(UUID groupId);

    List<Tariff> findAllByOrderByValidFromDesc();
}
