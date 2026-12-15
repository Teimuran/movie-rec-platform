#!/usr/bin/env python3
"""Aggregate k6 JSON summaries into a Markdown "Метрика / Требование / Факт / Статус"
table for $GITHUB_STEP_SUMMARY.

Reads load-tests/results/<scenario>.json (written by each scenario's
handleSummary) and evaluates every requirement declared in
"Выработка требований.md":

  * §4  Время отклика чтения из кэша/БД            p95 < 150 мс
  * §4  Время отклика внешнего поиска (прокси)      p95 < 800 мс
  * §4  Доступность SLA 99.5%                       доля ошибок < 0.5%
"""
import argparse
import json
import os
import sys

REQ = {
    "readP95Ms": 150,
    "searchP95Ms": 800,
    "maxErrorRate": 0.005,  # 100% - 99.5% SLA
    "slaPercent": 99.5,
    "avgRps": 3.47,
    "peakRps": 15.6,
    "burstRpsMax": 50,
}

# (scenario file name, human title, latency metric, requirement / limit)
SCENARIOS = [
    {
        "name": "catalog",
        "title": "Каталог (чтение кэш/БД)",
        "metric": "http_read_duration",
        "label": "p95 времени отклика чтения",
        "requirement": f"< {REQ['readP95Ms']} мс",
        "limit": REQ["readP95Ms"],
    },
    {
        "name": "search",
        "title": "Поиск / фильтры",
        "metric": "http_search_duration",
        "label": "p95 времени отклика поиска",
        "requirement": f"< {REQ['searchP95Ms']} мс",
        "limit": REQ["searchP95Ms"],
    },
    {
        "name": "recommendations",
        "title": "Персональные рекомендации",
        "metric": "http_read_duration",
        "label": "p95 времени отклика чтения",
        "requirement": f"< {REQ['readP95Ms']} мс",
        "limit": REQ["readP95Ms"],
    },
    {
        "name": "auth",
        "title": "Регистрация / логин (JWT)",
        "metric": "http_auth_duration",
        "label": "p95 времени отклика аутентификации",
        "requirement": "н/д (в НФТ нет лимита для аутентификации)",
        "limit": None,
    },
    {
        "name": "ratings",
        "title": "Оценки / списки / отзывы",
        "metric": "http_read_duration",
        "label": "p95 времени отклика чтения",
        "requirement": f"< {REQ['readP95Ms']} мс",
        "limit": REQ["readP95Ms"],
    },
]


def load_report(directory, name):
    path = os.path.join(directory, f"{name}.json")
    if not os.path.exists(path):
        return None
    with open(path, encoding="utf-8") as handle:
        return json.load(handle)


def metric_value(data, metric, key):
    node = (data.get("metrics") or {}).get(metric)
    if not node:
        return None
    return (node.get("values") or {}).get(key)


def fmt_ms(value):
    if value is None:
        return "нет данных"
    return f"{value:.1f} мс"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--dir", default=os.environ.get("K6_SUMMARY_DIR", "load-tests/results"))
    parser.add_argument("--vus", default=os.environ.get("VUS", "?"))
    parser.add_argument("--duration", default=os.environ.get("DURATION", "?"))
    args = parser.parse_args()

    rows: list = []
    overall_ok = True
    present: list[str] = []

    for scenario in SCENARIOS:
        data = load_report(args.dir, scenario["name"])
        if data is None:
            continue
        present.append(str(scenario["name"]))

        requests = metric_value(data, "http_reqs", "count") or 0
        iterations = metric_value(data, "iterations", "count") or 0
        rps = metric_value(data, "http_reqs", "rate")
        errors = metric_value(data, "http_error_rate", "rate")
        p95 = metric_value(data, scenario["metric"], "p(95)")
        p99 = metric_value(data, scenario["metric"], "p(99)")

        # Latency row.
        if scenario["limit"] is None:
            latency_status = "INFO"
            latency_fact = f"p95={fmt_ms(p95)}, p99={fmt_ms(p99)}"
        else:
            latency_ok = p95 is not None and p95 < scenario["limit"]
            overall_ok = overall_ok and latency_ok
            latency_status = "PASS" if latency_ok else "FAIL"
            latency_fact = f"p95={fmt_ms(p95)}, p99={fmt_ms(p99)}"
        rows.append((
            f"{scenario['title']} — {scenario['label']}",
            scenario["requirement"],
            latency_fact,
            latency_status,
        ))

        # Error-rate row (SLA).
        if errors is None:
            error_ok, error_status, error_fact = False, "FAIL", "нет данных"
        else:
            error_ok = errors < REQ["maxErrorRate"]
            error_status = "PASS" if error_ok else "FAIL"
            error_fact = f"{errors * 100:.3f}% ошибок (успех {100 - errors * 100:.3f}%, SLA ≥ {REQ['slaPercent']}%)"
        overall_ok = overall_ok and error_ok
        rows.append((
            f"{scenario['title']} — доля ошибок",
            f"< {REQ['maxErrorRate'] * 100:.1f}% (SLA {REQ['slaPercent']}%)",
            error_fact,
            error_status,
        ))

        # Load-volume row (informational).
        rps_text = f"{rps:.1f} req/s" if rps is not None else "н/д"
        rows.append((
            f"{scenario['title']} — объём нагрузки",
            "справочно",
            f"{int(iterations)} итераций, {int(requests)} HTTP-запросов, {rps_text}",
            "INFO",
        ))

    out = sys.stdout
    print("## Нагрузочное тестирование бэкенда (k6)", file=out)
    print("", file=out)
    print(f"**Профиль нагрузки:** `vus={args.vus}`, `duration={args.duration}`.", file=out)
    print("", file=out)
    print(
        "**Требования (Выработка требований.md):** "
        f"чтение из кэша/БД p95 < {REQ['readP95Ms']} мс; внешний поиск p95 < {REQ['searchP95Ms']} мс; "
        f"доступность SLA {REQ['slaPercent']}% (доля ошибок < {REQ['maxErrorRate'] * 100:.1f}%). "
        f"Базовый профиль активности: {REQ['peakRps']} req/s в пик, всплески до {REQ['burstRpsMax']} req/s.",
        file=out,
    )
    print("", file=out)

    if not present:
        print(f"> Нет отчётов в `{args.dir}` — k6 не оставил результатов.", file=out)
        print("", file=out)
        print("**OVERALL: FAIL** (нет данных)", file=out)
        return 0

    print("| Метрика | Требование | Факт | Статус |", file=out)
    print("| :--- | :--- | :--- | :--- |", file=out)
    for metric, requirement, fact, status in rows:
        badge = {"PASS": "✅ PASS", "FAIL": "❌ FAIL", "INFO": "ℹ️ INFO"}.get(status, status)
        print(f"| {metric} | {requirement} | {fact} | {badge} |", file=out)

    print("", file=out)
    scenarios_joined = ", ".join(present)
    verdict = "PASS" if overall_ok else "FAIL"
    print(f"Сценариев выполнено: {len(present)} ({scenarios_joined}).", file=out)
    print("", file=out)
    print(f"**OVERALL: {verdict}**", file=out)
    return 0


if __name__ == "__main__":
    sys.exit(main())
