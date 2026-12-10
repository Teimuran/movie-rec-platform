import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Camera, Clapperboard, Music2, PenLine, Users, Wrench } from 'lucide-react';
import type { CastMemberPreview, CrewMember, Director, MovieCredits } from '../../types/api';
import { formatCrewRole } from '../../utils/format';
import TmdbImage from '../media/TmdbImage';

function crewJob(person: CrewMember | Director): string {
  return formatCrewRole('job' in person ? person.job : 'Director');
}

function crewPhoto(person: CrewMember | Director): string | null {
  return 'photo' in person ? person.photo : null;
}

const CREW_TABS = [
  { key: 'directors', label: 'Режиссёры', icon: Clapperboard },
  { key: 'writers', label: 'Сценаристы', icon: PenLine },
  { key: 'producers', label: 'Продюсеры', icon: Users },
  { key: 'composers', label: 'Композиторы', icon: Music2 },
  { key: 'camera', label: 'Операторы', icon: Camera },
] as const;

type CrewTab = (typeof CREW_TABS)[number]['key'];

export default function CreditsSection({
  credits,
  topCast,
}: {
  credits: MovieCredits | null;
  topCast: CastMemberPreview[];
}) {
  const [tab, setTab] = useState<'cast' | 'crew'>('cast');
  const [crewTab, setCrewTab] = useState<CrewTab>('directors');

  if (!credits) {
    return (
      <div className="rounded-2xl border border-white/10 bg-white/[0.03] px-5 py-8 text-center text-sm text-cinema-muted">
        Информация о съёмочной группе временно недоступна.
      </div>
    );
  }

  const cast: Array<CastMemberPreview & { order?: number }> = credits.cast.length
    ? credits.cast
    : topCast;
  const crew = credits.crew[crewTab] ?? [];

  return (
    <section className="space-y-5">
      <div>
        <p className="eyebrow">Команда фильма</p>
        <h2 className="section-title mt-2">Актёры и создатели</h2>
      </div>

      {topCast.length > 0 && (
        <div className="scrollbar-thin flex gap-3 overflow-x-auto pb-2">
          {topCast.map((person) => (
            <Link
              key={`${person.id}-${person.character ?? ''}`}
              to={`/persons/${person.id}`}
              className="group w-28 shrink-0 text-center"
            >
              <div className="mx-auto h-28 w-28 overflow-hidden rounded-2xl border border-white/10 bg-cinema-soft transition group-hover:border-cinema-amber/40">
                <TmdbImage
                  path={person.photo}
                  size="profileSmall"
                  alt={person.name}
                  title={person.name}
                  className="h-full w-full transition duration-500 group-hover:scale-105"
                />
              </div>
              <p className="mt-2 truncate text-xs font-medium text-white">{person.name}</p>
              <p className="truncate text-[11px] text-cinema-muted">{person.character || 'Роль'}</p>
            </Link>
          ))}
        </div>
      )}

      <div className="flex flex-wrap items-center gap-2">
        <button
          type="button"
          className={tab === 'cast' ? 'btn-primary' : 'btn-secondary'}
          onClick={() => setTab('cast')}
        >
          <Users className="h-4 w-4" />
          Актёры
        </button>
        <button
          type="button"
          className={tab === 'crew' ? 'btn-primary' : 'btn-secondary'}
          onClick={() => setTab('crew')}
        >
          <Wrench className="h-4 w-4" />
          Съёмочная группа
        </button>
      </div>

      {tab === 'cast' ? (
        <div className="grid gap-2 sm:grid-cols-2">
          {cast.map((person) => (
            <Link
              key={`${person.id}-${person.order ?? person.character ?? ''}`}
              to={`/persons/${person.id}`}
              className="flex items-center gap-3 rounded-2xl border border-white/10 bg-white/[0.03] p-3 transition hover:border-cinema-amber/30 hover:bg-white/[0.06]"
            >
              <div className="h-12 w-12 shrink-0 overflow-hidden rounded-xl bg-cinema-soft">
                <TmdbImage
                  path={person.photo}
                  size="profileSmall"
                  alt={person.name}
                  title={person.name}
                />
              </div>
              <div className="min-w-0">
                <p className="truncate text-sm font-medium text-white">{person.name}</p>
                <p className="truncate text-xs text-cinema-muted">
                  {person.character || 'Роль не указана'}
                </p>
              </div>
            </Link>
          ))}
        </div>
      ) : (
        <>
          <div className="scrollbar-thin flex gap-2 overflow-x-auto pb-1">
            {CREW_TABS.map(({ key, label, icon: Icon }) => (
              <button
                key={key}
                type="button"
                className={`inline-flex shrink-0 items-center gap-2 rounded-full border px-3.5 py-2 text-xs transition ${
                  crewTab === key
                    ? 'border-cinema-amber/50 bg-cinema-amber/15 text-amber-100'
                    : 'border-white/10 bg-white/5 text-cinema-muted hover:text-white'
                }`}
                onClick={() => setCrewTab(key)}
              >
                <Icon className="h-3.5 w-3.5" />
                {label}
              </button>
            ))}
          </div>
          <div className="grid gap-2 sm:grid-cols-2">
            {crew.length === 0 && (
              <p className="rounded-2xl border border-dashed border-white/10 px-4 py-6 text-sm text-cinema-muted">
                В этой категории пока нет данных.
              </p>
            )}
            {crew.map((person, index) => (
              <Link
                key={`${person.id}-${crewJob(person)}-${index}`}
                to={`/persons/${person.id}`}
                className="flex items-center gap-3 rounded-2xl border border-white/10 bg-white/[0.03] p-3 transition hover:border-cinema-amber/30 hover:bg-white/[0.06]"
              >
                <div className="h-12 w-12 shrink-0 overflow-hidden rounded-xl bg-cinema-soft">
                  <TmdbImage
                    path={crewPhoto(person)}
                    size="profileSmall"
                    alt={person.name}
                    title={person.name}
                  />
                </div>
                <div className="min-w-0">
                  <p className="truncate text-sm font-medium text-white">{person.name}</p>
                  <p className="truncate text-xs text-cinema-muted">{crewJob(person)}</p>
                </div>
              </Link>
            ))}
          </div>
        </>
      )}
    </section>
  );
}
