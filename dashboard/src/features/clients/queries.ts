import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'

import { clientsApi, clientUsersApi } from '@/api/client'
import { errorMessage } from '@/api/errors'
import type { ClientRequest, ClientUser, ClientUserRequest, LocationRequest } from '@/api/generated'
import { useAgencyFeatures } from '@/features/settings/queries'
import { shiftKeys } from '@/features/shifts/queries'

export const PAGE_SIZE = 20

/** A client's page looks its client up among all of them; the API caps a page at 100. */
const ALL_CLIENTS_SIZE = 100

export const clientKeys = {
  root: ['clients'] as const,
  list: (page: number) => ['clients', 'list', page] as const,
  all: ['clients', 'all'] as const,
  users: (clientId: string) => ['client-users', clientId] as const,
}

export function fullName({ firstName, lastName }: { firstName: string; lastName: string }) {
  return `${firstName} ${lastName}`
}

/** The link a client user sets their password with. */
export function setupLink(setupCode: string) {
  return `${window.location.origin}/client-setup/${encodeURIComponent(setupCode)}`
}

/** Whether the agency has the client portal switched on; false while that is not known. */
export function useClientPortalOn() {
  const features = useAgencyFeatures()
  return features.data?.clientPortal === true
}

export function useClients(page: number) {
  return useQuery({
    queryKey: clientKeys.list(page),
    queryFn: ({ signal }) => clientsApi.listClients({ page, size: PAGE_SIZE }, { signal }),
    placeholderData: keepPreviousData,
  })
}

/** One client, or null when the agency has none with this id. There is no endpoint for a single client. */
export function useClient(clientId: string) {
  return useQuery({
    queryKey: clientKeys.all,
    queryFn: ({ signal }) => clientsApi.listClients({ size: ALL_CLIENTS_SIZE }, { signal }),
    select: (page) => page.content.find((it) => it.id === clientId) ?? null,
  })
}

/** Saves a client or one of its locations, then refreshes everything that shows their names. */
function useSaveClient<V, R>(save: (values: V) => Promise<R>, doneKey: 'added' | 'saved') {
  const { t } = useTranslation()
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: save,
    onSuccess: async () => {
      void queryClient.invalidateQueries({ queryKey: shiftKeys.all })
      void queryClient.invalidateQueries({ queryKey: shiftKeys.formOptions })
      await queryClient.invalidateQueries({ queryKey: clientKeys.root })
      toast.success(t(`clients.form.${doneKey}`))
    },
  })
}

export function useCreateClient() {
  return useSaveClient(
    (clientRequest: ClientRequest) => clientsApi.createClient({ clientRequest }),
    'added',
  )
}

export function useRenameClient(clientId: string) {
  return useSaveClient(
    (clientRequest: ClientRequest) => clientsApi.updateClient({ clientId, clientRequest }),
    'saved',
  )
}

export function useAddLocation(clientId: string) {
  return useSaveClient(
    (locationRequest: LocationRequest) => clientsApi.createLocation({ clientId, locationRequest }),
    'added',
  )
}

export function useChangeLocation(clientId: string, locationId: string) {
  return useSaveClient(
    (locationRequest: LocationRequest) =>
      clientsApi.updateLocation({ clientId, locationId, locationRequest }),
    'saved',
  )
}

/** The portal users of a client, sorted by last and first name. */
export function useClientUsers(clientId: string) {
  return useQuery({
    queryKey: clientKeys.users(clientId),
    queryFn: ({ signal }) => clientUsersApi.listClientUsers({ clientId }, { signal }),
  })
}

export function useInviteClientUser(clientId: string) {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (clientUserRequest: ClientUserRequest) =>
      clientUsersApi.inviteClientUser({ clientId, clientUserRequest }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: clientKeys.users(clientId) }),
  })
}

export function useRenewSetupLink(clientId: string) {
  const { t } = useTranslation()
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (user: ClientUser) =>
      clientUsersApi.renewClientUserSetupLink({ clientId, userId: user.id }),
    onError: (error) => {
      toast.error(errorMessage(t, error))
    },
    // Also after an error: the user may have set a password in the meantime.
    onSettled: () => queryClient.invalidateQueries({ queryKey: clientKeys.users(clientId) }),
  })
}

export function useDeactivateClientUser(clientId: string) {
  const { t } = useTranslation()
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (user: ClientUser) =>
      clientUsersApi.deactivateClientUser({ clientId, userId: user.id }),
    onSuccess: (user) => {
      toast.success(t('clients.users.deactivate.done', { name: fullName(user) }), {
        description: t('clients.users.deactivate.doneDescription'),
      })
    },
    onError: (error) => {
      toast.error(errorMessage(t, error))
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: clientKeys.users(clientId) }),
  })
}
