<template>
  <div class="table-scroll" role="region" aria-label="分队数据明细表，可横向滚动" tabindex="0">
    <table class="ranking-table">
      <caption class="sr-only">
        分队数据明细，共 {{ sortedTeams.length }} 个分队，按{{ dashboardTeamSortLabels[currentSortKey] }}{{ currentSortOrder === 'desc' ? '降序' : '升序' }}排列
      </caption>
      <thead>
        <tr>
          <th scope="col" class="rank-column">排名</th>
          <th scope="col" class="text-left" :aria-sort="ariaSort('team_name')">
            <button type="button" class="sort-button" :class="{ selected: currentSortKey === 'team_name' }" :aria-label="sortActionLabel('team_name')" @click="changeSort('team_name')">
              分队名称
              <component :is="sortIcon('team_name')" class="sort-icon" aria-hidden="true" />
            </button>
          </th>
          <th scope="col">区域 / 学校</th>
          <th v-for="column in metricColumns" :key="column" scope="col" :aria-sort="ariaSort(column)">
            <button type="button" class="sort-button" :class="{ selected: currentSortKey === column }" :aria-label="sortActionLabel(column)" @click="changeSort(column)">
              {{ dashboardTeamSortLabels[column] }}
              <component :is="sortIcon(column)" class="sort-icon" aria-hidden="true" />
            </button>
          </th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="(item, index) in sortedTeams" :key="item.team_id">
          <td><span class="rank-badge" :class="{ top: index < 3 }">{{ index + 1 }}</span></td>
          <th scope="row" class="title-cell">
            <button v-if="item.team_id > 0" type="button" class="team-button" :title="item.team_name" :aria-label="`查看${item.team_name || '分队'}的基本信息`" @click="emit('open-team', item.team_id)">
              {{ item.team_name || '未命名分队' }}
            </button>
            <span v-else>{{ item.team_name || '-' }}</span>
          </th>
          <td class="location-cell" :title="[item.region, item.school_name].filter(Boolean).join(' / ')">{{ [item.region, item.school_name].filter(Boolean).join(' / ') || '-' }}</td>
          <td v-for="column in metricColumns" :key="column" :class="{ 'sorted-value': currentSortKey === column }">{{ formatNumber(item[column]) }}</td>
        </tr>
        <tr v-if="!sortedTeams.length">
          <td colspan="9" class="empty-cell">{{ emptyText || '当前统计范围内暂无分队数据' }}</td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ArrowDown, ArrowUp, ArrowUpDown } from 'lucide-vue-next'
import type { DashboardStats } from '@/api/content'
import {
  dashboardTeamSortLabels,
  sortDashboardTeams,
  type DashboardSortOrder,
  type DashboardTeamSortKey,
} from './dashboardRanking'

const props = defineProps<{
  teamRanking: DashboardStats['team_ranking']
  sortKey?: DashboardTeamSortKey
  sortOrder?: DashboardSortOrder
  emptyText?: string
}>()

const emit = defineEmits<{
  'update:sortKey': [value: DashboardTeamSortKey]
  'update:sortOrder': [value: DashboardSortOrder]
  'open-team': [teamId: number]
}>()

const localSortKey = ref<DashboardTeamSortKey>('article_count')
const localSortOrder = ref<DashboardSortOrder>('desc')
const currentSortKey = computed(() => props.sortKey ?? localSortKey.value)
const currentSortOrder = computed(() => props.sortOrder ?? localSortOrder.value)
const sortedTeams = computed(() => sortDashboardTeams(props.teamRanking, currentSortKey.value, currentSortOrder.value))
const metricColumns = ['article_count', 'published_count', 'view_count', 'like_count', 'comment_count', 'share_count'] as const

const nextSortOrder = (key: DashboardTeamSortKey): DashboardSortOrder => {
  if (currentSortKey.value === key) return currentSortOrder.value === 'desc' ? 'asc' : 'desc'
  return key === 'team_name' ? 'asc' : 'desc'
}

const changeSort = (key: DashboardTeamSortKey) => {
  const order = nextSortOrder(key)
  localSortKey.value = key
  localSortOrder.value = order
  emit('update:sortKey', key)
  emit('update:sortOrder', order)
}

const ariaSort = (key: DashboardTeamSortKey) => (
  currentSortKey.value !== key ? 'none' : currentSortOrder.value === 'desc' ? 'descending' : 'ascending'
)

const sortIcon = (key: DashboardTeamSortKey) => (
  currentSortKey.value !== key ? ArrowUpDown : currentSortOrder.value === 'desc' ? ArrowDown : ArrowUp
)

const sortActionLabel = (key: DashboardTeamSortKey) => `按${dashboardTeamSortLabels[key]}${nextSortOrder(key) === 'desc' ? '降序' : '升序'}排序`
const formatNumber = (value?: number) => {
  const count = Number(value ?? 0)
  return (Number.isFinite(count) ? count : 0).toLocaleString()
}
</script>

<style scoped lang="scss">
.table-scroll {
  max-width: 100%;
  max-height: 430px;
  overflow: auto;

  &:focus-visible {
    border-radius: 4px;
    outline: 2px solid var(--primary-color);
    outline-offset: 2px;
  }
}

.ranking-table {
  width: 100%;
  min-width: 1060px;
  border-collapse: collapse;
  color: #374151;
  font-size: 14px;

  th,
  td {
    height: 54px;
    padding: 0 12px;
    border-bottom: 1px solid #edf0f4;
    text-align: center;
    white-space: nowrap;
  }

  thead th {
    position: sticky;
    top: 0;
    z-index: 1;
    height: 46px;
    background: #f7f8fa;
    color: #6b7280;
    font-weight: 600;
  }

  tbody tr:hover {
    background: #f9fafb;
  }

  .text-left,
  .title-cell {
    text-align: left;
  }

  .title-cell {
    color: #111827;
    font-weight: 600;
  }

  .location-cell {
    max-width: 240px;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}

.rank-column {
  width: 64px;
}

.rank-badge {
  display: inline-grid;
  min-width: 28px;
  height: 28px;
  place-items: center;
  border-radius: 999px;
  color: #6b7280;

  &.top {
    background: #fff4d6;
    color: #f59e0b;
    font-weight: 800;
  }
}

.sort-button {
  display: inline-flex;
  min-height: 44px;
  align-items: center;
  gap: 4px;

  &.selected,
  &:hover {
    color: var(--primary-color);
  }
}

.sort-icon {
  width: 14px;
  height: 14px;
  flex-shrink: 0;
}

.team-button {
  display: inline-block;
  max-width: 240px;
  overflow: hidden;
  color: var(--primary-color);
  text-align: left;
  text-overflow: ellipsis;
  vertical-align: middle;

  &:hover {
    text-decoration: underline;
  }
}

.sort-button,
.team-button {
  &:focus-visible {
    border-radius: 4px;
    outline: 2px solid var(--primary-color);
    outline-offset: 2px;
  }
}

.sorted-value {
  color: #111827;
  font-weight: 700;
}

.empty-cell {
  height: 120px !important;
  color: #9ca3af;
  text-align: center !important;
}
</style>
