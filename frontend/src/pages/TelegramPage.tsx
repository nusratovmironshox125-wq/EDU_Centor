import { useMutation } from '@tanstack/react-query';
import { api, unwrap } from '../api';
import { Card, ErrorBox } from '../components/ui';
import { dateTime } from '../lib/format';

/** A parent links Telegram: one-time code, then /start <code> in the bot (or the deep link). */
export function TelegramPage() {
  const code = useMutation({
    mutationFn: () => unwrap(api.notification.POST('/api/v1/telegram/link-code')),
  });
  const data = code.data;
  return (
    <>
      <h1>Telegram orqali xabarlar</h1>
      <Card>
        <p>
          Telegram'ni ulasangiz, farzandingiz darsga kelmaganda, yangi vazifa yoki to'lov eslatmasi bo'lganda xabar shu
          zahoti telefoningizga keladi.
        </p>
        {data?.linked && !data.code && <p className="ok">Telegram allaqachon ulangan.</p>}
        {data?.code && (
          <div className="telegram-code">
            <p>
              1. Botni oching:{' '}
              {data.deepLink ? (
                <a className="button primary" href={data.deepLink} target="_blank" rel="noreferrer noopener">
                  Telegram'da ochish
                </a>
              ) : (
                <span className="muted">bot hali sozlanmagan, administratorga murojaat qiling</span>
              )}
            </p>
            <p>
              2. Agar bot o'zi ulamasa, unga quyidagini yuboring: <code>/start {data.code}</code>
            </p>
            <p className="muted">Kod {dateTime(data.expiresAt)} gacha amal qiladi.</p>
          </div>
        )}
        <ErrorBox error={code.error} />
        <button onClick={() => code.mutate()} disabled={code.isPending}>
          {data ? 'Yangi kod olish' : 'Ulash kodini olish'}
        </button>
      </Card>
    </>
  );
}
