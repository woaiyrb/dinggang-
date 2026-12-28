const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const assert = require('node:assert/strict')
const { execFileSync } = require('node:child_process')
const { webcrypto } = require('node:crypto')
const { parse, compileScript } = require('@vue/compiler-sfc')
const ts = require('typescript')
const vue = require('vue')

const root = path.resolve(__dirname, '..')
const baseline = process.argv.includes('--baseline')
const deferred = () => {
  let resolve, reject
  const promise = new Promise((yes, no) => { resolve = yes; reject = no })
  return { promise, resolve, reject }
}
const flush = async () => { await vue.nextTick(); await new Promise(resolve => setImmediate(resolve)); await vue.nextTick() }
const page = id => ({ items: [{ id, title: `Article ${id}`, status: 0 }], total: 1, page_no: 1, page_size: 10 })
const student = { id: 7, role_code: 'STUDENT', username: 'student', team_id: 3, team_name: 'Test team' }

const paginationModule = { exports: {} }
vm.runInNewContext(ts.transpileModule(fs.readFileSync(path.join(root, 'src/utils/pagination.ts'), 'utf8'), {
  compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 },
}).outputText, { exports: paginationModule.exports, Error })

function loadComponent(file, overrides = {}, props = {}) {
  const unmount = []
  const notices = []
  const scope = vue.effectScope()
  const mocks = {
    vue: { ...vue, onMounted() {}, onBeforeUnmount: fn => unmount.push(fn), onUnmounted: fn => unmount.push(fn) },
    'vue-router': { useRoute: () => ({ query: {}, params: {} }), useRouter: () => ({ push() {}, replace() {} }) },
    pinia: { storeToRefs: store => store },
    '@/store/theme': { useThemeStore: () => ({ primaryColor: vue.ref('#00aa88') }) },
    '@/store/user': { useUserStore: () => ({ isStudent: true, roleCode: 'STUDENT' }) },
    '@vueuse/core': { useElementSize: () => ({ width: vue.ref(1000) }), useIntersectionObserver() {} },
    '@/utils/date': { formatDateTime: value => value, formatDateInput: () => '2026-09-15', createRecentDateRange: () => ['2026-09-01', '2026-09-15'] },
    '@/utils/session': { getStoredUser: () => student },
    '@/lib/toast': { toast: { error: message => notices.push(message), success: message => notices.push(message) } },
    '@/api/auth': { userAuthApi: { me: async () => student } },
    '@/utils/pagination': paginationModule.exports,
    ...overrides,
  }
  const source = baseline ? execFileSync('git', ['show', `HEAD:${file}`], { cwd: root, encoding: 'utf8' }) : fs.readFileSync(path.join(root, file), 'utf8')
  const script = compileScript(parse(source).descriptor, { id: file }).content
  const code = ts.transpileModule(script, { compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 } }).outputText
  const stub = new Proxy({ __esModule: true, default: {} }, { get: (target, name) => name in target ? target[name] : () => null })
  const module = { exports: {} }
  vm.runInNewContext(code, {
    module, exports: module.exports, require: name => mocks[name] || stub,
    console, Error, crypto: webcrypto,
    document: { addEventListener() {}, removeEventListener() {}, body: { classList: { toggle() {}, remove() {} } } },
    CustomEvent: class { constructor(type, options) { this.type = type; this.detail = options?.detail } },
    window: { addEventListener() {}, removeEventListener() {}, dispatchEvent() {}, clearTimeout, setTimeout },
  }, { filename: file })
  const ctx = scope.run(() => module.exports.default.setup(props, { expose() {}, emit() {} }))
  return { ctx, dispose() { unmount.forEach(fn => fn()); scope.stop() }, notices }
}

async function dynamicsRequests() {
  const old = deferred(), current = deferred()
  const requests = []
  const api = { feed: params => { requests.push(params); return requests.length === 1 ? old.promise : current.promise } }
  const fixture = loadComponent('src/views/user/Dynamics.vue', { '@/api/content': { userContentApi: api } })
  try {
    const c = fixture.ctx
    const first = c.loadFeed()
    const filtered = c.changeCategory(7)
    assert.equal(requests.length, 2, 'Changing category during a request must issue the new filtered query')
    assert.equal(requests[1].category_id, 7)
    current.resolve(page(2)); await filtered
    old.resolve(page(1)); await first
    assert.equal(c.posts.value[0].id, 2, 'An obsolete response must not replace the selected category')
    const failed = deferred()
    api.feed = () => failed.promise
    c.pageNo.value = 2
    const more = c.loadFeed(true)
    failed.reject(new Error('offline')); await more
    assert.equal(c.pageNo.value, 1, 'Failed infinite-scroll pages must not be skipped on retry')
    assert.equal(c.posts.value[0].id, 2)
    let retryPage
    api.feed = async params => { retryPage = params.page_no; return page(3) }
    c.retryFeed(); await flush()
    assert.equal(retryPage, 2)
    assert.deepEqual(Array.from(c.posts.value, item => item.id), [2, 3])
    const leaving = deferred(); api.feed = () => leaving.promise
    const last = c.loadFeed(); fixture.dispose(); leaving.resolve(page(4)); await last
    assert.equal(c.posts.value[0].id, 2)
  } finally { fixture.dispose() }
}

async function submissionRequests() {
  const old = deferred(), current = deferred()
  let calls = 0
  const api = { mine: () => ++calls === 1 ? old.promise : current.promise }
  const fixture = loadComponent('src/views/user/Submission.vue', { '@/api/content': { userContentApi: api, adminContentApi: {} } })
  try {
    const c = fixture.ctx
    c.currentUser.value = student
    c.filters.value.keyword = 'first'
    const first = c.loadMineArticles(1)
    c.filters.value.keyword = 'second'
    const second = c.loadMineArticles(1)
    current.resolve(page(2)); await second
    old.resolve(page(1)); await first
    assert.equal(c.myArticles.value[0].id, 2, 'A slow old search must not replace the current submission results')
    api.mine = async () => { throw new Error('offline') }
    await c.loadMineArticles()
    assert.equal(c.mineError.value, 'offline')
    api.mine = async () => page(3)
    await c.loadMineArticles()
    assert.equal(c.mineError.value, '')
    assert.equal(c.myArticles.value[0].id, 3)
  } finally { fixture.dispose() }
}

async function unpublishedAnnouncementHistory() {
  let historyCalls = 0, activityCalls = 0
  const api = {
    getAnnouncement: async () => { activityCalls++; throw new Error('平台公告不存在或已下线') },
    listMine: async id => { historyCalls++; return { items: [{ id: 1, announcement_id: id, announcement_title: 'Archived activity', title: 'Saved submission' }], total: 1, page_no: 1 } },
  }
  const props = vue.reactive({ open: true, announcementId: 8, initialTab: 'mine' })
  const fixture = loadComponent('src/components/announcements/AnnouncementSubmissionDialog.vue', { '@/api/announcementSubmissions': { announcementSubmissionApi: api } }, props)
  try {
    const c = fixture.ctx
    await flush()
    assert.equal(historyCalls, 1, 'Own history must remain available when the announcement has been unpublished')
    assert.equal(activityCalls, 0, 'History must not depend on the published-announcement endpoint')
    assert.equal(c.selectedHistory.value.announcement_title, 'Archived activity')
    assert.equal(c.loadError.value, '')
    c.showSubmit(); await flush()
    assert.match(c.loadError.value, /已下线/)
    await c.initialize('mine'); await flush()
    assert.equal(c.loadError.value, '')
    assert.equal(c.historyItems.value.length, 1)
    const late = deferred(); api.listMine = () => late.promise
    const pending = c.loadMine(); props.open = false; await flush()
    late.resolve({ items: [{ id: 99 }], total: 1, page_no: 1 }); await pending
    assert.equal(c.historyItems.value[0].id, 1)
  } finally { fixture.dispose() }
}

const optionPage = (pageNo, extra = {}) => ({
  items: Array.from({ length: pageNo === 1 ? 100 : 1 }, (_, index) => ({ id: (pageNo - 1) * 100 + index + 1, ...extra })),
  total: 101, page_no: pageNo, page_size: 100,
})

async function auditPermissionOptions() {
  const requests = []
  const api = {
    getUsers: async params => { requests.push(params); return optionPage(params.page_no) },
    getDirectories: async () => ({ teams: [] }),
  }
  const fixture = loadComponent('src/views/admin/AuditPermissions.vue', { '@/api/adminFoundation': { adminFoundationApi: api } })
  try {
    const c = fixture.ctx
    await c.loadOptions()
    assert.equal(c.users.value.length, 101, 'Reviewer selection must include enabled accounts after the first 100')
    assert.deepEqual(requests.map(item => item.page_no), [1, 2])
    assert.ok(requests.every(item => item.status === 1 && item.page_size === 100))
    api.getUsers = async params => {
      if (params.page_no === 2) throw new Error('second page offline')
      return optionPage(1, { nickname: 'Partial replacement' })
    }
    await c.loadOptions()
    assert.equal(c.optionsError.value, 'second page offline')
    assert.equal(c.users.value[0].nickname, undefined, 'A partial failed option refresh must not replace the complete list')
    api.getUsers = async params => optionPage(params.page_no)
    await c.loadOptions()
    assert.equal(c.optionsError.value, '')
    const late = deferred(); api.getUsers = () => late.promise
    const pending = c.loadOptions(); fixture.dispose(); late.resolve({ items: [], total: 0 }); await pending
    assert.equal(c.users.value.length, 101, 'Option requests finishing after unmount must be discarded')
  } finally { fixture.dispose() }
}

async function userManagementOptions() {
  const fixture = loadComponent('src/views/admin/Users.vue', {
    '@/api/adminFoundation': { adminFoundationApi: {
      getRoles: async params => ({ items: [{ id: 1, role_code: 'TEACHER' }, { id: 2, role_code: 'STUDENT' }], total: 2, page_no: params.page_no, page_size: 100 }),
      getTeams: async params => optionPage(params.page_no),
    } },
  })
  try {
    await fixture.ctx.fetchOptions()
    assert.equal(fixture.ctx.teamOptions.value.length, 101, 'User management team selectors must include the second page')
    assert.deepEqual(Array.from(fixture.ctx.roleOptions.value, item => item.role_code), ['TEACHER'])
  } finally { fixture.dispose() }
}

async function teamInstructorOptions() {
  const fixture = loadComponent('src/views/admin/Teams.vue', {
    '@/api/adminFoundation': { adminFoundationApi: {
      getUsers: async params => params.role_code === 'INSTRUCTOR'
        ? { items: [{ id: 200, role_code: 'INSTRUCTOR' }], total: 1, page_no: 1, page_size: 100 }
        : optionPage(params.page_no, { role_code: 'TEACHER' }),
    } },
  })
  try {
    await fixture.ctx.fetchInstructorOptions()
    assert.equal(fixture.ctx.instructorOptions.value.length, 102, 'Instructor choices must include all pages and both supported teacher roles')
    assert.ok(fixture.ctx.instructorOptions.value.some(item => item.id === 200))
  } finally { fixture.dispose() }
}

async function announcementReadState() {
  let failId = 2
  const records = [{ id: 1, title: 'A', is_read: false }, { id: 2, title: 'B', is_read: false }]
  const api = {
    platformAnnouncements: async params => {
      const items = records.filter(item => !params.unread_only || !item.is_read)
      const start = ((params.page_no || 1) - 1) * params.page_size
      return { items: items.slice(start, start + params.page_size).map(item => ({ ...item })), total: items.length }
    },
    markPlatformAnnouncementRead: async id => {
      if (id === failId) throw new Error('offline')
      records.find(item => item.id === id).is_read = true
    },
    updateNotificationPreferences: () => { throw new Error('Must not use a second read-state store') },
  }
  const notices = []
  const fixture = loadComponent('src/views/user/PlatformAnnouncementsList.vue', {
    '@/api/content': { userContentApi: api },
    'element-plus': { ElMessage: { error: m => notices.push(m), success: m => notices.push(m) } },
  })
  try {
    const c = fixture.ctx
    await c.reload()
    assert.equal(c.unreadCount.value, 2)
    assert.equal(c.isAnnouncementRead(1), false)
    await c.openAnnouncement(c.announcements.value[1])
    assert.equal(c.isAnnouncementRead(2), false, 'Failed write must not present read success')
    assert.equal(c.unreadCount.value, 2)
    assert.ok(c.readSyncError.value)
    await c.markAllRead()
    assert.equal(c.unreadCount.value, 1, 'Partial bulk failure must refresh actual state')
    assert.equal(c.isAnnouncementRead(1), true)
    assert.equal(c.isAnnouncementRead(2), false)
    assert.ok(notices.some(m => m.includes('部分')))
    failId = null
    await c.retryAnnouncementRead(c.announcements.value[1])
    await c.reload()
    assert.equal(c.unreadCount.value, 0)
    assert.equal(c.isAnnouncementRead(2), true)
    c.announcements.value = [{ id: 3 }]
    assert.equal(c.isAnnouncementRead(3), null, 'Old backend must not be mislabeled unread')
    assert.equal(c.readStateAvailable.value, false)
  } finally { fixture.dispose() }
}

(async () => {
  let failed = 0
  const tests = { announcementReadState, dynamicsRequests, submissionRequests, unpublishedAnnouncementHistory, auditPermissionOptions, userManagementOptions, teamInstructorOptions }
  for (const [name, test] of Object.entries(tests)) {
    try { await test(); console.log(`PASS ${name}`) }
    catch (error) { failed++; console.log(`${baseline ? 'REPRODUCED' : 'FAIL'} ${name}: ${error.message}`) }
  }
  if (baseline ? failed !== Object.keys(tests).length : failed !== 0) process.exitCode = 1
  else console.log(baseline ? 'All original defects reproduced without network access.' : 'All request-state regression checks passed without network access.')
})()
