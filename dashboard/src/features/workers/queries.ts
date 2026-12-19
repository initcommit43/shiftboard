import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'

import { workersApi } from '@/api/client'
import { errorMessage } from '@/api/errors'
import { type Worker, WorkerStatus } from '@/api/generated'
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
