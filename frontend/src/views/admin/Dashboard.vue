<template>
  <div class="dashboard-container">
    <div v-if="loading" class="loading-mask">
      <Loader2 class="loading-spinner" />
    </div>

    <page-header
      class="page-header"
      title="数据看板"
      subtitle="实时掌握实习支教宣传平台运行情况与内容传播效果"
    >
      <template #actions>
        <div class="dashboard-filters">
          <span class="filter-label">统计维度</span>
          <Tabs v-model="timeRange" @update:model-value="handleQuickRangeChange">
            <TabsList class="range-tabs">
              <TabsTrigger value="7">周</TabsTrigger>
              <TabsTrigger value="30">月</TabsTrigger>
              <TabsTrigger value="90">学期</TabsTrigger>
            </TabsList>
          </Tabs>
          <input
            type="date"
            aria-label="统计开始日期"
            :value="dateRange?.[0] ?? ''"
            :max="dateRange?.[1] || latestSelectableDate"
            class="date-input"
            @change="onStartDateChange"
          />
          <span class="date-sep">~</span>
          <input
            type="date"
            aria-label="统计结束日期"
            :value="dateRange?.[1] ?? ''"
            :min="dateRange?.[0] || undefined"
            :max="latestSelectableDate"
            class="date-input"
            @change="onEndDateChange"
          />
        </div>
      </template>
    </page-header>

    <div v-if="loadError" class="load-error" role="alert">
      <span>数据看板加载失败，请重试。</span>
      <button type="button" class="team-link" @click="loadStats">重新加载</button>
    </div>

    <section class="stat-grid" aria-label="核心数据">
      <button
        v-for="item in topStats"
        :key="item.label"
        type="button"
        class="stat-card"
        :style="{ '--accent': item.color, '--accent-bg': item.bg }"
        :aria-label="`${item.label} ${item.value}，${item.detailLabel}`"
        @click="openTeamRanking(item.sortKey)"
      >
        <span class="stat-icon">
          <component :is="iconMap[item.icon]" class="stat-svg-icon" />
        </span>
        <span class="stat-copy">
          <span class="stat-label">{{ item.label }}</span>
          <strong class="stat-value">{{ item.value }}</strong>
          <span v-if="item.trendText" class="stat-compare" :class="item.trendClass">
            较上期
            <b>{{ item.trendText }}</b>
          </span>
          <span class="stat-detail">{{ item.detailLabel }} <span aria-hidden="true">→</span></span>
        </span>
      </button>
    </section>

    <PracticeMaterialEntrances management />

    <section class="panel team-details-panel" aria-label="分队数据明细">
      <header class="panel-header team-details-header">
        <div>
          <h3>分队数据明细 <span class="team-count">{{ stats?.team_ranking?.length || 0 }} 个分队</span></h3>
          <p class="team-details-hint">点击分队名称查看基本信息，点击表头按数量排序</p>
        </div>
        <label class="team-search">
          <span class="sr-only">搜索分队、区域或学校</span>
          <input v-model="teamSearch" type="search" placeholder="搜索分队、区域或学校" />
        </label>
      </header>
      <p class="team-range">{{ selectedRangeLabel }} · 上稿数为已发布稿件数</p>
      <DashboardTeamRankingTable
        v-model:sort-key="teamSortKey"
        v-model:sort-order="teamSortOrder"
        :team-ranking="filteredTeams"
        :empty-text="teamSearch.trim() ? '未找到匹配的分队，请尝试其他名称、区域或学校' : undefined"
        @open-team="openTeamDetail"
      />
    </section>

    <section class="top-chart-grid">
      <article class="panel trend-panel">
        <header class="panel-header">
          <h3>投稿趋势（{{ selectedRangeLabel }}）</h3>
          <Select v-model="trendType">
            <SelectTrigger class="mini-select">
              <SelectValue placeholder="投稿量" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="count">投稿量</SelectItem>
            </SelectContent>
          </Select>
        </header>

        <div class="line-chart" aria-label="投稿趋势折线图">
          <svg viewBox="0 0 620 228" preserveAspectRatio="none" role="img">
            <defs>
              <linearGradient id="lineArea" x1="0" x2="0" y1="0" y2="1">
                <stop offset="0%" stop-color="var(--primary-color)" stop-opacity="0.22" />
                <stop offset="100%" stop-color="var(--primary-color)" stop-opacity="0.02" />
              </linearGradient>
            </defs>
            <g class="grid-lines">
              <line v-for="tick in yTicks" :key="tick.y" x1="48" x2="598" :y1="tick.y" :y2="tick.y" />
            </g>
            <g class="y-labels">
              <text v-for="tick in yTicks" :key="tick.y" x="10" :y="tick.y + 4">{{ tick.label }}</text>
            </g>
            <path v-if="trendAreaPath" class="area" :d="trendAreaPath" />
            <path v-if="trendLinePath" class="trend-line" :d="trendLinePath" />
            <g class="points">
              <circle v-for="point in trendPoints" :key="point.label" :cx="point.x" :cy="point.y" r="5" />
            </g>
            <g v-if="maxTrendPoint" class="line-tip">
              <rect :x="maxTrendPoint.x - 20" :y="Math.max(maxTrendPoint.y - 38, 6)" width="40" height="26" rx="13" />
              <text :x="maxTrendPoint.x" :y="Math.max(maxTrendPoint.y - 21, 23)">{{ maxTrendPoint.value }}</text>
            </g>
            <g class="x-labels">
              <text v-for="point in visibleTrendLabels" :key="point.label" :x="point.x" y="224">{{ point.label }}</text>
            </g>
          </svg>
          <div v-if="!trendPoints.length" class="empty-state">暂无趋势数据</div>
        </div>
      </article>

      <article class="panel status-panel">
        <header class="panel-header">
          <h3>稿件状态分布</h3>
        </header>
        <p v-if="!statusStats.length" class="empty-cell">暂无状态数据</p>
        <div v-else class="donut-layout">
          <div class="donut-ring" :style="{ background: donutGradient }" aria-hidden="true"></div>
          <div class="legend-list">
            <div v-for="item in statusStats" :key="item.label" class="legend-item">
              <span class="legend-dot" :style="{ backgroundColor: item.color }"></span>
              <span>{{ item.label }}：</span>
              <b>{{ item.value }}</b>
              <span>({{ item.percent }})</span>
            </div>
          </div>
        </div>
      </article>

      <article class="panel interaction-panel">
        <header class="panel-header">
          <h3>互动类型分布</h3>
        </header>
        <p v-if="!interactionBars.length" class="empty-cell">暂无互动数据</p>
        <div v-else class="interaction-list">
          <div v-for="bar in interactionBars" :key="bar.label" class="interaction-row">
            <span class="interaction-label">{{ bar.label }}</span>
            <div class="progress-track">
              <span
                class="progress-fill"
                :style="{ width: bar.percent + '%', backgroundColor: bar.color }"
              ></span>
            </div>
            <span class="interaction-value">{{ bar.valueText }} ({{ bar.percent }}%)</span>
          </div>
        </div>
      </article>
    </section>

    <section class="bottom-grid">
      <article class="panel table-panel">
        <header class="panel-header">
          <h3>热门稿件 TOP5</h3>
          <button
            type="button"
            class="more-button"
            data-testid="hot-articles-more"
            @click="openRankingDialog('articles')"
          >
            查看更多 <span aria-hidden="true">&gt;</span>
          </button>
        </header>
        <table class="hot-table">
          <thead>
            <tr>
              <th>排名</th>
              <th>稿件标题</th>
              <th>所属分队</th>
              <th>阅读量</th>
              <th>互动量</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(item, index) in hotManuscripts" :key="item.id">
              <td :class="{ top: index < 3 }">{{ index + 1 }}</td>
              <td>
                <button v-if="item.id && item.title" type="button" class="team-link text-left" @click="openArticleDetail(item.id)">{{ item.title }}</button>
                <span v-else>{{ item.title || '—' }}</span>
              </td>
              <td>
                <button v-if="item.teamId" type="button" class="team-link" @click="openTeamDetail(item.teamId)">{{ item.team }}</button>
                <span v-else>{{ item.team }}</span>
              </td>
              <td>{{ item.reads }}</td>
              <td>{{ item.interactions }}</td>
            </tr>
            <tr v-if="!hotManuscripts.length">
              <td colspan="5" class="empty-cell">暂无热门稿件</td>
            </tr>
          </tbody>
        </table>
      </article>

      <article class="panel team-panel">
        <header class="panel-header">
          <h3>分队投稿排行 TOP6</h3>
          <button
            type="button"
            class="more-button"
            data-testid="team-ranking-more"
            @click="openRankingDialog('teams')"
          >
            查看更多 <span aria-hidden="true">&gt;</span>
          </button>
        </header>
        <div class="bar-title">按投稿量排序，点击分队名称查看基本信息</div>
        <div class="team-chart">
          <div class="axis-labels">
            <span v-for="tick in teamAxisTicks" :key="tick">{{ tick }}</span>
          </div>
          <div class="bar-plot">
            <div class="bar-grid" aria-hidden="true">
              <span v-for="tick in teamAxisTicks" :key="tick"></span>
            </div>
            <div
              v-for="team in teamBars"
              :key="team.id"
              class="team-bar-item"
            >
              <span class="team-value">{{ team.value }}</span>
              <span class="team-bar" :style="{ height: `${team.percent}%` }"></span>
              <button type="button" class="team-label team-link" :title="team.title" @click="openTeamDetail(team.id)">{{ team.name }}</button>
              <span class="team-meta">{{ team.meta }}</span>
            </div>
            <div v-if="!teamBars.length" class="empty-state">暂无分队数据</div>
          </div>
        </div>
      </article>
    </section>

    <dashboard-ranking-dialog
      v-model:open="rankingDialogOpen"
      :mode="rankingDialogMode"
      :range-label="selectedRangeLabel"
      :hot-articles="stats?.hot_articles || []"
      :team-ranking="stats?.team_ranking || []"
      v-model:sort-key="teamSortKey"
      v-model:sort-order="teamSortOrder"
      @open-article="openArticleDetail"
      @open-team="openTeamDetail"
    />

    <DashboardTeamDetailDialog v-model:open="teamDetailOpen" :team-id="selectedTeamId" />

  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { toast } from '@/lib/toast'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { TrendingUp, TrendingDown, CheckCircle, AlertTriangle, Eye, EyeOff, Pointer, X, User, Loader2, GraduationCap, MessageSquare, Share2 } from 'lucide-vue-next'
import type { Component } from 'vue'
import PageHeader from '@/components/PageHeader.vue'
import PracticeMaterialEntrances from '@/components/PracticeMaterialEntrances.vue'
import DashboardRankingDialog from '@/components/admin/DashboardRankingDialog.vue'
import DashboardTeamRankingTable from '@/components/admin/DashboardTeamRankingTable.vue'
import DashboardTeamDetailDialog from '@/components/admin/DashboardTeamDetailDialog.vue'
import { sortDashboardTeams, type DashboardTeamSortKey, type DashboardSortOrder } from '@/components/admin/dashboardRanking'
import { adminContentApi, type DashboardStats } from '@/api/content'
import { createRecentDateRange, formatDateInput, type DateRange } from '@/utils/date'

const iconMap: Record<string, Component> = {
  TrendCharts: TrendingUp,
  Bottom: TrendingDown,
  CircleCheck: CheckCircle,
  Warning: AlertTriangle,
  View: Eye,
  Hide: EyeOff,
  Pointer: Pointer,
  CloseBold: X,
  UserFilled: User,
  School: GraduationCap,
  Message: MessageSquare,
  Share: Share2,
}

const DEFAULT_DASHBOARD_DAYS = 7
const latestSelectableDate = formatDateInput(new Date())
const timeRange = ref('7')
const dateRange = ref<DateRange>(createRecentDateRange(DEFAULT_DASHBOARD_DAYS))
const trendType = ref('count')
const loading = ref(false)
const loadError = ref(false)
let statsRequestId = 0
const stats = ref<DashboardStats | null>(null)
const router = useRouter()
const rankingDialogOpen = ref(false)
const rankingDialogMode = ref<'articles' | 'teams'>('articles')
const teamSortKey = ref<DashboardTeamSortKey>('article_count')
const teamSortOrder = ref<DashboardSortOrder>('desc')
const teamSearch = ref('')
const teamDetailOpen = ref(false)
const selectedTeamId = ref<number | null>(null)
const filteredTeams = computed(() => {
  const keyword = teamSearch.value.trim().toLocaleLowerCase()
  const teams = stats.value?.team_ranking || []
  return keyword ? teams.filter(team => [team.team_name, team.region, team.school_name]
    .some(value => value?.toLocaleLowerCase().includes(keyword))) : teams
})

const formatNumber = (value?: number) => value == null ? '—' : Number(value).toLocaleString()
const percent = (value: number, total: number) => (total > 0 ? Math.round((value / total) * 100) : 0)

const selectedRangeLabel = computed(() => {
  if (dateRange.value?.length === 2) {
    return `${dateRange.value[0]} 至 ${dateRange.value[1]}`
  }
  const labels: Record<string, string> = { '7': '周', '30': '月', '90': '学期' }
  return labels[timeRange.value] || `近${timeRange.value}天`
})

const trendMeta = (change?: number, unit = '%') => {
  if (change == null || !Number.isFinite(change)) return { trendText: '', trendClass: 'flat' }
  const value = change
  const prefix = value > 0 ? '+' : ''
  return {
    trendText: `${prefix}${value.toFixed(1)}${unit}`,
    trendClass: value > 0 ? 'up' : value < 0 ? 'down' : 'flat',
  }
}

const topStats = computed<Array<{
  label: string; value: string; sortKey: DashboardTeamSortKey; detailLabel: string
  trendText: string; trendClass: string; icon: string; color: string; bg: string
}>>(() => {
  const data = stats.value
  return [
    {
      label: '实习分队数',
      sortKey: 'team_name',
      detailLabel: '查看全部分队',
      value: formatNumber(data?.team_total),
      trendText: '',
      trendClass: 'flat',
      icon: 'UserFilled',
      color: '#8738e8',
      bg: '#f0e2ff',
    },
    {
      label: '累计投稿数',
      sortKey: 'article_count',
      detailLabel: '查看分队投稿排行',
      value: formatNumber(data?.article_total),
      ...trendMeta(data?.article_total_change),
      icon: Number(data?.article_total_change || 0) >= 0 ? 'TrendCharts' : 'Bottom',
      color: 'var(--primary-color)',
      bg: 'var(--primary-color-light)',
    },
    {
      label: '覆盖学校数',
      sortKey: 'team_name',
      detailLabel: '查看分队与学校',
      value: formatNumber(data?.covered_school_total),
      trendText: '',
      trendClass: 'flat',
      icon: 'School',
      color: '#2563eb',
      bg: '#e4f2ff',
    },
    {
      label: '上稿数',
      sortKey: 'published_count',
      detailLabel: '查看分队上稿排行',
      value: formatNumber(data?.approved_article_total),
      ...trendMeta(),
      icon: 'CircleCheck',
      color: '#f39c12',
      bg: '#fff1d9',
    },
    {
      label: '浏览量',
      sortKey: 'view_count',
      detailLabel: '查看分队浏览排行',
      value: formatNumber(data?.view_total),
      ...trendMeta(data?.view_total_change),
      icon: Number(data?.view_total_change || 0) >= 0 ? 'View' : 'Hide',
      color: '#2f93ee',
      bg: '#e4f2ff',
    },
    {
      label: '点赞量',
      sortKey: 'like_count',
      detailLabel: '查看分队点赞排行',
      value: formatNumber(data?.like_total),
      ...trendMeta(),
      icon: 'Pointer',
      color: '#ff3f5f',
      bg: '#ffe4ea',
    },
    {
      label: '评论量',
      sortKey: 'comment_count',
      detailLabel: '查看分队评论排行',
      value: formatNumber(data?.comment_total),
      trendText: '',
      trendClass: 'flat',
      icon: 'Message',
      color: '#059669',
      bg: '#e8f8ef',
    },
    {
      label: '转发量',
      sortKey: 'share_count',
      detailLabel: '查看分队转发排行',
      value: formatNumber(data?.share_total),
      trendText: '',
      trendClass: 'flat',
      icon: 'Share',
      color: '#ea580c',
      bg: '#fff1d9',
    },
  ]
})

const trendItems = computed(() => stats.value?.article_trend || [])
const maxTrendValue = computed(() => Math.max(1, ...trendItems.value.map(item => Number(item.value || 0))))
const yTicks = computed(() => {
  const top = Math.max(5, Math.ceil(maxTrendValue.value / 5) * 5)
  return Array.from({ length: 5 }, (_, index) => {
    const value = Math.round(top - (top / 4) * index)
    return {
      label: value,
      y: 28 + index * 43,
    }
  })
})

const trendPoints = computed(() => {
  const list = trendItems.value
  if (!list.length) return []
  const left = 48
  const right = 598
  const top = 28
  const bottom = 200
  const span = Math.max(list.length - 1, 1)
  return list.map((item, index) => {
    const value = Number(item.value || 0)
    const x = left + ((right - left) * index) / span
    const y = bottom - ((bottom - top) * value) / maxTrendValue.value
    return { ...item, value, x, y }
  })
})

const trendLinePath = computed(() => {
  if (!trendPoints.value.length) return ''
  return trendPoints.value.map((point, index) => `${index === 0 ? 'M' : 'L'}${point.x} ${point.y}`).join(' ')
})

const trendAreaPath = computed(() => {
  if (!trendPoints.value.length) return ''
  const first = trendPoints.value[0]
  const last = trendPoints.value[trendPoints.value.length - 1]
  return `${trendLinePath.value} L${last.x} 200 L${first.x} 200 Z`
})

const maxTrendPoint = computed(() =>
  trendPoints.value.reduce<typeof trendPoints.value[number] | null>((max, point) => {
    if (!max || point.value >= max.value) return point
    return max
  }, null)
)

const visibleTrendLabels = computed(() => {
  const step = Math.max(1, Math.ceil(trendPoints.value.length / 7))
  return trendPoints.value.filter((_, index) => index % step === 0 || index === trendPoints.value.length - 1)
})

const statusStats = computed(() => {
  const colors = ['var(--primary-color)', '#f8a313', '#4aa3f4', '#7e46dd', '#ff6b6b', '#94a3b8']
  const list = stats.value?.status_distribution || []
  const total = list.reduce((sum, item) => sum + Number(item.value || 0), 0)
  return list.map((item, index) => {
    const numericValue = Number(item.value || 0)
    const percentValue = percent(numericValue, total)
    return {
      label: item.label || (item.status == null ? '未知状态' : `状态${item.status}`),
      value: formatNumber(numericValue),
      numericValue,
      percent: `${percentValue}%`,
      percentValue,
      color: colors[index % colors.length],
    }
  })
})

const donutGradient = computed(() => {
  const total = statusStats.value.reduce((sum, item) => sum + item.numericValue, 0)
  if (!total) return 'conic-gradient(#c7cdd4 0deg 360deg)'
  let cursor = 0
  const segments = statusStats.value.map(item => {
    const start = cursor
    const end = cursor + (item.numericValue / total) * 360
    cursor = end
    return `${item.color} ${start}deg ${end}deg`
  })
  return `conic-gradient(${segments.join(', ')})`
})

const interactionBars = computed(() => {
  const data = stats.value
  if (data?.like_total == null || data.comment_total == null || data.share_total == null) return []
  const rows = [
    { label: '点赞', value: Number(data?.like_total || 0), color: 'var(--primary-color)' },
    { label: '评论', value: Number(data?.comment_total || 0), color: '#f39c12' },
    { label: '转发', value: Number(data?.share_total || 0), color: '#3d9dee' },
  ]
  const total = rows.reduce((sum, row) => sum + row.value, 0)
  return rows.map(row => ({
    ...row,
    valueText: formatNumber(row.value),
    percent: percent(row.value, total),
  }))
})

const hotManuscripts = computed(() => (stats.value?.hot_articles || []).slice(0, 5).map(item => ({
  id: item.article_id,
  teamId: item.team_id,
  title: item.title,
  team: item.team_name || '-',
  reads: formatNumber(item.view_count),
  interactions: formatNumber(item.interaction_count),
})))

const maxTeamValue = computed(() => Math.max(1, ...((stats.value?.team_ranking || []).map(item => Number(item.article_count || 0)))))
const teamAxisTicks = computed(() => {
  const top = Math.max(5, Math.ceil(maxTeamValue.value / 5) * 5)
  return Array.from({ length: 6 }, (_, index) => Math.round(top - (top / 5) * index))
})

const teamBars = computed(() => sortDashboardTeams(stats.value?.team_ranking || [], 'article_count', 'desc').slice(0, 6).map(item => {
  const value = Number(item.article_count || 0)
  const regionText = item.region || item.school_name || ''
  return {
    id: item.team_id,
    name: item.team_name || '-',
    title: [item.team_name, item.region, item.school_name].filter(Boolean).join(' / '),
    value,
    meta: `上稿 ${Number(item.published_count || 0)} · 赞 ${Number(item.like_count || 0)} · 评 ${Number(item.comment_count || 0)} · 转 ${Number(item.share_count || 0)}`,
    regionText,
    percent: Math.max(value ? 8 : 0, Math.round((value / maxTeamValue.value) * 100)),
  }
}))

const loadStats = async () => {
  const requestId = ++statsRequestId
  loading.value = true
  loadError.value = false
  try {
    const data = await adminContentApi.dashboard(dateRange.value?.[0] && dateRange.value?.[1]
      ? {
        start_date: dateRange.value[0],
        end_date: dateRange.value[1],
      }
      : { days: Number(timeRange.value) || DEFAULT_DASHBOARD_DAYS })
    if (requestId === statsRequestId) stats.value = data
  } catch {
    if (requestId === statsRequestId) {
      stats.value = null
      loadError.value = true
      toast.error('数据看板加载失败')
    }
  } finally {
    if (requestId === statsRequestId) loading.value = false
  }
}

const handleQuickRangeChange = (value: string | number) => {
  const days = Number(value)
  dateRange.value = createRecentDateRange(Number.isFinite(days) ? days : DEFAULT_DASHBOARD_DAYS)
  void loadStats()
}

const onStartDateChange = (e: Event) => {
  const inputValue = (e.target as HTMLInputElement).value
  const start = inputValue > latestSelectableDate ? latestSelectableDate : inputValue
  const end = !dateRange.value[1] || start > dateRange.value[1] ? start : dateRange.value[1]
  dateRange.value = [start, end]
  handleDateRangeChange()
}

const onEndDateChange = (e: Event) => {
  const inputValue = (e.target as HTMLInputElement).value
  const end = inputValue > latestSelectableDate ? latestSelectableDate : inputValue
  const start = !dateRange.value[0] || end < dateRange.value[0] ? end : dateRange.value[0]
  dateRange.value = [start, end]
  handleDateRangeChange()
}

const handleDateRangeChange = () => {
  if (!dateRange.value?.[0] || !dateRange.value?.[1]) {
    void loadStats()
    return
  }
  timeRange.value = 'custom'
  void loadStats()
}

const openRankingDialog = (mode: 'articles' | 'teams') => {
  if (mode === 'teams') {
    openTeamRanking('article_count')
    return
  }
  rankingDialogMode.value = mode
  rankingDialogOpen.value = true
}

const openTeamRanking = (key: DashboardTeamSortKey) => {
  teamSortKey.value = key
  teamSortOrder.value = key === 'team_name' ? 'asc' : 'desc'
  rankingDialogMode.value = 'teams'
  rankingDialogOpen.value = true
}

const openArticleDetail = (articleId: number) => {
  rankingDialogOpen.value = false
  void router.push({ name: 'AdminAuditDetail', params: { id: articleId } })
}

const openTeamDetail = (teamId: number) => {
  selectedTeamId.value = teamId
  teamDetailOpen.value = true
}

onMounted(loadStats)
</script>

<style scoped lang="scss">
.dashboard-container {
  color: #1f2937;
  padding-bottom: 14px;
  position: relative;

  :deep(.page-header) {
    align-items: flex-end;
    margin-bottom: 28px;
  }

  :deep(.page-header .title) {
    color: #111827;
    font-family: var(--font-sans);
    font-size: 23px;
    font-weight: 700;
    letter-spacing: 0;
  }

  :deep(.page-header .subtitle) {
    margin-top: 8px;
    color: #6b7280;
    font-size: 14px;
  }
}

.loading-mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.6);
  z-index: 10;
  border-radius: inherit;
}

.loading-spinner {
  width: 32px;
  height: 32px;
  animation: spin 1s linear infinite;
  color: var(--primary-color);
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.dashboard-filters {
  display: flex;
  align-items: center;
  gap: 12px;

  .filter-label {
    color: #4b5563;
    font-size: 13px;
  }

  .range-tabs {
    height: 36px;

    :deep([data-reka-tabs-trigger]) {
      height: 36px;
      min-width: 78px;
      padding: 0 18px;
      border: 1px solid #e5e7eb;
      background: #fff;
      color: #374151;
      font-size: 13px;
      line-height: 34px;
      border-radius: 0;
      box-shadow: none;

      &[data-state="active"] {
        color: var(--primary-color);
        background: var(--primary-color-light);
        border-color: var(--primary-color);
        z-index: 1;
        box-shadow: none;
      }

      &:first-child {
        border-radius: 8px 0 0 8px;
      }

      &:last-child {
        border-radius: 0 8px 8px 0;
      }

      & + [data-reka-tabs-trigger] {
        margin-left: -1px;
      }
    }
  }

  .date-sep {
    color: #6b7280;
    font-size: 14px;
  }

  .date-input {
    height: 36px;
    padding: 0 12px;
    border: 1px solid #e5e7eb;
    border-radius: 8px;
    font-size: 13px;
    color: #374151;
    background: #fff;
    outline: none;
    font-family: inherit;

    &:focus {
      border-color: var(--primary-color);
      box-shadow: 0 0 0 1px var(--primary-color);
    }
  }
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 24px;
}

.stat-card,
.panel {
  background: #fff;
  border: 1px solid #edf0f4;
  border-radius: 14px;
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.04);
}

.stat-card {
  min-height: 154px;
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 26px 24px;
  text-align: left;
  font: inherit;
  cursor: pointer;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;

  &:hover {
    border-color: var(--accent);
    box-shadow: 0 10px 26px rgba(15, 23, 42, 0.08);
  }

  &:focus-visible {
    outline: 2px solid var(--accent);
    outline-offset: 3px;
  }

  .stat-detail {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-top: 12px;
    color: var(--accent);
    font-size: 12px;
  }

  .stat-icon {
    width: 62px;
    height: 62px;
    flex: 0 0 auto;
    display: grid;
    place-items: center;
    border-radius: 50%;
    background: var(--accent-bg);
    color: var(--accent);
  }

  .stat-svg-icon {
    width: 27px;
    height: 27px;
  }

  .stat-copy {
    display: flex;
    min-width: 0;
    flex-direction: column;
  }

  .stat-label {
    color: #4b5563;
    font-size: 14px;
    white-space: nowrap;
  }

  .stat-value {
    margin-top: 10px;
    color: #080f1d;
    font-size: 27px;
    font-weight: 800;
    line-height: 1;
    white-space: nowrap;
  }

  .stat-compare {
    margin-top: 18px;
    color: #8a94a3;
    font-size: 13px;
    white-space: nowrap;

    b {
      margin-left: 4px;
      font-weight: 700;
    }

    &.up b {
      color: var(--primary-color);
    }

    &.down b {
      color: #e05252;
    }

    &.flat b {
      color: #8a94a3;
    }
  }
}

.team-details-panel {
  margin-top: 28px;
  min-width: 0;

}

.team-details-hint,
.team-range {
  color: #6b7280;
  font-size: 13px;
  line-height: 1.6;
}

.team-details-hint {
  margin: 6px 0 0;
}

.team-range {
  margin: 12px 0;
}

.team-count {
  margin-left: 10px;
  padding: 3px 9px;
  border-radius: 20px;
  background: var(--primary-color-light);
  color: var(--primary-color);
  font-size: 12px;
  font-weight: 500;
  white-space: nowrap;
}

.team-search input {
  width: 230px;
  max-width: 100%;
  height: 36px;
  padding: 0 12px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fff;
  font-size: 13px;

  &:focus-visible {
    outline: 2px solid var(--primary-color);
    outline-offset: 2px;
  }
}

.team-link {
  color: var(--primary-color);
  cursor: pointer;

  &:hover {
    text-decoration: underline;
  }

  &:focus-visible {
    outline: 2px solid var(--primary-color);
    outline-offset: 2px;
    border-radius: 3px;
  }
}

.load-error {
  display: flex;
  gap: 16px;
  padding: 12px 16px;
  margin-bottom: 16px;
  border-radius: 8px;
  color: #b91c1c;
  background: #fef2f2;
}

.top-chart-grid {
  display: grid;
  grid-template-columns: minmax(440px, 1.28fr) minmax(320px, 0.9fr) minmax(340px, 1fr);
  gap: 24px;
  margin-top: 28px;
}

.bottom-grid {
  display: grid;
  grid-template-columns: minmax(560px, 1.1fr) minmax(440px, 1fr);
  gap: 24px;
  margin-top: 28px;
}

.panel {
  padding: 20px 24px;
  overflow: hidden;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 32px;

  h3 {
    margin: 0;
    color: #101827;
    font-family: var(--font-sans);
    font-size: 17px;
    font-weight: 700;
    letter-spacing: 0;
  }

  .more-button {
    border: 0;
    background: transparent;
    color: var(--primary-color);
    cursor: pointer;
    font-size: 14px;
    font-weight: 700;
    text-decoration: none;

    &:hover {
      text-decoration: underline;
    }

    &:focus-visible {
      border-radius: 4px;
      outline: 2px solid var(--primary-color);
      outline-offset: 3px;
    }
  }

  .mini-select {
    width: 94px;
    height: 32px;

    :deep(button) {
      height: 32px;
      min-height: 32px;
      border-radius: 8px;
      box-shadow: 0 0 0 1px #e5e7eb inset;
      font-size: 13px;
    }
  }
}

.trend-panel {
  min-height: 270px;
}

.line-chart {
  height: 198px;
  margin-top: 4px;
  position: relative;

  svg {
    width: 100%;
    height: 100%;
  }

  .empty-state {
    position: absolute;
    inset: 34px 0 0;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #9ca3af;
    font-size: 14px;
  }

  .grid-lines line {
    stroke: #e9edf2;
    stroke-width: 1;
  }

  .y-labels,
  .x-labels {
    fill: #6b7280;
    font-size: 12px;
  }

  .x-labels text {
    text-anchor: middle;
  }

  .area {
    fill: url(#lineArea);
  }

  .trend-line {
    fill: none;
    stroke: var(--primary-color);
    stroke-linecap: round;
    stroke-linejoin: round;
    stroke-width: 4;
  }

  .points circle {
    fill: #fff;
    stroke: var(--primary-color);
    stroke-width: 4;
  }

  .line-tip rect {
    fill: var(--primary-color);
  }

  .line-tip text {
    fill: #fff;
    font-size: 13px;
    font-weight: 700;
    text-anchor: middle;
  }
}

.status-panel,
.interaction-panel {
  min-height: 270px;
}

.donut-layout {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 28px;
  height: 202px;
}

.donut-ring {
  width: 136px;
  height: 136px;
  flex: 0 0 auto;
  border-radius: 50%;
  position: relative;

  &::after {
    content: "";
    position: absolute;
    inset: 34px;
    border-radius: 50%;
    background: #fff;
  }
}

.legend-list {
  display: grid;
  gap: 17px;
  min-width: 178px;
}

.legend-item {
  display: flex;
  align-items: center;
  color: #172033;
  font-size: 13px;
  white-space: nowrap;

  b {
    margin-left: 6px;
    font-weight: 500;
  }
}

.legend-dot {
  width: 10px;
  height: 10px;
  flex: 0 0 auto;
  margin-right: 12px;
  border-radius: 50%;
}

.interaction-list {
  display: grid;
  gap: 20px;
  padding-top: 29px;
}

.interaction-row {
  display: grid;
  grid-template-columns: 42px minmax(140px, 1fr) 108px;
  align-items: center;
  gap: 12px;
}

.interaction-label {
  color: #374151;
  font-size: 13px;
}

.progress-track {
  height: 9px;
  overflow: hidden;
  border-radius: 999px;
  background: #edf0f4;
}

.progress-fill {
  display: block;
  height: 100%;
  border-radius: inherit;
}

.interaction-value {
  color: #374151;
  font-size: 13px;
  text-align: right;
  white-space: nowrap;
}

.table-panel,
.team-panel {
  min-height: 324px;
  padding-bottom: 18px;
}

.hot-table {
  width: calc(100% + 48px);
  margin: 14px -24px 0;
  border-collapse: collapse;
  color: #374151;
  font-size: 14px;

  thead {
    background: #f5f6f8;
    color: #6b7280;
  }

  th,
  td {
    height: 40px;
    border-bottom: 1px solid #edf0f4;
    text-align: center;
    font-weight: 400;
  }

  th {
    text-align: center;
  }

  th:first-child,
  td:first-child {
    width: 70px;
    padding-left: 28px;
  }

  th:nth-child(2),
  td:nth-child(2) {
    width: 38%;
  }

  th:nth-child(3),
  td:nth-child(3) {
    width: 24%;
  }

  td.top {
    color: #f5a000;
    font-weight: 800;
  }

  .empty-cell {
    padding-left: 0;
    color: #9ca3af;
    text-align: center;
  }

  tbody tr:last-child td {
    border-bottom: none;
  }
}

.bar-title {
  margin-top: 20px;
  color: #8a94a3;
  font-size: 13px;
}

.team-chart {
  display: grid;
  grid-template-columns: 34px 1fr;
  height: 236px;
  margin-top: 2px;
}

.axis-labels {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 10px 0 30px;
  color: #6b7280;
  font-size: 12px;
  text-align: right;
}

.bar-plot {
  position: relative;
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  align-items: end;
  gap: 16px;
  padding: 8px 4px 30px 12px;
}

.bar-grid {
  position: absolute;
  inset: 10px 4px 30px 12px;
  z-index: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;

  span {
    display: block;
    height: 1px;
    background: #e9edf2;
  }
}

.team-bar-item {
  position: relative;
  z-index: 1;
  height: 100%;
  display: grid;
  grid-template-rows: 20px 1fr 22px 34px;
  justify-items: center;
  min-width: 0;
}

.team-value {
  color: #374151;
  font-size: 13px;
}

.team-bar {
  align-self: end;
  width: 18px;
  min-height: 0;
  border-radius: 5px 5px 0 0;
  background: var(--primary-color);
  transition: height 0.25s ease;
}

.team-label {
  align-self: end;
  max-width: 100px;
  color: #4b5563;
  font-size: 11px;
  text-align: center;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.team-meta {
  max-width: 112px;
  color: #8a94a3;
  font-size: 10px;
  line-height: 1.35;
  text-align: center;
}

.dashboard-footer {
  margin-top: 34px;
  color: #a5adb8;
  font-size: 13px;
  text-align: center;
}

.empty-state {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 0;
  color: #9ca3af;
  font-size: 14px;
}

@media (max-width: 1280px) {
  .dashboard-filters {
    flex-wrap: wrap;
    justify-content: flex-end;
  }

  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .top-chart-grid,
  .bottom-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .dashboard-container :deep(.page-header),
  .team-details-header {
    align-items: flex-start;
    flex-direction: column;
    gap: 12px;
  }

  .dashboard-filters {
    justify-content: flex-start;
    gap: 8px;
  }

  .stat-grid {
    grid-template-columns: 1fr;
    gap: 12px;
  }

  .stat-card {
    padding: 20px;
  }

  .panel {
    padding: 16px;
  }

  .team-search,
  .team-search input {
    width: 100%;
  }

  .top-chart-grid,
  .bottom-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .donut-layout {
    flex-wrap: wrap;
    height: auto;
    padding: 20px 0;
  }

  .interaction-row {
    grid-template-columns: 36px minmax(40px, 1fr) 98px;
    gap: 8px;
  }

  .hot-table {
    width: 100%;
    margin: 14px 0 0;
    font-size: 12px;

    th:first-child,
    td:first-child {
      width: 36px;
      padding-left: 0;
    }
  }
}

@media (prefers-reduced-motion: reduce) {
  .stat-card,
  .team-bar {
    transition: none;
  }
}
</style>
