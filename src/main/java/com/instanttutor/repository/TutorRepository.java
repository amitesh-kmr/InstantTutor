package com.instanttutor.repository;

import com.instanttutor.domain.Tutor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

public interface TutorRepository extends JpaRepository<Tutor, UUID> {
    @Query(value = """
      select t.* from tutors t
      where t.approved = true and t.active = true
        and lower(t.subject) = lower(:subject)
        and st_dwithin(
          geography(st_setsrid(st_makepoint(t.longitude, t.latitude), 4326)),
          geography(st_setsrid(st_makepoint(:lng, :lat), 4326)),
          :radius * 1000
        )
        and st_dwithin(
          geography(st_setsrid(st_makepoint(t.longitude, t.latitude), 4326)),
          geography(st_setsrid(st_makepoint(:lng, :lat), 4326)),
          t.radius_km * 1000
        )
      order by geography(st_setsrid(st_makepoint(t.longitude, t.latitude), 4326))
               <-> geography(st_setsrid(st_makepoint(:lng, :lat), 4326))
      """, nativeQuery = true)
    List<Tutor> findNearby(@Param("lat") double lat, @Param("lng") double lng,
                           @Param("radius") double radius, @Param("subject") String subject);

    Optional<Tutor> findByUserId(UUID userId);
}
