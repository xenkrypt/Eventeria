package com.eventeria.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eventeria.auth.entity.Role;
import com.eventeria.auth.entity.User;
import com.eventeria.auth.repository.UserRepository;
import com.eventeria.common.exception.BadRequestException;
import com.eventeria.common.exception.ConflictException;
import com.eventeria.common.exception.ForbiddenOperationException;
import com.eventeria.common.exception.ResourceNotFoundException;
import com.eventeria.events.dto.EventRequest;
import com.eventeria.events.dto.EventSearchParams;
import com.eventeria.events.entity.Event;
import com.eventeria.events.entity.EventCategory;
import com.eventeria.events.entity.EventStatus;
import com.eventeria.events.repository.EventRepository;
import com.eventeria.events.service.EventService;
import com.eventeria.inventory.service.InventoryService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    private static final Instant NOW = Instant.parse("2030-06-01T10:00:00Z");

    @Mock
    private EventRepository events;

    @Mock
    private UserRepository users;

    @Mock
    private InventoryService inventory;

    private EventService service;
    private final User owner = User.builder().id(UUID.randomUUID()).role(Role.ORGANIZER).build();

    @BeforeEach
    void setUp() {
        service = new EventService(events, users, inventory, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private EventRequest request(String title, Instant startsAt) {
        return new EventRequest(title, "  ", EventCategory.TECH, " Pune ", startsAt, "", 2500, 80);
    }

    private Event existing(EventStatus status, Instant startsAt) {
        return Event.builder().id(UUID.randomUUID()).organizer(owner).title("Old").category(EventCategory.MUSIC)
                .location("Chennai").startsAt(startsAt).priceCents(0).capacity(10).status(status).build();
    }

    @Test
    void createSavesTrimmedDraftOwnedByOrganizer() {
        when(users.getReferenceById(owner.getId())).thenReturn(owner);
        when(events.save(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = service.create(owner.getId(), request("  Dev Conf ", NOW.plusSeconds(3600)));

        assertThat(response.status()).isEqualTo(EventStatus.DRAFT);
        assertThat(response.organizerId()).isEqualTo(owner.getId());
        assertThat(response.title()).isEqualTo("Dev Conf");
        assertThat(response.location()).isEqualTo("Pune");
        assertThat(response.description()).isNull();
        assertThat(response.posterUrl()).isNull();
    }

    @Test
    void updateRejectsNonOwner() {
        Event event = existing(EventStatus.DRAFT, NOW.plusSeconds(60));
        when(events.findById(event.getId())).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.update(UUID.randomUUID(), event.getId(), request("X", NOW.plusSeconds(60))))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void updateRejectsCancelledEvent() {
        Event event = existing(EventStatus.CANCELLED, NOW.plusSeconds(60));
        when(events.findById(event.getId())).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.update(owner.getId(), event.getId(), request("X", NOW.plusSeconds(60))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void updateOfMissingEventIsNotFound() {
        UUID id = UUID.randomUUID();
        when(events.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(owner.getId(), id, request("X", NOW.plusSeconds(60))))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateAppliesChangesAndKeepsStatus() {
        Event event = existing(EventStatus.PUBLISHED, NOW.plusSeconds(60));
        event.setCapacity(80);
        when(events.findById(event.getId())).thenReturn(Optional.of(event));
        when(events.saveAndFlush(event)).thenReturn(event);

        var response = service.update(owner.getId(), event.getId(), request("Renamed", NOW.plusSeconds(7200)));

        assertThat(response.title()).isEqualTo("Renamed");
        assertThat(response.category()).isEqualTo(EventCategory.TECH);
        assertThat(response.status()).isEqualTo(EventStatus.PUBLISHED);
    }

    @Test
    void updateRejectsCapacityChangeOncePublished() {
        Event event = existing(EventStatus.PUBLISHED, NOW.plusSeconds(60));
        when(events.findById(event.getId())).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.update(owner.getId(), event.getId(), request("X", NOW.plusSeconds(60))))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Capacity");
    }

    @Test
    void updateAllowsCapacityChangeWhileDraft() {
        Event event = existing(EventStatus.DRAFT, NOW.plusSeconds(60));
        when(events.findById(event.getId())).thenReturn(Optional.of(event));
        when(events.saveAndFlush(event)).thenReturn(event);

        assertThat(service.update(owner.getId(), event.getId(), request("X", NOW.plusSeconds(60))).capacity())
                .isEqualTo(80);
    }

    @Test
    void publishMovesDraftToPublishedAndOpensInventory() {
        Event event = existing(EventStatus.DRAFT, NOW.plusSeconds(60));
        when(events.findById(event.getId())).thenReturn(Optional.of(event));
        when(events.saveAndFlush(event)).thenReturn(event);

        assertThat(service.publish(owner.getId(), event.getId()).status()).isEqualTo(EventStatus.PUBLISHED);
        verify(inventory).open(event.getId(), 10);
    }

    @Test
    void publishRejectsNonDraft() {
        Event event = existing(EventStatus.PUBLISHED, NOW.plusSeconds(60));
        when(events.findById(event.getId())).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.publish(owner.getId(), event.getId()))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void publishRejectsPastStartTime() {
        Event event = existing(EventStatus.DRAFT, NOW.minusSeconds(60));
        when(events.findById(event.getId())).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.publish(owner.getId(), event.getId()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void publishRejectsNonOwner() {
        Event event = existing(EventStatus.DRAFT, NOW.plusSeconds(60));
        when(events.findById(event.getId())).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.publish(UUID.randomUUID(), event.getId()))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void getPublishedHidesDraftsAndMissingEvents() {
        Event draft = existing(EventStatus.DRAFT, NOW.plusSeconds(60));
        when(events.findById(draft.getId())).thenReturn(Optional.of(draft));
        UUID missing = UUID.randomUUID();
        when(events.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPublished(draft.getId())).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.getPublished(missing)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void searchRejectsInvertedDateRange() {
        var params = new EventSearchParams(null, null, null, LocalDate.parse("2030-07-10"),
                LocalDate.parse("2030-07-01"));

        assertThatThrownBy(() -> service.search(params, 0, 10)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void searchClampsPageAndSize() {
        when(events.findAll(ArgumentMatchers.<Specification<Event>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service.search(new EventSearchParams(null, null, null, null, null), -3, 1000);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(events).findAll(ArgumentMatchers.<Specification<Event>>any(), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(50);
    }

    @Test
    void categoriesListsEveryEnumValue() {
        assertThat(service.categories()).containsExactly(
                "MUSIC", "TECH", "COLLEGE_FEST", "WORKSHOP", "CONFERENCE", "SPORTS", "OTHER");
    }
}
