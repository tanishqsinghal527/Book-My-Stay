package com.booking.booking.Services.BookingService.BookingSteps;

import com.booking.booking.Enums.ContextEnums;

import java.util.HashMap;
import java.util.Objects;

public interface IStep {

    public boolean execute(HashMap<ContextEnums, Object> context);
}
