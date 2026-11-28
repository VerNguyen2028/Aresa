const fs = require('node:fs');
const path = require('node:path');
const assert = require('node:assert/strict');
const { spawn } = require('node:child_process');
const { chromium, expect } = require('@playwright/test');
const suites = { ...require('./cases/candidate-company.cjs'), admin: require('./cases/admin.cjs') };
const names = { auth: 'Test wed 01 — Đăng ký, đăng nhập, đăng xuất', apply: 'Test wed 02 — Ứng tuyển công việc', recruitment: 'Test wed 03 — Doanh nghiệp đăng tuyển', admin: 'Test wed 04 — Admin duyệt xác minh' };
const frontend = path.resolve(__dirname, '../frontend');
const baseURL = 'http://127.0.0.1:3002';
const headed = process.argv.includes('--headed');
const runName = new Date().toISOString().replace(/[:.]/g, '-');
const directory = path.join(__dirname, 'runs', runName);
const results = [];
const environment = { startedAt: new Date().toISOString(), baseURL, mode: 'frontend-local', headed, scope: '48 case giao diện dùng dữ liệu trình duyệt riêng; kết nối PostgreSQL được kiểm tra riêng, không gộp vào tỷ lệ đạt giao diện.', node: process.version, playwright: require('../frontend/node_modules/@playwright/test/package.json').version, next: require('../frontend/node_modules/next/package.json').version };
const json = (filename, data) => fs.writeFileSync(filename, JSON.stringify(data, (_, value) => value, 2) + '\n');
const escape = value => String(value ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]);
const counts = rows => Object.fromEntries(['Passed', 'Failed', 'Pending', 'N/A'].map(status => [status, rows.filter(row => row.status === status).length]));
const relative = filename => path.relative(directory, filename).split(path.sep).join('/');

for (const tests of Object.values(suites)) assert.equal(tests.length, 12);
assert.equal(new Set(Object.values(suites).flat().map(test => test.id)).size, 48);
for (const folder of ['data', 'artifacts']) fs.mkdirSync(path.join(directory, folder), { recursive: true });
fs.copyFileSync(path.join(__dirname, 'fixtures/input.json'), path.join(directory, 'input.json'));
json(path.join(__dirname, 'fixtures/test-cases.json'), Object.entries(suites).flatMap(([suite, tests]) => tests.map(({ run, ...test }) => ({ suite: names[suite], ...test }))));
json(path.join(__dirname, 'latest.json'), { run: runName, report: `runs/${runName}/report.html` });
fs.writeFileSync(path.join(__dirname, 'index.html'), `<!doctype html><meta charset="utf-8"><meta http-equiv="refresh" content="0; url=runs/${runName}/report.html"><a href="runs/${runName}/report.html">Mở kết quả lần chạy mới nhất</a>`);

function saveReport() {
  json(path.join(directory, 'results.json'), results);
  json(path.join(directory, 'environment.json'), environment);
  const headers = ['id', 'description', 'status', 'actual', 'date', 'durationMs'];
  const cell = value => `"${String(value ?? '').replace(/"/g, '""')}"`;
  fs.writeFileSync(path.join(directory, 'results.csv'), '\uFEFF' + [headers, ...results.map(row => headers.map(header => row[header]))].map(row => row.map(cell).join(',')).join('\r\n'));
  const totals = counts(results);
  const databaseFile = path.join(directory, 'database-results.json');
  const database = fs.existsSync(databaseFile) ? JSON.parse(fs.readFileSync(databaseFile, 'utf8').replace(/^\uFEFF/, '')) : [];
  if (environment.databaseError) database.length = 0;
  const sections = Object.keys(suites).map(suite => {
    const rows = results.filter(row => row.suite === suite);
    return `<section><h2>${escape(names[suite])}</h2><p>${escape(JSON.stringify(counts(rows)))}</p><table><thead><tr><th>Test Case ID</th><th>Nội dung / Kết quả thực tế</th><th>Trạng thái</th><th>Minh chứng</th></tr></thead><tbody>${rows.map(row => `<tr><td>${escape(row.id)}</td><td><strong>${escape(row.description)}</strong><details><summary>Xem chi tiết</summary><p><b>Điều kiện:</b> ${escape(row.preconditions)}</p><ol>${row.steps.map(step => `<li>${escape(step)}</li>`).join('')}</ol><p><b>Mong đợi:</b> ${escape(row.expected)}</p><pre>${escape(row.actual)}</pre></details></td><td class="${row.status}">${escape(row.status)}</td><td>${row.evidence.map(file => `<a href="${escape(file)}">${escape(path.basename(file))}</a>`).join('<br>')}</td></tr>`).join('')}</tbody></table></section>`;
  }).join('');
  fs.writeFileSync(path.join(directory, 'report.html'), `<!doctype html><html lang="vi"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Aresa — Kết quả test web</title><style>body{font:16px/1.5 Arial,sans-serif;color:#172033;max-width:1400px;margin:32px auto;padding:0 24px;background:#f6f8fb}h1,h2{line-height:1.2}section,header{background:white;border:1px solid #d8e1ed;border-radius:8px;padding:24px;margin-bottom:24px}table{width:100%;border-collapse:collapse}th,td{text-align:left;border-bottom:1px solid #d8e1ed;padding:12px;vertical-align:top}th{background:#edf4fc}td:first-child{white-space:nowrap}a{color:#0966c3;overflow-wrap:anywhere}pre{white-space:pre-wrap;overflow-wrap:anywhere;font:14px/1.5 Consolas,monospace}.Passed{color:#157238;font-weight:bold}.Failed{color:#b52129;font-weight:bold}.Pending{color:#895f09;font-weight:bold}summary{cursor:pointer;color:#0966c3}.counts{font-size:20px;font-weight:bold}</style><header><h1>Aresa — Kết quả kiểm thử web</h1><p>${escape(environment.scope)}</p><p>Bắt đầu: ${escape(environment.startedAt)} · ${environment.finishedAt ? 'Đã hoàn tất' : 'Đang chạy'} · ${escape(environment.browser || '')}</p><p class="counts">${results.length}/48 case — Passed: ${totals.Passed} · Failed: ${totals.Failed} · Pending: ${totals.Pending} · N/A: ${totals['N/A']}</p><p><a href="input.json">Dữ liệu đầu vào</a> · <a href="results.csv">Kết quả CSV (mở bằng Excel)</a> · <a href="results.json">Kết quả JSON</a> · <a href="environment.json">Môi trường</a></p><p>Các lần chạy cũ được giữ nguyên. Kết quả mới được ghi theo thực thi; không đặt trước tỷ lệ Passed/Failed.</p></header>${sections}<section><h2>Kết nối PostgreSQL thật (kiểm tra riêng)</h2><p>Database → ORG/REC → API Next.js tại cổng 3000. Bản ghi tạm được xóa sau kiểm tra. Không xác nhận luồng đăng nhập/ghi dữ liệu từ giao diện khi chưa có IAM/JWT.</p>${database.length ? `<p>${database.filter(check => check.passed).length}/${database.length} bước đạt. <a href="database-results.json">Xem chi tiết</a></p>` : `<p>${escape(environment.databaseError || 'Chưa có kết quả kiểm tra database trong lần chạy này.')}</p>`}</section></html>`);
}

function command(executable, args, options, logName) {
  return new Promise((resolve, reject) => {
    const log = fs.createWriteStream(path.join(directory, logName));
    const child = spawn(executable, args, { ...options, windowsHide: true });
    child.stdout?.on('data', chunk => { log.write(chunk); process.stdout.write(chunk); });
    child.stderr?.on('data', chunk => { log.write(chunk); process.stderr.write(chunk); });
    child.on('error', error => { log.end(); reject(error); });
    child.on('exit', code => { log.end(); code === 0 ? resolve() : reject(new Error(`${logName}: exit ${code}`)); });
  });
}

async function snapshot(page) {
  const data = await page.evaluate(() => ({
    url: location.href,
    browserData: JSON.parse(localStorage.getItem('aresa.frontend.v1') || 'null'),
    formValues: [...document.querySelectorAll('input,select,textarea')].filter(element => element.type !== 'password').map(element => ({ name: element.getAttribute('aria-label') || element.name || element.id, type: element.type, value: element.value, checked: element.checked })),
  }));
  return JSON.parse(JSON.stringify(data, (key, value) => /password|token|secret/i.test(key) ? '[đã ẩn]' : value));
}

(async () => {
  let server;
  let browser;
  let serverLog;
  saveReport();
  try {
    // Use a separate local-data build; never reuse the API-mode server on port 3000.
    const env = { ...process.env, NEXT_PUBLIC_DATA_SOURCE: 'local', ARESA_API_TESTS: '' };
    await command(process.execPath, ['node_modules/next/dist/bin/next', 'build'], { cwd: frontend, env }, 'build.log');
    environment.buildId = fs.readFileSync(path.join(frontend, '.next-web/BUILD_ID'), 'utf8').trim();
    const probe = await fetch(baseURL).then(() => true).catch(() => false);
    assert.equal(probe, false, 'Port 3002 is already occupied; do not reuse an unrelated server.');
    serverLog = fs.openSync(path.join(directory, 'server.log'), 'w');
    server = spawn(process.execPath, ['node_modules/next/dist/bin/next', 'start', '--hostname', '127.0.0.1', '--port', '3002'], { cwd: frontend, env, windowsHide: true, stdio: ['ignore', serverLog, serverLog] });
    let startupError;
    server.on('error', error => { startupError = error; });
    let ready = false;
    for (let attempt = 0; attempt < 60; attempt++) {
      if (startupError || server.exitCode !== null) throw startupError || new Error('Isolated test server stopped during startup.');
      ready = await fetch(`${baseURL}/login`, { signal: AbortSignal.timeout(1500) }).then(response => response.ok).catch(() => false);
      if (ready) break;
      await new Promise(resolve => setTimeout(resolve, 500));
    }
    assert.equal(ready, true, 'The isolated local-data server did not start.');
    browser = await chromium.launch({ channel: 'chrome', headless: !headed, slowMo: headed ? 200 : 0 });
    environment.browser = `Google Chrome ${browser.version()}`;
    const preparation = await browser.newContext({ baseURL });
    try {
      const page = await preparation.newPage();
      const { member } = require('./fixtures/input.json').accounts;
      await page.goto('/login');
      await page.getByRole('textbox', { name: /^Email/ }).fill(member.email);
      await page.getByLabel('Mật khẩu', { exact: true }).fill(member.password);
      await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
      await expect(page.getByRole('button', { name: 'Mở menu tài khoản' })).toBeVisible();
      const initial = await snapshot(page);
      assert.ok(initial.browserData?.jobs?.some(job => job.id === 'j1'), 'The test server must use explicit local fixtures.');
      json(path.join(__dirname, 'fixtures/initial-state.json'), initial.browserData);
    } finally { await preparation.close(); }
    for (const [suite, tests] of Object.entries(suites)) {
      for (const test of tests) {
        const context = await browser.newContext({ baseURL, viewport: { width: 1440, height: 1000 } });
        const page = await context.newPage();
        page.setDefaultTimeout(10000);
        page.setDefaultNavigationTimeout(15000);
        const errors = [];
        page.on('pageerror', error => errors.push(error.message));
        const { run, ...description } = test;
        const record = { ...description, suite, date: new Date().toISOString(), tester: 'Playwright / Google Chrome', status: 'Passed', actual: '', evidence: [] };
        const started = Date.now();
        await context.tracing.start({ screenshots: true, snapshots: true });
        try {
          await page.goto('/login');
          await expect(page.getByRole('textbox', { name: /^Email/ })).toBeVisible();
          const actual = await run(page);
          if (actual && typeof actual === 'object') Object.assign(record, actual);
          else record.actual = actual || 'Các kiểm tra trong case đã đạt.';
        } catch (error) {
          record.status = 'Failed';
          record.actual = String(error.stack || error);
        }
        try {
          await expect(page.locator('.loading-shell')).toHaveCount(0);
          const dataFile = path.join(directory, 'data', `${test.id}.json`);
          json(dataFile, { testCaseId: test.id, scope: 'frontend-local', ...(await snapshot(page)), pageErrors: errors });
          record.evidence.push(relative(dataFile));
          const screenshot = path.join(directory, 'artifacts', `${test.id}.png`);
          await page.screenshot({ path: screenshot, fullPage: true });
          record.evidence.push(relative(screenshot));
          if (record.status === 'Failed') {
            const trace = path.join(directory, 'artifacts', `${test.id}.trace.zip`);
            await context.tracing.stop({ path: trace });
            record.evidence.push(relative(trace));
          } else await context.tracing.stop();
        } catch (error) { record.evidenceError = String(error.message); }
        finally { await context.close(); }
        record.durationMs = Date.now() - started;
        results.push(record);
        saveReport();
        console.log(`${record.id} ${record.status}: ${record.actual.slice(0, 160)}`);
      }
    }
    assert.equal(results.length, 48);
    try {
      await command('pwsh', ['-NoProfile', '-File', path.join(__dirname, 'check-postgres.ps1'), '-ResultDirectory', directory], {}, 'database.log');
    } catch (error) { environment.databaseError = String(error.message); }
  } catch (error) {
    environment.runError = String(error.stack || error);
    throw error;
  } finally {
    if (browser) await browser.close();
    if (server && server.exitCode === null) server.kill();
    if (serverLog !== undefined) fs.closeSync(serverLog);
    environment.finishedAt = new Date().toISOString();
    saveReport();
    console.log(`Report: ${path.join(directory, 'report.html')}`);
    console.log(JSON.stringify(counts(results)));
  }
  if (results.some(result => result.status === 'Failed') || environment.databaseError) process.exitCode = 1;
})().catch(error => { console.error(error); process.exitCode = 1; });
