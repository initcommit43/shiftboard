import { TriangleAlert, Users } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useSearchParams } from 'react-router'

import { WorkerStatus } from '@/api/generated'
import { PageHeader } from '@/components/page-header'
import { Pagination } from '@/components/pagination'
import { PeriodTabs } from '@/components/period-tabs'
import { StateCard } from '@/components/state-card'
import { Button } from '@/components/ui/button'

import { type PoolStatus, useWorkers } from './queries'
import { WorkerTable, WorkerTableSkeleton } from './worker-table'

/** The agency's pool: who can claim shifts, and who was taken out of it. */
export function WorkersPage() {
  const { t } = useTranslation()
  const [params] = useSearchParams()
  const status = params.get('status') === 'inactive' ? WorkerStatus.INACTIVE : WorkerStatus.ACTIVE

  return (
    <div className="space-y-8">
      <PageHeader title={t('workers.title')} description={t(`workers.descriptions.${status}`)} />
      <PeriodTabs
        label={t('workers.tabs.label')}
        current={status}
        tabs={[
          { period: WorkerStatus.ACTIVE, to: '/workers', label: t('workers.tabs.ACTIVE') },
          { period: WorkerStatus.INACTIVE, to: '/workers?status=inactive', label: t('workers.tabs.INACTIVE') },
        ]}
      />
      {/* A new tab starts on its first page. */}
      <WorkerList key={status} status={status} />
    </div>
  )
}

function WorkerList({ status }: { status: PoolStatus }) {
  const { t } = useTranslation()
  const [page, setPage] = useState(0)
  const workers = useWorkers(status, page)

  if (workers.isPending) {
    return <WorkerTableSkeleton />
  }

  if (workers.isError) {
    return (
      <StateCard
        icon={<TriangleAlert className="text-danger-text" />}
        title={t('workers.error.title')}
        description={t('workers.error.description')}
        action={
          <Button
            variant="outline"
            disabled={workers.isFetching}
            onClick={() => {
              void workers.refetch()
            }}
          >
            {t('workers.error.retry')}
          </Button>
        }
      />
    )
  }

  const { content, totalElements, totalPages } = workers.data

  // The last worker of the last page changed tabs: step back to a page that still has rows.
  if (page > 0 && page >= totalPages) {
    setPage(Math.max(0, totalPages - 1))
  }

  if (totalElements === 0) {
    return (
      <StateCard
        icon={<Users />}
        title={t(`workers.empty.${status}.title`)}
        description={t(`workers.empty.${status}.description`)}
      />
    )
  }

  return (
    <>
      <WorkerTable workers={content} />

      <div className="flex flex-wrap items-center justify-between gap-4">
        <p className="type-body-sm text-ink-secondary">
          {t(`workers.count.${status}`, { count: totalElements })}
        </p>
        <Pagination
          page={page}
          totalPages={totalPages}
          disabled={workers.isPlaceholderData}
          onPageChange={setPage}
        />
      </div>
    </>
  )
}
