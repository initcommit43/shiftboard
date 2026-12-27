import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'

import { workersApi } from '@/api/client'
import { ApiError, errorMessage } from '@/api/errors'
import { type Worker, WorkerStatus } from '@/api/generated'
import { hoursKeys } from '@/features/hours/queries'
import { messageKeys } from '@/features/messages/queries'
import { shiftKeys } from '@/features/shifts/queries'

export const PAGE_SIZE = 20

/** The workers of the pool: those who can claim shifts, and those who no longer can. */
export type PoolStatus = typeof WorkerStatus.ACTIVE | typeof WorkerStatus.INACTIVE

export const workerKeys = {
  all: ['workers'] as const,
  list: (status: PoolStatus, page: number) => ['workers', status, page] as const,
}

export function fullName({ firstName, lastName }: { firstName: string; lastName: string }) {
  return `${firstName} ${lastName}`
}

/** One page of workers with the status, oldest signup first. */
export function useWorkers(status: PoolStatus, page: number) {
  return useQuery({
    queryKey: workerKeys.list(status, page),
    queryFn: ({ signal }) => workersApi.listWorkers({ status, page, size: PAGE_SIZE }, { signal }),
    placeholderData: keepPreviousData,
  })
}

function usePoolChange(change: (workerId: string) => Promise<Worker>, key: 'deactivate' | 'reactivate') {
  const { t } = useTranslation()
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (worker: Worker) => change(worker.id),
    onSuccess: (worker) => {
      toast.success(t(`workers.${key}.done`, { name: fullName(worker) }), {
        description: t(`workers.${key}.doneDescription`),
      })
    },
    onError: (error) => {
      toast.error(errorMessage(t, error))
    },
    // The worker's spots on shifts changed with them, so every list showing those is outdated too.
    onSettled: async () => {
      void queryClient.invalidateQueries({ queryKey: shiftKeys.all })
      await queryClient.invalidateQueries({ queryKey: workerKeys.all })
    },
  })
}

export function useDeactivateWorker() {
  return usePoolChange((workerId) => workersApi.deactivateWorker({ workerId }), 'deactivate')
}

export function useReactivateWorker() {
  return usePoolChange((workerId) => workersApi.reactivateWorker({ workerId }), 'reactivate')
}

/** Deletes a worker for good. A refusal is left to the caller to show. */
export function useDeleteWorker() {
  const { t } = useTranslation()
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (worker: Worker) => workersApi.deleteWorker({ workerId: worker.id }),
    onSuccess: (_data, worker) => {
      toast.success(t('workers.delete.done', { name: fullName(worker) }))
    },
    onError: (error) => {
      // Already deleted: the row goes with the reloaded list, and the dialog with it.
      if (error instanceof ApiError && error.status === 404) {
        toast.error(errorMessage(t, error))
      }
    },
    // Their name, spots and conversation are gone from every list that shows them.
    onSettled: async () => {
      void queryClient.invalidateQueries({ queryKey: shiftKeys.all })
      void queryClient.invalidateQueries({ queryKey: hoursKeys.all })
      void queryClient.invalidateQueries({ queryKey: messageKeys.all })
      await queryClient.invalidateQueries({ queryKey: workerKeys.all })
    },
  })
}
