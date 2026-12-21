package com.novaid.repository;

import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RecoveryRequestRepository
        extends JpaRepository<RecoveryRequest, Long>, JpaSpecificationExecutor<RecoveryRequest> {

    boolean existsByItemIdAndSubmissionFingerprintAndCreatedAtAfter(
            Long itemId, String submissionFingerprint, Instant since);

    long countByItemIdAndFinderEmailIgnoreCaseAndStatus(
            Long itemId, String finderEmail, RecoveryStatus status);

    long countByItemIdAndCreatedAtAfter(Long itemId, Instant since);

    long countByOwnerIdAndStatus(Long ownerId, RecoveryStatus status);

    long countByStatus(RecoveryStatus status);

    void deleteByItemId(Long itemId);
}
