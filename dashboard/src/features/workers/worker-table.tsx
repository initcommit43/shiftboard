import { LoaderCircle } from 'lucide-react'
import type { ReactNode } from 'react'
import { useTranslation } from 'react-i18next'

import { type Worker, WorkerStatus } from '@/api/generated'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { initials } from '@/lib/initials'

import { DeactivateWorker } from './deactivate-worker'
import { DeleteWorker } from './delete-worker'
import { fullName, useReactivateWorker } from './queries'

function WorkerTableFrame({ children }: { children: ReactNode }) {
  const { t } = useTranslation()

  return (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead>{t('workers.columns.name')}</TableHead>
          <TableHead>{t('workers.columns.email')}</TableHead>
          <TableHead>{t('workers.columns.phone')}</TableHead>
          <TableHead>{t('workers.columns.qualifications')}</TableHead>
          <TableHead>
            <span className="sr-only">{t('workers.columns.actions')}</span>
          </TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>{children}</TableBody>
    </Table>
  )
}

export function WorkerTable({ workers }: { workers: Worker[] }) {
  return (
    <WorkerTableFrame>
      {workers.map((worker) => (
        <WorkerRow key={worker.id} worker={worker} />
      ))}
    </WorkerTableFrame>
  )
}

function WorkerRow({ worker }: { worker: Worker }) {
  const name = fullName(worker)

  return (
    <TableRow>
      <TableCell>
        <div className="flex items-center gap-3">
          <span
            aria-hidden
            className="type-caption grid size-9 shrink-0 place-items-center rounded-full border bg-surface-soft font-semibold"
          >
            {initials(name)}
          </span>
          <span className="font-semibold">{name}</span>
        </div>
      </TableCell>
      <TableCell>{worker.email}</TableCell>
      <TableCell>{worker.phone}</TableCell>
      <TableCell className="whitespace-normal">
        <div className="flex flex-wrap gap-1">
          {worker.qualifications.map((qualification) => (
            <Badge key={qualification.id}>{qualification.name}</Badge>
          ))}
        </div>
      </TableCell>
      <TableCell>
        <div className="flex items-center justify-end gap-1">
          {worker.status === WorkerStatus.ACTIVE && <DeactivateWorker worker={worker} />}
          {worker.status === WorkerStatus.INACTIVE && <ReactivateWorker worker={worker} />}
          <DeleteWorker worker={worker} />
        </div>
      </TableCell>
    </TableRow>
  )
}

function ReactivateWorker({ worker }: { worker: Worker }) {
  const { t } = useTranslation()
  const reactivate = useReactivateWorker()

  return (
    <Button
      variant="outline"
      size="sm"
      aria-label={t('workers.reactivate.actionNamed', { name: fullName(worker) })}
      disabled={reactivate.isPending}
      onClick={() => {
        reactivate.mutate(worker)
      }}
    >
      {reactivate.isPending && <LoaderCircle aria-hidden className="animate-spin" />}
      {t('workers.reactivate.action')}
    </Button>
  )
}

const SKELETON_ROWS = 5

export function WorkerTableSkeleton() {
  const { t } = useTranslation()

  return (
    <div role="status" aria-label={t('workers.loading')}>
      <WorkerTableFrame>
        {Array.from({ length: SKELETON_ROWS }, (_, row) => (
          <TableRow key={row}>
            <TableCell>
              <div className="flex items-center gap-3">
                <Skeleton className="size-9 rounded-full" />
                <Skeleton className="h-3.5 w-22" />
              </div>
            </TableCell>
            <TableCell>
              <Skeleton className="h-3.5 w-38" />
            </TableCell>
            <TableCell>
              <Skeleton className="h-3.5 w-26" />
            </TableCell>
            <TableCell>
              <Skeleton className="h-6.5 w-24 rounded-full" />
            </TableCell>
            <TableCell>
              <div className="flex items-center justify-end gap-1">
                <Skeleton className="h-9 w-28 rounded-full" />
                <Skeleton className="size-9 rounded-full" />
              </div>
            </TableCell>
          </TableRow>
        ))}
      </WorkerTableFrame>
    </div>
  )
}
