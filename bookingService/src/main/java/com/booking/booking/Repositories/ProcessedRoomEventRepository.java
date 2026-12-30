package com.booking.booking.Repositories;

import com.booking.booking.Entities.ProcessedRoomEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ProcessedRoomEventRepository extends JpaRepository<ProcessedRoomEventEntity, UUID> {
}
