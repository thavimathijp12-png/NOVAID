package com.novaid.repository;

import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DigitalItemRepository
        extends JpaRepository<DigitalItem, Long>, JpaSpecificationExecutor<DigitalItem> {

    boolean existsByUniqueItemCode(String uniqueItemCode);

    boolean existsByPublicToken(String publicToken);

    Optional<DigitalItem> findByPublicToken(String publicToken);

    long countByOwnerId(Long ownerId);

    long countByOwnerIdAndStatus(Long ownerId, ItemStatus status);

    @Query("SELECT COUNT(i) FROM DigitalItem i WHERE i.owner.id = :ownerId AND (i.status = com.novaid.entity.ItemStatus.LOST OR i.lostModeActive = true)")
    long countLostByOwnerId(@Param("ownerId") Long ownerId);

    List<DigitalItem> findTop5ByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    long countByStatus(ItemStatus status);

    @Query("SELECT COUNT(i) FROM DigitalItem i WHERE i.status = com.novaid.entity.ItemStatus.LOST OR i.lostModeActive = true")
    long countAllLostItems();

    @Query("SELECT i.owner.id, COUNT(i) FROM DigitalItem i WHERE i.owner.id IN :ownerIds GROUP BY i.owner.id")
    List<Object[]> countItemsByOwnerIds(@Param("ownerIds") List<Long> ownerIds);

    @Query("SELECT i.status AS status, COUNT(i) AS total FROM DigitalItem i WHERE i.owner.id = :ownerId GROUP BY i.status")
    List<ItemStatusCount> countStatusBreakdownByOwnerId(@Param("ownerId") Long ownerId);

    @Query("SELECT i.status AS status, COUNT(i) AS total FROM DigitalItem i GROUP BY i.status")
    List<ItemStatusCount> countAllStatusBreakdown();

    /**
     * Projection for aggregated item counts grouped by ItemStatus.
     */
    interface ItemStatusCount {
        ItemStatus getStatus();

        long getTotal();
    }
}
