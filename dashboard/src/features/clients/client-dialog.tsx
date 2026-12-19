import { Pencil, Plus } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router'

import type { Client } from '@/api/generated'
import { Button } from '@/components/ui/button'

import { DetailsDialog } from './details-dialog'
import { useCreateClient, useRenameClient } from './queries'

const NAME_MAX = 100

/** Adds a client and opens its page, where its locations come next. */
export function AddClient() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const create = useCreateClient()

  return (
    <DetailsDialog
      trigger={
        <Button>
          <Plus aria-hidden />
          {t('clients.add.action')}
        </Button>
      }
      title={t('clients.add.action')}
      description={t('clients.add.description')}
      fields={[{ name: 'name', label: t('clients.form.name'), maxLength: NAME_MAX }]}
      initial={{ name: '' }}
      onSave={async (values) => {
        const client = await create.mutateAsync(values)
        await navigate(`/clients/${client.id}`)
      }}
    />
  )
}

export function RenameClient({ client }: { client: Client }) {
  const { t } = useTranslation()
  const rename = useRenameClient(client.id)

  return (
    <DetailsDialog
      trigger={
        <Button variant="outline">
          <Pencil aria-hidden />
          {t('clients.rename.action')}
        </Button>
      }
      title={t('clients.rename.title', { name: client.name })}
      description={t('clients.rename.description')}
      fields={[{ name: 'name', label: t('clients.form.name'), maxLength: NAME_MAX }]}
      initial={{ name: client.name }}
      onSave={(values) => rename.mutateAsync(values)}
    />
  )
}
