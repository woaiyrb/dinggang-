<template>
  <Dialog :open="open" @update:open="emit('update:open', $event)">
    <DialogScrollContent class="max-w-[1200px] p-0">
      <DialogHeader class="border-b px-6 py-5">
        <DialogTitle>{{ title }}</DialogTitle>
        <DialogDescription>{{ rangeLabel }}，{{ description }}</DialogDescription>
      </DialogHeader>

      <div class="max-h-[68vh] overflow-auto px-6 pb-6">
        <table v-if="mode === 'articles'" class="ranking-table">
          <caption class="sr-only">当前统计范围内的热门稿件排行</caption>
          <thead>
            <tr>
              <th scope="col" class="rank-column">排名</th>
              <th scope="col" class="text-left">稿件标题</th>
              <th scope="col">所属分队</th>
              <th scope="col">阅读量</th>
              <th scope="col">互动量</th>
              <th scope="col" class="action-column">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(item, index) in hotArticles" :key="item.article_id">
              <td>
                <span class="rank-badge" :class="{ top: index < 3 }">{{ index + 1 }}</span>
              </td>
              <td class="title-cell" :title="item.title">{{ item.title }}</td>
              <td>
                <button v-if="item.team_id && item.team_id > 0" type="button" class="detail-button" :aria-label="`查看${item.team_name || '分队'}的基本信息`" @click="emit('open-team', item.team_id)">
                  {{ item.team_name || '查看分队' }}
                </button>
                <span v-else>{{ item.team_name || '-' }}</span>
              </td>
              <td>{{ formatNumber(item.view_count) }}</td>
              <td>{{ formatNumber(item.interaction_count) }}</td>
              <td>
                <button type="button" class="detail-button" @click="emit('open-article', item.article_id)">
                  查看详情
                </button>
              </td>
            </tr>
            <tr v-if="!hotArticles.length">
              <td colspan="6" class="empty-cell">当前统计范围内暂无热门稿件</td>
            </tr>
          </tbody>
        </table>

        <DashboardTeamRankingTable
          v-else
          :team-ranking="teamRanking"
          :sort-key="currentSortKey"
          :sort-order="currentSortOrder"
          @update:sort-key="updateSortKey"
          @update:sort-order="updateSortOrder"
          @open-team="emit('open-team', $event)"
        />
      </div>
    </DialogScrollContent>
  </Dialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import type { DashboardStats } from '@/api/content'
import DashboardTeamRankingTable from './DashboardTeamRankingTable.vue'
import { dashboardTeamSortLabels, type DashboardSortOrder, type DashboardTeamSortKey } from './dashboardRanking'
import {
  Dialog,
  DialogDescription,
  DialogHeader,
  DialogScrollContent,
  DialogTitle,
} from '@/components/ui/dialog'

type RankingMode = 'articles' | 'teams'

const props = defineProps<{
  open: boolean
  mode: RankingMode
  rangeLabel: string
  hotArticles: DashboardStats['hot_articles']
  teamRanking: DashboardStats['team_ranking']
  sortKey?: DashboardTeamSortKey
  sortOrder?: DashboardSortOrder
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  'open-article': [articleId: number]
  'open-team': [teamId: number]
  'update:sortKey': [value: DashboardTeamSortKey]
  'update:sortOrder': [value: DashboardSortOrder]
}>()

const localSortKey = ref<DashboardTeamSortKey>('article_count')
const localSortOrder = ref<DashboardSortOrder>('desc')
const currentSortKey = computed(() => props.sortKey ?? localSortKey.value)
const currentSortOrder = computed(() => props.sortOrder ?? localSortOrder.value)

const updateSortKey = (key: DashboardTeamSortKey) => {
  localSortKey.value = key
  emit('update:sortKey', key)
}

const updateSortOrder = (order: DashboardSortOrder) => {
  localSortOrder.value = order
  emit('update:sortOrder', order)
}

const title = computed(() => (props.mode === 'articles' ? '热门稿件排行' : '分队数据明细'))
const description = computed(() => (
  props.mode === 'articles'
    ? '按阅读量、互动量综合排序'
    : `按${dashboardTeamSortLabels[currentSortKey.value]}${currentSortOrder.value === 'desc' ? '降序' : '升序'}排列，共 ${props.teamRanking.length} 个分队；点击分队名称查看基本信息，上稿数为已发布稿件数`
))

const formatNumber = (value?: number) => Number(value || 0).toLocaleString()
</script>

<style scoped lang="scss">
.ranking-table {
  width: 100%;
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

  th {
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
    max-width: 280px;
    overflow: hidden;
    color: #111827;
    font-weight: 600;
    text-overflow: ellipsis;
  }
}

.rank-column {
  width: 72px;
}

.action-column {
  width: 92px;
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

.detail-button {
  color: var(--primary-color);
  font-size: 13px;
  font-weight: 700;

  &:hover {
    text-decoration: underline;
  }

  &:focus-visible {
    border-radius: 4px;
    outline: 2px solid var(--primary-color);
    outline-offset: 2px;
  }
}

.empty-cell {
  height: 120px !important;
  color: #9ca3af;
  text-align: center !important;
}
</style>
