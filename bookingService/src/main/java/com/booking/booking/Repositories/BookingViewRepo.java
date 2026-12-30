package com.booking.booking.Repositories;

import com.booking.booking.Entities.BookingViewEntity;
import com.booking.booking.Enums.StayStatusEnums;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


import java.util.List;
import java.util.UUID;

@Repository
public interface BookingViewRepo extends JpaRepository<BookingViewEntity, UUID> {

    List<BookingViewEntity> findByUserIdAndStayStatus(UUID userId, StayStatusEnums stayStatus, Pageable pageable);

    List<BookingViewEntity> findByPropertyIdAndStayStatus(UUID propertyId, StayStatusEnums stayStatus, Pageable pageable);

    List<BookingViewEntity> findByPropertyIdAndHostIdAndStayStatus(UUID propertyId, UUID hostId, StayStatusEnums stayStatus, Pageable pageable);

    List<BookingViewEntity> findByHostIdAndStayStatus(UUID userId, StayStatusEnums stayStatus, Pageable pageable);

    List<BookingViewEntity> findByGuestNameAndStayStatus(String guestName,StayStatusEnums stayStatus,Pageable pageable);


}
