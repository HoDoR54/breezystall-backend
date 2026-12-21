package com.breezystall.platform.audit.repository;

import com.breezystall.platform.audit.entity.PlatformAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface PlatformAuditRepository
        extends JpaRepository<PlatformAuditLog, UUID> {

    Page<PlatformAuditLog> findAllByRequestId(
            String requestId,
            Pageable pageable
    );


    List<PlatformAuditLog> findAllByRequestIdIn(
            Collection<String> requestIds,
            Sort sort
    );


    // Nullable filters use coalesce/self-compare instead of `:param is null` —
    // Postgres cannot infer the type of a null bind parameter, so the
    // `is null` form fails with "could not determine data type of parameter".
    String FILTERS = """
            (coalesce(:requestId, '') = '' or a.requestId = :requestId)
              and (coalesce(:success, a.success) = a.success)
              and (coalesce(:resource, '') = '' or a.resource = :resource)
              and a.createdAt >= coalesce(:dateFrom, a.createdAt)
              and a.createdAt <= coalesce(:dateTo, a.createdAt)
              and (coalesce(:search, '') = ''
                   or lower(a.description) like lower(concat('%', :search, '%'))
                   or lower(a.ipAddress) like lower(concat('%', :search, '%'))
                   or lower(str(a.userId)) like lower(concat('%', :search, '%'))
                   or lower(str(a.metadata)) like lower(concat('%', :search, '%')))
            """;


    @Query("""
            select a from PlatformAuditLog a
            where """ + FILTERS)
    Page<PlatformAuditLog> search(
            @Param("requestId") String requestId,
            @Param("success") Boolean success,
            @Param("resource") String resource,
            @Param("dateFrom") Instant dateFrom,
            @Param("dateTo") Instant dateTo,
            @Param("search") String search,
            Pageable pageable
    );


    @Query("""
            select a.requestId from PlatformAuditLog a
            where """ + FILTERS + """
            group by a.requestId
            order by max(a.createdAt) desc
            """)
    List<String> findRequestIds(
            @Param("requestId") String requestId,
            @Param("success") Boolean success,
            @Param("resource") String resource,
            @Param("dateFrom") Instant dateFrom,
            @Param("dateTo") Instant dateTo,
            @Param("search") String search,
            Pageable pageable
    );


    @Query("""
            select count(distinct a.requestId) from PlatformAuditLog a
            where """ + FILTERS)
    long countRequestIds(
            @Param("requestId") String requestId,
            @Param("success") Boolean success,
            @Param("resource") String resource,
            @Param("dateFrom") Instant dateFrom,
            @Param("dateTo") Instant dateTo,
            @Param("search") String search
    );


    @Query("select distinct a.resource from PlatformAuditLog a order by a.resource")
    List<String> findDistinctResources();
}
