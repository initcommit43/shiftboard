import { ArrowLeft, KeyRound, SearchX, TriangleAlert } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useParams } from 'react-router'

import type { Client } from '@/api/generated'
import { PageHeader } from '@/components/page-header'
import { StateCard } from '@/components/state-card'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'

import { RenameClient } from './client-dialog'
import { ClientLocations } from './client-locations'
import { ClientUserTable, ClientUserTableSkeleton } from './client-user-table'
import { InviteClientUser } from './invite-client-user'
import { useClient, useClientPortalOn, useClientUsers } from './queries'

/** A client, its locations and, with the client portal on, the people there who have access to it. */
export function ClientPage() {
  const { t } = useTranslation()

  return (
    <div className="space-y-8">
      <Link
        to="/clients"
        className="type-button-sm inline-flex items-center gap-2 text-ink-secondary hover:text-ink"
      >
        <ArrowLeft aria-hidden className="size-4" />
        {t('clients.back')}
      </Link>
      <ClientDetails />
    </div>
  )
}

function ClientDetails() {
  const { clientId = '' } = useParams()
  const { t } = useTranslation()
  const client = useClient(clientId)
  const portalOn = useClientPortalOn()

  if (client.isPending) {
    return (
      <div className="space-y-8">
        <div className="space-y-3">
          <Skeleton className="h-9 w-72" />
          <Skeleton className="h-4 w-96" />
        </div>
        <ClientUserTableSkeleton />
      </div>
    )
  }

  if (client.isError) {
    return <LoadError of="clients" retrying={client.isFetching} onRetry={() => void client.refetch()} />
  }

  const found = client.data
  if (found === null) {
    return (
      <StateCard
        icon={<SearchX />}
        title={t('clients.notFound.title')}
        description={t('clients.notFound.description')}
      />
    )
  }

  return (
    <>
      <PageHeader title={found.name} action={<RenameClient client={found} />} />
      <ClientLocations client={found} />
      {portalOn && <ClientAccess client={found} />}
    </>
  )
}

/** The people at the client who have access to the portal. */
function ClientAccess({ client }: { client: Client }) {
  const { t } = useTranslation()

  return (
    <section aria-labelledby="client-access" className="space-y-4">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="max-w-2xl space-y-1">
          <h2 id="client-access" className="type-heading-sm">
            {t('clients.users.title')}
          </h2>
          <p className="text-ink-secondary">{t('clients.users.description', { client: client.name })}</p>
        </div>
        <InviteClientUser clientId={client.id} clientName={client.name} />
      </div>
      <Users client={client} />
    </section>
  )
}

function Users({ client }: { client: Client }) {
  const { t } = useTranslation()
  const users = useClientUsers(client.id)

  if (users.isPending) {
    return <ClientUserTableSkeleton />
  }

  if (users.isError) {
    return <LoadError of="clients.users" retrying={users.isFetching} onRetry={() => void users.refetch()} />
  }

  if (users.data.length === 0) {
    return (
      <StateCard
        icon={<KeyRound />}
        title={t('clients.users.empty.title')}
        description={t('clients.users.empty.description', { client: client.name })}
      />
    )
  }

  return <ClientUserTable clientId={client.id} users={users.data} />
}

function LoadError({
  of,
  retrying,
  onRetry,
}: {
  of: 'clients' | 'clients.users'
  retrying: boolean
  onRetry: () => void
}) {
  const { t } = useTranslation()

  return (
    <StateCard
      icon={<TriangleAlert className="text-danger-text" />}
      title={t(`${of}.error.title`)}
      description={t(`${of}.error.description`)}
      action={
        <Button variant="outline" disabled={retrying} onClick={onRetry}>
          {t('clients.error.retry')}
        </Button>
      }
    />
  )
}
