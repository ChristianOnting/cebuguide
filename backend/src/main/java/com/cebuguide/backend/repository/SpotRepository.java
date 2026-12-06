package com.cebuguide.backend.repository;

import com.cebuguide.backend.model.Spot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SpotRepository extends JpaRepository<Spot, Long> {

    long countByCategoryId(Long categoryId);

    List<Spot> findByActiveTrueOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    /** Administrator search: keyword in name or description, and status ALL, ACTIVE, or INACTIVE. */
    @Query(value = """
            select s from Spot s
            where (lower(s.name) like lower(concat('%', :keyword, '%'))
                   or lower(s.description) like lower(concat('%', :keyword, '%')))
              and (:status = 'ALL'
                   or (:status = 'ACTIVE' and s.active = true)
                   or (:status = 'INACTIVE' and s.active = false))
            """,
            countQuery = """
            select count(s) from Spot s
            where (lower(s.name) like lower(concat('%', :keyword, '%'))
                   or lower(s.description) like lower(concat('%', :keyword, '%')))
              and (:status = 'ALL'
                   or (:status = 'ACTIVE' and s.active = true)
                   or (:status = 'INACTIVE' and s.active = false))
            """)
    Page<Spot> adminSearch(@Param("keyword") String keyword, @Param("status") String status, Pageable pageable);

    Page<Spot> findByActiveTrue(Pageable pageable);

    /** Directory search for tourists and guests: active spots only, keyword and category together (FR-002, FR-003, FR-005). */
    @Query(value = """
            select s from Spot s
            where s.active = true
              and (lower(s.name) like lower(concat('%', :keyword, '%'))
                   or lower(s.description) like lower(concat('%', :keyword, '%')))
              and (:categoryId = 0 or s.category.id = :categoryId)
            """,
            countQuery = """
            select count(s) from Spot s
            where s.active = true
              and (lower(s.name) like lower(concat('%', :keyword, '%'))
                   or lower(s.description) like lower(concat('%', :keyword, '%')))
              and (:categoryId = 0 or s.category.id = :categoryId)
            """)
    Page<Spot> publicSearch(@Param("keyword") String keyword, @Param("categoryId") long categoryId, Pageable pageable);
}
