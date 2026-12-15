package com.ticketpass.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.boot.test.mock.mockito.MockBean;

import com.ticketpass.repository.EventRepository;
import com.ticketpass.repository.TicketTypeRepository;
import com.ticketpass.model.Event;

import static org.mockito.Mockito.*;

import java.util.Optional;

@SpringBootTest
 class EventServiceCacheTest {

    @Autowired
    private EventService eventService;

    @Autowired
    private CacheManager cacheManager;

    @MockBean
    private EventRepository eventRepository;

    @MockBean
    private TicketTypeRepository ticketTypeRepository;

    //Verifies that repeated event lookups use the cache.

    @Test
    void shouldCacheEventAfterFirstLookup() {
        cacheManager.getCache("events").clear();
        Event event = new Event();

        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        eventService.getOrThrow(1L);
        eventService.getOrThrow(1L);

        verify(eventRepository, times(1)).findById(1L);
    }

}
