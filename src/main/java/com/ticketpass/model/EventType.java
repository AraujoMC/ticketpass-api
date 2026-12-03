package com.ticketpass.model;

/**
 * Classifies whether a scheduled entry is a general event or a trip.
 * Trips require a non-blank destination.
 */
public enum EventType {
    EVENT,
    TRIP
}
