import { BarElement, CategoryScale, Chart as ChartJS, LinearScale, Tooltip, type ChartOptions } from 'chart.js';
import { Bar } from 'react-chartjs-2';
import { statsApi } from '../api';
import { useAuth } from '../auth/AuthContext';
import { useApi } from '../hooks/useApi';
import { useDarkMode } from '../hooks/useColorScheme';
import { plural } from '../lib/format';
import type { CardStatus, Stats } from '../types';
import './StatsPage.css';

ChartJS.register(CategoryScale, LinearScale, BarElement, Tooltip);

// цвета графиков проверены на различимость (в том числе при нарушениях цветового зрения)
// отдельно для светлой и тёмной темы
const CHART_COLORS = {
  light: {
    correct: '#2a6cb3',
    mistakes: '#c06f12',
    statuses: { NEW: '#94b8e0', LEARNING: '#6496ce', REVIEW: '#3672b5', LEARNED: '#1d4a7f' },
  },
  dark: {
    correct: '#4a89d3',
    mistakes: '#cf7f2a',
    statuses: { NEW: '#2d5482', LEARNING: '#3f74b0', REVIEW: '#6b9fdc', LEARNED: '#a9c9f0' },
  },
};

// столбец скруглён сверху и прямой у оси
const TOP_ROUNDED = { topLeft: 4, topRight: 4, bottomLeft: 0, bottomRight: 0 };

const shortDate = new Intl.DateTimeFormat('ru-RU', { day: 'numeric', month: 'short' });
const weekday = new Intl.DateTimeFormat('ru-RU', { weekday: 'short', day: 'numeric' });

function toDate(iso: string) {
  return new Date(`${iso}T12:00:00`);
}

function cssVar(name: string) {
  return getComputedStyle(document.documentElement).getPropertyValue(name).trim();
}

function percent(part: number, total: number) {
  return total === 0 ? 0 : Math.round((part / total) * 100);
}

export default function StatsPage() {
  const { user } = useAuth();
  const dark = useDarkMode();
  const { data: stats, loading, error } = useApi(() => statsApi.get(), [user?.targetLanguage]);

  if (loading && !stats) return <div className="loader" />;
  if (error && !stats) return <div className="error-box">{error}</div>;
  if (!stats) return null;

  const colors = dark ? CHART_COLORS.dark : CHART_COLORS.light;
  const studied = stats.reviewCards + stats.learnedCards;

  return (
    <div className="stats">
      <h1>Статистика</h1>

      <div className="tiles">
        <Tile label="Всего карточек" value={stats.totalCards} />
        <Tile label="Изучено слов" value={studied} note={`выучено надолго: ${stats.learnedCards}`} />
        <Tile label="Ждут повторения" value={stats.dueNow} />
        <Tile
          label="Успешных повторений"
          value={stats.successfulReviews}
          note={`из ${stats.totalReviews}, ${percent(stats.successfulReviews, stats.totalReviews)}%`}
        />
        <Tile
          label="Серия"
          value={`${stats.currentStreak} ${plural(stats.currentStreak, 'день', 'дня', 'дней')}`}
          note={`лучшая: ${stats.bestStreak}`}
        />
        <Tile label="Дней с занятиями" value={stats.studyDays} />
      </div>

      <section className="chart-card">
        <h2>Карточки по статусам</h2>
        <p className="chart-card__sub">«Выучены» — карточки с интервалом повторения от трёх недель</p>
        <StatusBar stats={stats} colors={colors.statuses} />
      </section>

      <section className="chart-card">
        <h2>Активность за 30 дней</h2>
        <p className="chart-card__sub">Сколько ответов вы давали каждый день</p>
        <Legend
          items={[
            { label: 'Вспомнил', color: colors.correct },
            { label: 'Не вспомнил', color: colors.mistakes },
          ]}
        />
        <ActivityChart stats={stats} correctColor={colors.correct} mistakesColor={colors.mistakes} dark={dark} />
        <details className="chart-table">
          <summary>Показать таблицей</summary>
          <table>
            <thead>
              <tr>
                <th>День</th>
                <th>Ответов</th>
                <th>Вспомнил</th>
              </tr>
            </thead>
            <tbody>
              {stats.activity
                .filter((day) => day.reviews > 0)
                .map((day) => (
                  <tr key={day.date}>
                    <td>{shortDate.format(toDate(day.date))}</td>
                    <td>{day.reviews}</td>
                    <td>{day.correct}</td>
                  </tr>
                ))}
            </tbody>
          </table>
        </details>
      </section>

      <section className="chart-card">
        <h2>Прогноз на неделю</h2>
        <p className="chart-card__sub">Сколько карточек придётся повторить в ближайшие дни</p>
        <ForecastChart stats={stats} color={colors.correct} dark={dark} />
        <details className="chart-table">
          <summary>Показать таблицей</summary>
          <table>
            <tbody>
              {stats.forecast.map((day, index) => (
                <tr key={day.date}>
                  <td>{index === 0 ? 'Сегодня' : weekday.format(toDate(day.date))}</td>
                  <td>{day.cards}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </details>
      </section>
    </div>
  );
}

function Tile({ label, value, note }: { label: string; value: number | string; note?: string }) {
  return (
    <div className="tile">
      <span className="tile__label">{label}</span>
      <span className="tile__value">{value}</span>
      {note && <span className="tile__note">{note}</span>}
    </div>
  );
}

function Legend({ items }: { items: { label: string; color: string }[] }) {
  return (
    <ul className="legend">
      {items.map((item) => (
        <li key={item.label}>
          <span className="legend__swatch" style={{ background: item.color }} />
          {item.label}
        </li>
      ))}
    </ul>
  );
}

const STATUS_PARTS: { status: CardStatus; label: string; field: keyof Stats }[] = [
  { status: 'NEW', label: 'Новые', field: 'newCards' },
  { status: 'LEARNING', label: 'Изучаются', field: 'learningCards' },
  { status: 'REVIEW', label: 'На повторении', field: 'reviewCards' },
  { status: 'LEARNED', label: 'Выучены', field: 'learnedCards' },
];

// подпись внутри цветного блока: белая на тёмном, почти чёрная на светлом
function textOn(hex: string) {
  const channel = (i: number) => {
    const c = parseInt(hex.slice(i, i + 2), 16) / 255;
    return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
  };
  const luminance = 0.2126 * channel(1) + 0.7152 * channel(3) + 0.0722 * channel(5);
  return luminance > 0.3 ? '#1b1a17' : '#ffffff';
}

function StatusBar({ stats, colors }: { stats: Stats; colors: Record<CardStatus, string> }) {
  const parts = STATUS_PARTS.map((part) => ({ ...part, value: stats[part.field] as number }));
  const total = parts.reduce((sum, part) => sum + part.value, 0);
  if (total === 0) {
    return <p className="muted">Карточек пока нет.</p>;
  }

  return (
    <>
      <div
        className="segbar"
        role="img"
        aria-label={parts.map((part) => `${part.label}: ${part.value}`).join(', ')}
      >
        {parts
          .filter((part) => part.value > 0)
          .map((part) => {
            const share = percent(part.value, total);
            return (
              <div
                key={part.status}
                className="segbar__part"
                style={{ flexGrow: part.value, background: colors[part.status], color: textOn(colors[part.status]) }}
                title={`${part.label}: ${part.value} (${share}%)`}
              >
                {/* в узкий блок подпись не помещается - она есть в легенде и подсказке */}
                {share >= 10 && `${share}%`}
              </div>
            );
          })}
      </div>
      <ul className="legend legend--below">
        {parts.map((part) => (
          <li key={part.status}>
            <span className="legend__swatch" style={{ background: colors[part.status] }} />
            {part.label}
            <span className="legend__value">{part.value}</span>
          </li>
        ))}
      </ul>
    </>
  );
}

function baseOptions(dark: boolean): ChartOptions<'bar'> {
  const grid = cssVar('--border');
  const text = cssVar('--text-muted');
  return {
    responsive: true,
    maintainAspectRatio: false,
    animation: false,
    // подсказка появляется при наведении на любую часть столбца, а не только на сам прямоугольник
    interaction: { mode: 'index', intersect: false },
    plugins: {
      legend: { display: false },
      tooltip: {
        backgroundColor: dark ? '#ebe7df' : '#24221e',
        titleColor: dark ? '#17191c' : '#fffdf8',
        bodyColor: dark ? '#17191c' : '#fffdf8',
        footerColor: dark ? '#17191c' : '#fffdf8',
        padding: 10,
        boxPadding: 4,
        usePointStyle: true,
      },
    },
    scales: {
      x: {
        stacked: true,
        grid: { display: false },
        border: { color: grid },
        ticks: { color: text, maxRotation: 0, autoSkipPadding: 12, font: { family: cssVar('--font') } },
      },
      y: {
        stacked: true,
        beginAtZero: true,
        grid: { color: grid },
        border: { display: false },
        ticks: { color: text, precision: 0, maxTicksLimit: 5, font: { family: cssVar('--font') } },
      },
    },
  };
}

interface ActivityChartProps {
  stats: Stats;
  correctColor: string;
  mistakesColor: string;
  dark: boolean;
}

function ActivityChart({ stats, correctColor, mistakesColor, dark }: ActivityChartProps) {
  const surface = cssVar('--surface');
  const mistakes = stats.activity.map((day) => day.reviews - day.correct);
  const options = baseOptions(dark);
  options.plugins!.tooltip!.callbacks = {
    title: (items) => shortDate.format(toDate(stats.activity[items[0].dataIndex].date)),
    footer: (items) => `Всего: ${stats.activity[items[0].dataIndex].reviews}`,
  };

  return (
    <div className="chart">
      <Bar
        options={options}
        data={{
          labels: stats.activity.map((day) => shortDate.format(toDate(day.date))),
          datasets: [
            {
              label: 'Вспомнил',
              data: stats.activity.map((day) => day.correct),
              backgroundColor: correctColor,
              maxBarThickness: 24,
              // верх скругляем, только если над этим сегментом ничего нет
              borderRadius: (ctx) => (mistakes[ctx.dataIndex] === 0 ? TOP_ROUNDED : 0),
              borderSkipped: 'start',
            },
            {
              label: 'Не вспомнил',
              data: mistakes,
              backgroundColor: mistakesColor,
              maxBarThickness: 24,
              borderRadius: TOP_ROUNDED,
              // 2px цвета фона между сегментами вместо обводки
              borderColor: surface,
              borderWidth: { top: 0, left: 0, right: 0, bottom: 2 },
              borderSkipped: false,
            },
          ],
        }}
      />
    </div>
  );
}

function ForecastChart({ stats, color, dark }: { stats: Stats; color: string; dark: boolean }) {
  const labels = stats.forecast.map((day, index) => (index === 0 ? 'Сегодня' : weekday.format(toDate(day.date))));
  const options = baseOptions(dark);
  options.plugins!.tooltip!.callbacks = {
    label: (item) => {
      const value = item.parsed.y ?? 0;
      return ` ${value} ${plural(value, 'карточка', 'карточки', 'карточек')}`;
    },
  };

  return (
    <div className="chart chart--short">
      <Bar
        options={options}
        data={{
          labels,
          datasets: [
            {
              label: 'Повторений',
              data: stats.forecast.map((day) => day.cards),
              backgroundColor: color,
              maxBarThickness: 24,
              borderRadius: TOP_ROUNDED,
              borderSkipped: 'start',
            },
          ],
        }}
      />
    </div>
  );
}
