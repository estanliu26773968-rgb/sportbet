/**
 * k6 Exposure 并发压测脚本
 * 用法: k6 run -e BASE_URL=http://localhost:8080 -e TOKEN=<jwt> exposure-k6.js
 */
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Counter, Rate } from 'k6/metrics';

const successRate = new Rate('bet_success');
const limitRate = new Rate('bet_limit_exceeded');
const errors = new Counter('bet_errors');

export const options = {
  scenarios: {
    concurrent_single_bet: {
      executor: 'shared-iterations',
      vus: __ENV.VUS ? parseInt(__ENV.VUS) : 10,
      iterations: __ENV.ITER ? parseInt(__ENV.ITER) : 10,
      maxDuration: '2m',
    },
  },
};

const BASE = __ENV.BASE_URL || 'http://localhost:8080';
const TOKEN = __ENV.TOKEN || '';
const ODDS_ID = __ENV.ODDS_ID || '50001';
const ODDS_VALUE = __ENV.ODDS_VALUE || '2.1500';
const ODDS_VERSION = __ENV.ODDS_VERSION || '1';
const STAKE = __ENV.STAKE || '20';

export default function () {
  const idem = `K6_${__VU}_${__ITER}_${Date.now()}`;
  const payload = JSON.stringify({
    betType: 'PRE_MATCH',
    totalStake: parseFloat(STAKE),
    idempotentKey: idem,
    selections: [{
      oddsId: parseInt(ODDS_ID),
      oddsValue: parseFloat(ODDS_VALUE),
      oddsVersion: parseInt(ODDS_VERSION),
    }],
  });

  const res = http.post(`${BASE}/api/sportsbook/bet`, payload, {
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${TOKEN}`,
      'X-Tenant-Id': '1',
    },
  });

  const ok = check(res, { 'status 200': (r) => r.status === 200 });
  if (!ok) {
    errors.add(1);
    return;
  }
  const body = res.json();
  if (body.code === 0) {
    successRate.add(true);
    limitRate.add(false);
  } else if (body.code === 4003) {
    successRate.add(false);
    limitRate.add(true);
  } else {
    errors.add(1);
    successRate.add(false);
    limitRate.add(false);
  }
  sleep(0.05);
}

export function handleSummary(data) {
  return {
    stdout: JSON.stringify(data.metrics, null, 2),
  };
}
