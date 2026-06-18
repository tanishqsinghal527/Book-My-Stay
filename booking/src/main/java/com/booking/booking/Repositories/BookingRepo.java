package com.booking.booking.Repositories;

import com.booking.booking.Entities.BookingEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface BookingRepo extends JpaRepository<BookingEntity, UUID> {
}
