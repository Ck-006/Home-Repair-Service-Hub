package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.RepairRequest;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {

    @Query("SELECT DISTINCT r FROM RepairRequest r JOIN FETCH r.owner JOIN r.tags t WHERE LOWER(t) = LOWER(:tag) ORDER BY r.id ASC")
    List<RepairRequest> findDistinctByTag(@Param("tag") String tag);

    @Query("SELECT r FROM RepairRequest r JOIN FETCH r.owner WHERE r.owner.id = :ownerId ORDER BY r.id ASC")
    List<RepairRequest> findByOwner_Id(@Param("ownerId") Long ownerId);
}
