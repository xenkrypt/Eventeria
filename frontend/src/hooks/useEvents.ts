import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  createEvent,
  getEvent,
  getOrganizerEvent,
  listCategories,
  listEvents,
  listOrganizerEvents,
  publishEvent,
  updateEvent,
  uploadPoster,
} from '@/api/events'
import type { EventDto, EventFilters, EventInput } from '@/types/events'

export const eventKeys = {
  publicEvents: ['events'] as const,
  list: (filters: EventFilters) => ['events', 'list', filters] as const,
  detail: (id: string) => ['events', 'detail', id] as const,
  categories: ['events', 'categories'] as const,
  organizerList: ['organizer-events'] as const,
  organizerDetail: (id: string) => ['organizer-events', id] as const,
}

export const useEvents = (filters: EventFilters) =>
  useQuery({
    queryKey: eventKeys.list(filters),
    queryFn: () => listEvents(filters),
    placeholderData: keepPreviousData,
  })

export const useEvent = (id: string, refetchIntervalMs?: number) =>
  useQuery({
    queryKey: eventKeys.detail(id),
    queryFn: () => getEvent(id),
    retry: false,
    refetchInterval: refetchIntervalMs,
  })

export const useCategories = () =>
  useQuery({ queryKey: eventKeys.categories, queryFn: listCategories, staleTime: Infinity })

export const useOrganizerEvents = () =>
  useQuery({ queryKey: eventKeys.organizerList, queryFn: listOrganizerEvents })

export const useOrganizerEvent = (id: string) =>
  useQuery({ queryKey: eventKeys.organizerDetail(id), queryFn: () => getOrganizerEvent(id), retry: false })

export function useCreateEvent() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: EventInput) => createEvent(input),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: eventKeys.organizerList })
      void queryClient.invalidateQueries({ queryKey: eventKeys.publicEvents })
    },
  })
}

export function useUpdateEvent(id: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: EventInput) => updateEvent(id, input),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: eventKeys.organizerList })
      void queryClient.invalidateQueries({ queryKey: eventKeys.publicEvents })
    },
  })
}

export function usePublishEvent() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => publishEvent(id),
    onSuccess: (published) => {
      queryClient.setQueryData<EventDto[]>(eventKeys.organizerList, (events) =>
        events?.map((event) => (event.id === published.id ? published : event)),
      )
      queryClient.setQueryData(eventKeys.organizerDetail(published.id), published)
      void queryClient.invalidateQueries({ queryKey: eventKeys.publicEvents })
    },
  })
}

export const useUploadPoster = () => useMutation({ mutationFn: (file: File) => uploadPoster(file) })
