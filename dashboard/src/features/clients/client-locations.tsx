import { MapPin, Plus } from 'lucide-react'
import { useTranslation } from 'react-i18next'

import type { Client, Location } from '@/api/generated'
import { StateCard } from '@/components/state-card'
import { Button } from '@/components/ui/button'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'

import { type DetailsField, DetailsDialog } from './details-dialog'
import { useAddLocation, useChangeLocation } from './queries'

const NAME_MAX = 100
const ADDRESS_MAX = 200

/** Where the client's shifts take place: the list to choose from when creating one. */
export function ClientLocations({ client }: { client: Client }) {
  const { t } = useTranslation()

  return (
    <section aria-labelledby="client-locations" className="space-y-4">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div className="space-y-1">
          <h2 id="client-locations" className="type-heading-sm">
            {t('clients.locations.title')}
          </h2>
          <p className="text-ink-secondary">{t('clients.locations.description')}</p>
        </div>
        <AddLocation clientId={client.id} />
      </div>
      {client.locations.length === 0 ? (
        <StateCard
          icon={<MapPin />}
          title={t('clients.locations.empty.title')}
          description={t('clients.locations.empty.description', { client: client.name })}
        />
      ) : (
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{t('clients.form.name')}</TableHead>
              <TableHead>{t('clients.form.address')}</TableHead>
              <TableHead>
                <span className="sr-only">{t('clients.columns.actions')}</span>
              </TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {client.locations.map((location) => (
              <TableRow key={location.id}>
                <TableCell className="font-semibold">{location.name}</TableCell>
                <TableCell className="whitespace-normal text-ink-secondary">{location.address}</TableCell>
                <TableCell>
                  <div className="flex justify-end">
                    <ChangeLocation clientId={client.id} location={location} />
                  </div>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      )}
    </section>
  )
}

function useFields(): DetailsField<'name' | 'address'>[] {
  const { t } = useTranslation()
  return [
    { name: 'name', label: t('clients.form.name'), maxLength: NAME_MAX },
    { name: 'address', label: t('clients.form.address'), maxLength: ADDRESS_MAX },
  ]
}

function AddLocation({ clientId }: { clientId: string }) {
  const { t } = useTranslation()
  const add = useAddLocation(clientId)

  return (
    <DetailsDialog
      trigger={
        <Button variant="outline">
          <Plus aria-hidden />
          {t('clients.locations.add.action')}
        </Button>
      }
      title={t('clients.locations.add.action')}
      description={t('clients.locations.add.description')}
      fields={useFields()}
      initial={{ name: '', address: '' }}
      onSave={(values) => add.mutateAsync(values)}
    />
  )
}

function ChangeLocation({ clientId, location }: { clientId: string; location: Location }) {
  const { t } = useTranslation()
  const change = useChangeLocation(clientId, location.id)

  return (
    <DetailsDialog
      trigger={
        <Button
          variant="ghost"
          size="sm"
          aria-label={t('clients.locations.change.actionNamed', { name: location.name })}
        >
          {t('clients.locations.change.action')}
        </Button>
      }
      title={t('clients.locations.change.title', { name: location.name })}
      description={t('clients.locations.change.description')}
      fields={useFields()}
      initial={{ name: location.name, address: location.address }}
      onSave={(values) => change.mutateAsync(values)}
    />
  )
}
