package com.cdlms.appointment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    boolean existsByDoctorIdAndStatus(UUID doctorId, AppointmentStatus status);

    /** Next token number for the clinic day; callers hold the day's advisory lock (see AppointmentService). */
    @Query("SELECT COALESCE(MAX(a.queueNumber), 0) + 1 FROM Appointment a WHERE a.queueDate = :date")
    int nextQueueNumber(@Param("date") LocalDate date);

    /**
     * Visits that prevent the same patient from booking the same doctor again that day.
     * Cancelled and no-show appointments do not count because no consultation took place.
     */
    @Query("""
            SELECT count(a) > 0 FROM Appointment a
            WHERE a.patientId = :patientId AND a.doctorId = :doctorId
              AND a.scheduledAt >= :from AND a.scheduledAt < :to
              AND a.status IN (com.cdlms.appointment.AppointmentStatus.BOOKED,
                               com.cdlms.appointment.AppointmentStatus.CHECKED_IN,
                               com.cdlms.appointment.AppointmentStatus.IN_CONSULTATION,
                               com.cdlms.appointment.AppointmentStatus.COMPLETED)
            """)
    boolean hasLiveBooking(@Param("patientId") UUID patientId, @Param("doctorId") UUID doctorId,
                           @Param("from") Instant from, @Param("to") Instant to);

    /** Serialises token numbering for one clinic day across concurrent requests. */
    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(hashtext('queue:' || CAST(:date AS text)))",
            nativeQuery = true)
    int lockQueueDay(@Param("date") LocalDate date);
}
