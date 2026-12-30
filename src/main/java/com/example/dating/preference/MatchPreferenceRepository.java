package com.example.dating.preference;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MatchPreferenceRepository extends JpaRepository<MatchPreference, Long> {

    Optional<MatchPreference> findByUserIdAndDeletedAtIsNull(Long userId);

    Optional<MatchPreference> findByUserId(Long userId);
}
