import { LoaderCircle } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'

import type { Worker } from '@/api/generated'
import {
  AlertDialog,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'

import { fullName, useDeactivateWorker } from './queries'

/** Takes a worker out of the pool, after a confirmation that names what they lose. */
export function DeactivateWorker({ worker }: { worker: Worker }) {
  const { t } = useTranslation()
  const deactivate = useDeactivateWorker()
  const [open, setOpen] = useState(false)
  const name = fullName(worker)

  return (
    <AlertDialog
      open={open}
      onOpenChange={(next) => {
        if (!deactivate.isPending) {
          setOpen(next)
        }
      }}
    >
      <AlertDialogTrigger asChild>
        <Button
          variant="ghost"
          size="sm"
          className="text-danger-text hover:bg-status-cancelled-bg"
          aria-label={t('workers.deactivate.actionNamed', { name })}
        >
          {t('workers.deactivate.action')}
        </Button>
      </AlertDialogTrigger>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{t('workers.deactivate.title', { name })}</AlertDialogTitle>
          <AlertDialogDescription>
            {t('workers.deactivate.description', { name })}
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel asChild>
            <Button variant="outline" disabled={deactivate.isPending}>
              {t('workers.deactivate.keep')}
            </Button>
          </AlertDialogCancel>
          <Button
            variant="destructive"
            disabled={deactivate.isPending}
            onClick={() => {
              deactivate.mutate(worker, {
                onSettled: () => {
                  setOpen(false)
                },
              })
            }}
          >
            {deactivate.isPending && <LoaderCircle aria-hidden className="animate-spin" />}
            {t('workers.deactivate.confirm')}
          </Button>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
