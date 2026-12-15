// handleSummary factory: writes a machine-readable JSON report (consumed by
// aggregate-results.py for the CI report table), a text report, and echoes a
// compact summary to stdout so thresholds are visible in the job log.
const TRACKED_METRICS = [
  'http_read_duration',
  'http_search_duration',
  'http_write_duration',
  'http_auth_duration',
  'http_error_rate',
  'http_req_duration',
  'http_req_failed',
  'http_reqs',
  'iterations',
];

function fmtMs(value) {
  return typeof value === 'number' ? `${value.toFixed(2)} ms` : String(value);
}

function textSummary(name, data) {
  const lines = ['', `=== k6 summary: ${name} ===`];
  for (const key of TRACKED_METRICS) {
    const metric = data.metrics[key];
    if (!metric) {
      continue;
    }
    const values = metric.values || {};
    if (key === 'http_error_rate' || key === 'http_req_failed') {
      const rate = values.rate === undefined ? 0 : values.rate;
      lines.push(`${key}: rate=${(rate * 100).toFixed(3)}% (passes=${values.passes}, fails=${values.fails})`);
    } else if (values['p(95)'] !== undefined) {
      lines.push(`${key}: avg=${fmtMs(values.avg)} p(95)=${fmtMs(values['p(95)'])} p(99)=${fmtMs(values['p(99)'])} max=${fmtMs(values.max)}`);
    } else {
      lines.push(`${key}: ${JSON.stringify(values)}`);
    }
  }

  const failures = [];
  for (const [key, metric] of Object.entries(data.metrics)) {
    if (!metric.thresholds) {
      continue;
    }
    for (const [expression, ok] of Object.entries(metric.thresholds)) {
      if (!ok) {
        failures.push(`${key}: ${expression}`);
      }
    }
  }
  lines.push(failures.length === 0
    ? 'thresholds: all satisfied'
    : `thresholds FAILED: ${failures.join('; ')}`);
  lines.push('');
  return lines.join('\n');
}

export function makeSummary(name) {
  return function handleSummary(data) {
    const dir = __ENV.K6_SUMMARY_DIR || 'load-tests/results';
    const text = textSummary(name, data);
    return {
      [`${dir}/${name}.json`]: JSON.stringify(data, null, 2),
      [`${dir}/${name}.txt`]: text,
      stdout: text,
    };
  };
}
