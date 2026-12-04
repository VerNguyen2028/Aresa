package com.aresa.rec.application.port.out;

import com.aresa.rec.application.port.out.InterviewEvents.Event;

public interface InterviewEventDelivery {
    void publish(Event event);
}
