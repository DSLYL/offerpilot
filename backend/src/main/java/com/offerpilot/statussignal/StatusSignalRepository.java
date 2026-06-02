package com.offerpilot.statussignal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StatusSignalRepository extends JpaRepository<StatusSignal, Long> {

    List<StatusSignal> findTop12ByUserIdOrderByReceivedAtDesc(Long userId);

    List<StatusSignal> findByApplicationIdOrderByReceivedAtDesc(Long applicationId);

    long countByUserId(Long userId);

    long countByUserIdAndOutcome(Long userId, SignalOutcome outcome);

    boolean existsByContentHash(String contentHash);

    Optional<StatusSignal> findByContentHash(String contentHash);

    @Query("""
            select count(signal)
            from StatusSignal signal
            where signal.userId = :userId
              and signal.outcome = :outcome
              and signal.detectedRound in :rounds
            """)
    long countRoundOutcome(
            @Param("userId") Long userId,
            @Param("rounds") Collection<String> rounds,
            @Param("outcome") SignalOutcome outcome
    );
}
