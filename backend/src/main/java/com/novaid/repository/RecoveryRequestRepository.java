package com.novaid.repository;

import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecoveryRequestRepository
        extends JpaRepository<RecoveryRequest, Long>, JpaSpecificationExecutor<RecoveryRequest> {

    boolean existsByItemIdAndSubmissionFingerprintAndCreatedAtAfter(
            Long itemId, String submissionFingerprint, Instant since);

    long countByItemIdAndFinderEmailIgnoreCaseAndStatus(
            Long itemId, String finderEmail, RecoveryStatus status);

    long countByItemIdAndCreatedAtAfter(Long itemId, Instant since);

    long countByOwnerIdAndStatus(Long ownerId, RecoveryStatus status);

    long countByStatus(RecoveryStatus status);

    @Query("SELECT r.status AS status, COUNT(r) AS total FROM RecoveryRequest r WHERE r.owner.id = :ownerId GROUP BY r.status")
    List<RecoveryStatusCount> countStatusBreakdownByOwnerId(@Param("ownerId") Long ownerId);

    @Query("SELECT r.status AS status, COUNT(r) AS total FROM RecoveryRequest r GROUP BY r.status")
    List<RecoveryStatusCount> countAllStatusBreakdown();

    void deleteByItemId(Long itemId);

    /**
     * Projection for aggregated recovery request counts grouped by RecoveryStatus.
     */
    interface RecoveryStatusCount {
        RecoveryStatus getStatus();

        long getTotal();
    }
}
