import { formatDiffReport } from './diffUtils.js'

function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function renderDiffRow(diff) {
  return `<tr class="diff-row">
    <td class="path"><code>${escapeHtml(diff.path)}</code></td>
    <td class="left"><pre>${escapeHtml(JSON.stringify(diff.left, null, 2))}</pre></td>
    <td class="right"><pre>${escapeHtml(JSON.stringify(diff.right, null, 2))}</pre></td>
  </tr>`
}

function renderValidationReport(report) {
  if (!report?.results?.length) {
    return '<p class="muted">No validation results</p>'
  }
  return report.results.map((r) => {
    const status = r.passed ? 'PASS' : 'FAIL'
    const cls = r.passed ? 'pass' : 'fail'
    const diffRows = (r.diffs ?? []).map(renderDiffRow).join('')
    return `<section class="validation ${cls}">
      <h3><span class="badge ${cls}">${status}</span> ${escapeHtml(r.label ?? r.scope ?? report.label)}</h3>
      ${r.diffs?.length
        ? `<table class="diff-table"><thead><tr><th>Path</th><th>Expected (left)</th><th>Actual (right)</th></tr></thead><tbody>${diffRows}</tbody></table>`
        : `<p class="ok">${escapeHtml(r.report ?? 'No differences')}</p>`}
    </section>`
  }).join('')
}

/**
 * Generate standalone HTML diff report for CI artifacts.
 * @param {object} payload
 * @returns {string}
 */
export function renderConsistencyHtmlReport(payload) {
  const {
    runAt,
    account,
    orderNo,
    suiteResults = [],
    reports = {},
    healthGate = null,
    buildInfo = null,
    failureSummary = null,
  } = payload

  const failedSteps = suiteResults.filter((s) => !s.passed)
  const overallPass = failedSteps.length === 0

  const stepRows = suiteResults.map((s) => {
    const cls = s.passed ? 'pass' : 'fail'
    return `<tr class="${cls}"><td>${s.passed ? '✓' : '✗'}</td><td>${escapeHtml(s.name)}</td><td>${escapeHtml(s.detail ?? '')}</td></tr>`
  }).join('')

  const reportSections = Object.entries(reports)
    .map(([key, report]) => `<div id="report-${escapeHtml(key)}">${renderValidationReport(report)}</div>`)
    .join('')

  return `<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8"/>
  <title>SportBet Consistency Report — ${overallPass ? 'PASS' : 'FAIL'}</title>
  <style>
    body { font-family: system-ui, sans-serif; margin: 24px; background: #0f1117; color: #e6edf3; }
    h1 { font-size: 1.4rem; }
    .meta { color: #8b949e; font-size: 0.9rem; margin-bottom: 20px; }
    .banner { padding: 12px 16px; border-radius: 8px; margin-bottom: 24px; font-weight: 600; }
    .banner.pass { background: #1a3d2e; color: #3fb950; }
    .banner.fail { background: #3d1a1a; color: #f85149; }
    table { width: 100%; border-collapse: collapse; margin-bottom: 24px; }
    th, td { border: 1px solid #30363d; padding: 8px 12px; text-align: left; vertical-align: top; }
    th { background: #161b22; }
    tr.pass td:first-child { color: #3fb950; }
    tr.fail td:first-child { color: #f85149; }
    .diff-table pre { margin: 0; font-size: 0.75rem; white-space: pre-wrap; word-break: break-all; }
    .path code { color: #79c0ff; font-size: 0.85rem; }
    .left { background: #1c2128; }
    .right { background: #21262d; }
    section.validation { margin-bottom: 20px; padding: 12px; border-radius: 8px; border: 1px solid #30363d; }
    section.validation.fail { border-color: #f85149; }
    .badge { display: inline-block; padding: 2px 8px; border-radius: 4px; font-size: 0.75rem; margin-right: 8px; }
    .badge.pass { background: #1a3d2e; color: #3fb950; }
    .badge.fail { background: #3d1a1a; color: #f85149; }
    .health { background: #161b22; padding: 12px; border-radius: 8px; margin-bottom: 20px; }
    .failure-box { background: #3d1a1a; padding: 12px; border-radius: 8px; margin-bottom: 20px; white-space: pre-wrap; }
  </style>
</head>
<body>
  <h1>Cross-Platform Consistency Report</h1>
  <div class="meta">
    Run: ${escapeHtml(runAt)} · Account: ${escapeHtml(account)} · Order: ${escapeHtml(orderNo ?? '—')}
  </div>
  <div class="banner ${overallPass ? 'pass' : 'fail'}">
    ${overallPass ? 'ALL CHECKS PASSED' : `${failedSteps.length} CHECK(S) FAILED`}
  </div>
  ${failureSummary ? `<div class="failure-box">${escapeHtml(failureSummary)}</div>` : ''}
  ${healthGate ? `<div class="health"><strong>Snapshot Health Gate</strong><pre>${escapeHtml(JSON.stringify(healthGate, null, 2))}</pre></div>` : ''}
  ${buildInfo ? `<div class="health"><strong>Build Lock</strong><pre>${escapeHtml(JSON.stringify(buildInfo, null, 2))}</pre></div>` : ''}
  <h2>Suite Steps</h2>
  <table><thead><tr><th></th><th>Step</th><th>Detail</th></tr></thead><tbody>${stepRows}</tbody></table>
  <h2>Diff Details</h2>
  ${reportSections || '<p class="muted">No diff reports</p>'}
</body>
</html>`
}

/**
 * Build text failure summary for GitHub Actions step summary / logs.
 */
export function buildFailureSummary(suiteResults, reports) {
  const failed = suiteResults.filter((s) => !s.passed)
  if (!failed.length) return null

  const lines = failed.map((s) => `✗ ${s.name}${s.detail ? `: ${s.detail}` : ''}`)

  for (const [key, report] of Object.entries(reports)) {
    if (report?.passed === false && report.results) {
      for (const r of report.results.filter((x) => !x.passed)) {
        lines.push(`  [${key}/${r.scope}] ${r.report ?? formatDiffReport(r.diffs ?? [])}`)
      }
    }
  }

  return lines.join('\n')
}
