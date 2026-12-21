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

const keys = {
  publicEvents: ['events'] as const,
  list: (filters: EventFilters) => ['events', 'list', filters] as const,
  detail: (id: string) => ['events', 'detail', id] as const,
  categories: ['events', 'categories'] as const,
  organizerList: ['organizer-events'] as const,
  organizerDetail: (id: string) => ['organizer-events', id] as const,
}

export const useEvents = (filters: EventFilters) =>
  useQuery({
    queryKey: keys.list(filters),
    queryFn: () => listEvents(filters),
    placeholderData: keepPreviousData,
  })

export const useEvent = (id: string) =>
  useQuery({ queryKey: keys.detail(id), queryFn: () => getEvent(id), retry: false })

export const useCategories = () =>
  useQuery({ queryKey: keys.categories, queryFn: listCategories, staleTime: Infinity })

export const useOrganizerEvents = () =>
  useQuery({ queryKey: keys.organizerList, queryFn: listOrganizerEvents })

export const useOrganizerEvent = (id: string) =>
  useQuery({ queryKey: keys.organizerDetail(id), queryFn: () => getOrganizerEvent(id), retry: false })

export function useCreateEvent() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: EventInput) => createEvent(input),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: keys.organizerList })
      void queryClient.invalidateQueries({ queryKey: keys.publicEvents })
    },
  })
}

export function useUpdateEvent(id: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: EventInput) => updateEvent(id, input),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: keys.organizerList })
      void queryClient.invalidateQueries({ queryKey: keys.publicEvents })
    },
  })
}

export function usePublishEvent() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => publishEvent(id),
    onSuccess: (published) => {
      queryClient.setQueryData<EventDto[]>(keys.organizerList, (events) =>
        events?.map((event) => (event.id === published.id ? published : event)),
      )
      queryClient.setQueryData(keys.organizerDetail(published.id), published)
      void queryClient.invalidateQueries({ queryKey: keys.publicEvents })
    },
  })
}

export const useUploadPoster = () => useMutation({ mutationFn: (file: File) => uploadPoster(file) })
