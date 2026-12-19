import { CircleAlert, LoaderCircle } from 'lucide-react'
import { type ReactNode, useId, useState } from 'react'
import { useTranslation } from 'react-i18next'

import { ApiError, errorMessage } from '@/api/errors'
import { Alert, AlertTitle } from '@/components/ui/alert'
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
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

type ErrorCode = 'required' | 'invalid_length' | 'taken' | 'unknown'

const KNOWN_CODES = new Set<string>(['required', 'invalid_length'])
const NAME_TAKEN = new Set<string | undefined>(['client_name_taken', 'location_name_taken'])

export interface DetailsField<F extends string> {
  name: F
  label: string
  maxLength: number
}

/** The rejected fields of an API error; empty when it isn't about a field. */
function rejectedFields<F extends string>(error: unknown, fields: DetailsField<F>[]) {
  const errors = new Map<string, ErrorCode>()
  if (!(error instanceof ApiError)) {
    return errors
  }
  if (NAME_TAKEN.has(error.code)) {
    errors.set('name', 'taken')
  }
  for (const { field, code } of error.fieldErrors) {
    if (fields.some((it) => it.name === field)) {
      errors.set(field, KNOWN_CODES.has(code) ? (code as ErrorCode) : 'unknown')
    }
  }
  return errors
}

/** A button that opens a short form of required text fields, for a client or a location. */
export function DetailsDialog<F extends string>({
  trigger,
  title,
  description,
  fields,
  initial,
  onSave,
}: {
  trigger: ReactNode
  title: string
  description: string
  fields: DetailsField<F>[]
  initial: Record<F, string>
  /** Saves the trimmed values; the dialog closes when it resolves and shows the error when it rejects. */
  onSave: (values: Record<F, string>) => Promise<unknown>
}) {
  const { t } = useTranslation()
  const id = useId()
  const [open, setOpen] = useState(false)
  const [values, setValues] = useState(initial)
  const [errors, setErrors] = useState(new Map<string, ErrorCode>())
  const [failure, setFailure] = useState<unknown>(null)
  const [saving, setSaving] = useState(false)

  function reject(found: Map<string, ErrorCode>) {
    setErrors(found)
    const first = fields.find((it) => found.has(it.name))
    if (first) {
      document.getElementById(`${id}-${first.name}`)?.focus()
    }
  }

  async function save() {
    const trimmed = { ...values }
    const missing = new Map<string, ErrorCode>()
    for (const { name } of fields) {
      trimmed[name] = values[name].trim()
      if (!trimmed[name]) {
        missing.set(name, 'required')
      }
    }
    setFailure(null)
    if (missing.size > 0) {
      reject(missing)
      return
    }
    setSaving(true)
    try {
      await onSave(trimmed)
      setOpen(false)
    } catch (error) {
      const rejected = rejectedFields(error, fields)
      if (rejected.size === 0) {
        setFailure(error)
      }
      reject(rejected)
    } finally {
      setSaving(false)
    }
  }

  return (
    <AlertDialog
      open={open}
      onOpenChange={(next) => {
        if (saving) {
          return
        }
        setOpen(next)
        if (next) {
          setValues(initial)
          setErrors(new Map())
          setFailure(null)
        }
      }}
    >
      <AlertDialogTrigger asChild>{trigger}</AlertDialogTrigger>
      <AlertDialogContent>
        <form
          noValidate
          className="contents"
          onSubmit={(event) => {
            event.preventDefault()
            void save()
          }}
        >
          <AlertDialogHeader>
            <AlertDialogTitle>{title}</AlertDialogTitle>
            <AlertDialogDescription>{description}</AlertDialogDescription>
          </AlertDialogHeader>
          {failure !== null && (
            <Alert variant="destructive">
              <CircleAlert aria-hidden />
              <AlertTitle>{errorMessage(t, failure)}</AlertTitle>
            </Alert>
          )}
          <div className="flex flex-col gap-4">
            {fields.map(({ name, label, maxLength }) => {
              const error = errors.get(name)
              const fieldId = `${id}-${name}`
              return (
                <div key={name} className="flex flex-col gap-2">
                  <Label htmlFor={fieldId}>{label}</Label>
                  <Input
                    id={fieldId}
                    autoComplete="off"
                    maxLength={maxLength}
                    value={values[name]}
                    aria-invalid={error !== undefined}
                    aria-describedby={error ? `${fieldId}-error` : undefined}
                    onChange={(event) => {
                      setValues({ ...values, [name]: event.target.value })
                      setErrors(new Map([...errors].filter(([field]) => field !== name)))
                    }}
                  />
                  {error && (
                    <p id={`${fieldId}-error`} className="type-body-sm text-danger-text">
                      {t(`clients.form.errors.${error}`)}
                    </p>
                  )}
                </div>
              )
            })}
          </div>
          <AlertDialogFooter>
            <AlertDialogCancel asChild>
              <Button type="button" variant="outline" disabled={saving}>
                {t('clients.form.cancel')}
              </Button>
            </AlertDialogCancel>
            <Button type="submit" disabled={saving}>
              {saving && <LoaderCircle aria-hidden className="animate-spin" />}
              {t('clients.form.save')}
            </Button>
          </AlertDialogFooter>
        </form>
      </AlertDialogContent>
    </AlertDialog>
  )
}
