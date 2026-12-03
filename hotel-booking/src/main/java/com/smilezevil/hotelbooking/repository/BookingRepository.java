package com.smilezevil.hotelbooking.repository;

import com.smilezevil.hotelbooking.entity.Booking;
import com.smilezevil.hotelbooking.report.BookingExportRow;
import jakarta.persistence.QueryHint;
import org.hibernate.jpa.HibernateHints;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    String REPORT_FILTER = " where (cast(:from as LocalDate) is null or b.checkInDate >= :from)"
            + " and (cast(:to as LocalDate) is null or b.checkInDate <= :to)"
            + " and (:status is null or b.status = :status)";

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Booking b set b.status = :newStatus "
            + "where b.status = :currentStatus and b.checkInDate < :threshold")
    int updateStatusWhereCheckInBefore(@Param("currentStatus") String currentStatus,
                                       @Param("newStatus") String newStatus,
                                       @Param("threshold") LocalDate threshold);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Booking b set b.status = :newStatus "
            + "where b.status = :currentStatus and b.checkOutDate < :threshold")
    int updateStatusWhereCheckOutBefore(@Param("currentStatus") String currentStatus,
                                        @Param("newStatus") String newStatus,
                                        @Param("threshold") LocalDate threshold);

    @EntityGraph(attributePaths = {"room", "room.hotel", "guest"})
    Optional<Booking> findWithDetailsById(Long id);

    @Query("select count(b) from Booking b" + REPORT_FILTER)
    long countForReport(@Param("from") LocalDate from,
                        @Param("to") LocalDate to,
                        @Param("status") String status);

    @Query("select b from Booking b join fetch b.room r join fetch r.hotel join fetch b.guest" + REPORT_FILTER
            + " order by b.checkInDate, b.id")
    List<Booking> findForReport(@Param("from") LocalDate from,
                                @Param("to") LocalDate to,
                                @Param("status") String status);

    @QueryHints(@QueryHint(name = HibernateHints.HINT_FETCH_SIZE, value = "500"))
    @Query("select new com.smilezevil.hotelbooking.report.BookingExportRow(b.id, g.firstName, g.lastName,"
            + " g.email, h.name, r.roomNumber, b.checkInDate, b.checkOutDate, b.status, b.totalPrice)"
            + " from Booking b join b.guest g join b.room r join r.hotel h" + REPORT_FILTER
            + " order by b.checkInDate, b.id")
    Stream<BookingExportRow> streamForExport(@Param("from") LocalDate from,
                                             @Param("to") LocalDate to,
                                             @Param("status") String status);
}