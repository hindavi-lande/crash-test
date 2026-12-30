package com.example.dating.profile;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProfileRepository extends JpaRepository<Profile, Long> {

    Optional<Profile> findByUserIdAndDeletedAtIsNull(Long userId);

    @Query("select p from Profile p join p.user u "
            + "where p.deletedAt is null and u.deletedAt is null and u.id <> :excludeUserId")
    Page<Profile> findActiveProfilesExcludingUser(@Param("excludeUserId") Long excludeUserId, Pageable pageable);

    @Query("select p from Profile p join p.user u "
            + "where p.deletedAt is null and u.deletedAt is null and u.id <> :excludeUserId "
            + "order by p.id asc")
    List<Profile> findActiveProfilesExcludingUser(@Param("excludeUserId") Long excludeUserId);
}
