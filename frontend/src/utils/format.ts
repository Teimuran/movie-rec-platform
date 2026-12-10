const dateFormatter = new Intl.DateTimeFormat('ru-RU', {
  day: 'numeric',
  month: 'long',
  year: 'numeric',
});

export function formatDate(value?: string | null): string {
  if (!value) {
    return '—';
  }
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? '—' : dateFormatter.format(date);
}

export function formatRating(value?: number | null): string {
  return value == null ? '—' : value.toFixed(1);
}

export function formatDepartment(value?: string | null): string {
  const labels: Record<string, string> = {
    Directing: 'Режиссура',
    Acting: 'Актёрское мастерство',
    Writing: 'Сценарий',
    Production: 'Продюсирование',
    Sound: 'Музыка',
    Camera: 'Операторская работа',
    Editing: 'Монтаж',
    Art: 'Художественное оформление',
    Costume: 'Костюмы',
    Visual: 'Визуальные эффекты',
  };
  return value ? labels[value] ?? 'Кинематограф' : 'Кинематограф';
}

export function formatCrewRole(value?: string | null): string {
  const labels: Record<string, string> = {
    Director: 'Режиссёр',
    Actor: 'Актёр',
    Writer: 'Сценарист',
    Screenplay: 'Сценарий',
    Story: 'Сюжет',
    Producer: 'Продюсер',
    'Executive Producer': 'Исполнительный продюсер',
    Composer: 'Композитор',
    'Original Music Composer': 'Композитор',
    'Director of Photography': 'Оператор-постановщик',
    Camera: 'Оператор',
    Cinematography: 'Операторская работа',
    Editor: 'Монтажёр',
    'Casting Director': 'Кастинг-директор',
  };
  return value ? labels[value] ?? 'Съёмочная группа' : 'Съёмочная группа';
}
