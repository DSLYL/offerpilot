package com.offerpilot.statussignal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InboxConfigRepository extends JpaRepository<InboxConfig, Long> {

    Optional<InboxConfig> findByUserId(Long userId);
}
