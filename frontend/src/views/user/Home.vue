<template>
  <div class="user-home animate-fade-in-up">
    <div class="home-banner animate-fade-in-up" style="animation-delay: 0.1s">
      <div
        class="banner-track"
        :style="{ transform: `translateX(-${currentSlide * 100}%)` }"
      >
        <div
          v-for="slide in bannerSlides"
          :key="slide.key"
          class="banner-slide"
          :style="{ backgroundImage: bannerBackground(slide.imageUrl) }"
        >
          <div class="banner-content">
            <h1 v-if="slide.isDefault">
              <span class="highlight-text" :style="{ color: primaryColor }">实习支教</span>
            </h1>
            <h1 v-else-if="slide.title">{{ slide.title }}</h1>
            <p v-if="slide.subtitle">{{ slide.subtitle }}</p>
          </div>
        </div>
      </div>
      <div class="banner-indicators">
        <button
          v-for="(slide, index) in bannerSlides"
          :key="slide.key"
          class="banner-dot"
          :class="{ active: currentSlide === index }"
          @click="goToSlide(index)"
        />
      </div>
    </div>

    <div class="quick-stats animate-fade-in-up" style="animation-delay: 0.3s">
      <div class="stat-item" v-for="s in homeStats" :key="s.label">
        <div class="icon-wrap" :style="{ color: primaryColor, background: 'var(--primary-color-light)' }">
          <component :is="resolveIcon(s.icon)" class="stat-icon" />
        </div>
        <div class="details">
          <div class="val">{{ s.value }}</div>
          <div class="label">{{ s.label }}</div>
          <div class="trend">较上月 <span>↑ {{ s.trend }}</span></div>
        </div>
      </div>
    </div>

    <section v-if="canSubmitMaterials" class="personal-submissions">
      <div><h2>我的稿件</h2><p>只统计当前账号的稿件，包含全部日期；与下方分队汇总分开。</p></div>
      <div class="personal-links">
        <router-link to="/web/submit">我的全部投稿 <strong>{{ personalCounts?.all ?? '—' }}</strong></router-link>
        <router-link to="/web/submit?tab=drafts">我的草稿 <strong>{{ personalCounts?.drafts ?? '—' }}</strong></router-link>
      </div>
      <button v-if="personalError" @click="loadPersonalCounts">个人统计加载失败，点击重试</button>
    </section>
    <PracticeMaterialEntrances v-if="canSubmitMaterials" />

    <section class="team-data-section animate-fade-in-up" style="animation-delay: 0.35s">
      <div class="section-header">
        <div class="title-wrap">
          <span class="line" :style="{ backgroundColor: primaryColor }"></span>
          <h3>分队投稿汇总</h3>
        </div>
        <div class="team-data-actions">
          <span class="sorting-label">排序方式：</span>
          <button
            type="button"
            :class="{ 'sort-btn': true, active: activeSortKey === 'article_count' }"
            @click="selectSortKey('article_count')"
          >
            按投稿数排序
            <span class="sort-arrow" :class="{ desc: sortDirection === 'desc' }">↓</span>
          </button>
          <button
            type="button"
            :class="{ 'sort-btn': true, active: activeSortKey === 'approved_count' }"
            @click="selectSortKey('approved_count')"
          >
            按中稿数排序
            <span class="sort-arrow" :class="{ desc: sortDirection === 'desc' }">↓</span>
          </button>
          <div v-if="sortedTeamRankings.length > TEAM_RANK_PAGE_SIZE" class="team-data-pager">
            <button type="button" :disabled="teamRankPage <= 1" @click="changeTeamRankPage(-1)">‹</button>
            <span>{{ teamRankPage }} / {{ totalTeamRankPages }}</span>
            <button type="button" :disabled="teamRankPage >= totalTeamRankPages" @click="changeTeamRankPage(1)">›</button>
          </div>
          <div class="period-tabs">
            <button
              v-for="option in periodOptions"
              :key="option.value"
              type="button"
              :class="{ active: activePeriod === option.value }"
              @click="selectPeriod(option.value)"
            >
              {{ option.label }}
            </button>
          </div>
        </div>
      </div>
      <p class="mb-4 text-sm text-slate-500">按所选周期汇总分队成员投稿，不代表个人草稿数。点击分队名称查看分队主页。</p>
      <div v-if="sortedTeamRankings.length" class="team-data-grid">
        <article
          v-for="team in pagedTeamRankings"
          :key="team.id || team.name"
          class="team-data-card"
        >
          <span class="rank-badge" :class="'rank-' + getRankTier(team.rank)">{{ team.rank }}</span>
          <div class="team-card-main">
            <div class="team-avatar">
              <img v-if="team.avatarUrl" :src="team.avatarUrl" alt="分队头像" class="team-avatar-img" />
              <span v-else class="team-avatar-fallback" :style="{ backgroundColor: primaryColor }">
                {{ team.name.slice(0, 1) }}
              </span>
            </div>
            <div class="team-card-title">
              <router-link v-if="team.id" :to="`/web/teams/${team.id}`" class="font-semibold underline underline-offset-4">{{ team.name }}</router-link><strong v-else>{{ team.name }}</strong>
              <span>实习区县：{{ team.region }}</span>
            </div>
          </div>
          <div class="team-card-metrics">
            <div class="metric-item metric-submit">
              <Send class="w-[22px] h-[22px] metric-icon" />
              <span><b>{{ team.articleCount }}</b></span>
              <span class="metric-label">分队投稿数</span>
            </div>
            <div class="metric-item metric-approve">
              <FileText class="w-[22px] h-[22px] metric-icon" />
              <span><b>{{ team.approvedCount }}</b></span>
              <span class="metric-label">中稿数</span>
            </div>
            <div class="metric-item metric-like">
              <ThumbsUp class="w-[22px] h-[22px] metric-icon" />
              <span><b>{{ team.likeCount }}</b></span>
              <span class="metric-label">点赞量</span>
            </div>
            <div class="metric-item metric-comment">
              <MessageCircle class="w-[22px] h-[22px] metric-icon" />
              <span><b>{{ team.commentCount }}</b></span>
              <span class="metric-label">评论量</span>
            </div>
            <div class="metric-item metric-share">
              <Share2 class="w-[22px] h-[22px] metric-icon" />
              <span><b>{{ team.shareCount }}</b></span>
              <span class="metric-label">转发量</span>
            </div>
          </div>
        </article>
      </div>
      <div v-else-if="!loading" class="team-data-empty">
        <Inbox class="w-10 h-10 mb-3 opacity-50" />
        <p>暂无分队统计数据</p>
      </div>
    </section>

  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, markRaw, type Component } from 'vue'
import { storeToRefs } from 'pinia'
import { useThemeStore } from '@/store/theme'
import { useUserStore } from '@/store/user'
import PracticeMaterialEntrances from '@/components/PracticeMaterialEntrances.vue'
import { userContentApi, type HomeStatInfo, type HomeTeamRankInfo, type HomeCarouselSlideInfo } from '@/api/content'
import { User, FileText, GraduationCap, Inbox, Loader2, Send, ThumbsUp, MessageCircle, Share2 } from 'lucide-vue-next'

type BannerSlide = {
  key: string
  title: string
  subtitle: string
  imageUrl: string
  isDefault?: boolean
}

type TeamRankRow = {
  id?: number
  rank: number
  name: string
  region: string
  avatarUrl?: string | null
  articleCount: number
  approvedCount: number
  likeCount: number
  commentCount: number
  shareCount: number
  rawArticleCount: number
  rawApprovedCount: number
}

type SortKey = 'article_count' | 'approved_count'

const materialUserStore = useUserStore()
const canSubmitMaterials = computed(() => ['STUDENT', 'INTERN', 'STUDENT_CAPTAIN', 'TEACHER', 'INSTRUCTOR'].includes(materialUserStore.roleCode))

const personalCounts = ref<{ all: number; drafts: number } | null>(null)
const personalError = ref(false)
const loadPersonalCounts = async () => {
  personalError.value = false
  try {
    const [all, drafts] = await Promise.all([
      userContentApi.mine({ page_no: 1, page_size: 1 }),
      userContentApi.mine({ page_no: 1, page_size: 1, status: 0 }),
    ])
    personalCounts.value = { all: all.total, drafts: drafts.total }
  } catch { personalCounts.value = null; personalError.value = true }
}

const iconMap: Record<string, Component> = {
  UserFilled: markRaw(User),
  Document: markRaw(FileText),
  School: markRaw(GraduationCap),
}

const resolveIcon = (name: string): Component => iconMap[name] ?? markRaw(FileText)

const themeStore = useThemeStore()
const { primaryColor } = storeToRefs(themeStore)

const loading = ref(false)
const activePeriod = ref<'week' | 'month' | 'semester'>('month')
const activeSortKey = ref<SortKey>('article_count')
const sortDirection = ref<'asc' | 'desc'>('desc')
const TEAM_RANK_PAGE_SIZE = 8
const teamRankPage = ref(1)
const homeStats = ref<HomeStatInfo[]>([
  { label: '实习团队数', value: '0 支', trend: 0, icon: 'UserFilled', color: 'var(--primary-color)', bg: 'var(--primary-color-light)' },
  { label: '累计投稿数', value: '0 篇', trend: 0, icon: 'Document', color: '#f39c12', bg: '#fef5e7' },
  { label: '覆盖学校数', value: '0 所', trend: 0, icon: 'School', color: '#3498db', bg: '#ebf5fb' },
])
const teamRankings = ref<TeamRankRow[]>([])
const carouselSlides = ref<HomeCarouselSlideInfo[]>([])

const currentSlide = ref(0)

const defaultBannerImage = 'https://images.unsplash.com/photo-1523240795612-9a054b0db644?q=80&w=2000&auto=format&fit=crop'

const bannerBackground = (imageUrl: string) =>
  `linear-gradient(rgba(18, 30, 26, 0.38), rgba(18, 30, 26, 0.38)), url('${imageUrl}')`

const bannerSlides = computed<BannerSlide[]>(() => {
  const slides = carouselSlides.value
    .filter(slide => slide.enabled !== false && (slide.image_url || slide.imageUrl))
    .map((slide, index) => ({
      key: `carousel-${index}-${slide.sort_no || index}`,
      title: slide.title || '',
      subtitle: slide.subtitle || '',
      imageUrl: slide.image_url || slide.imageUrl || defaultBannerImage,
    }))
  
  if (slides.length > 0) {
    return slides
  }
  
  return [{
    key: 'default',
    title: '实习支教',
    subtitle: '青春不负，教育有为 · 集教学钻研、成长记录、行思分享、经典共享于一体的实习支教宣传平台',
    imageUrl: defaultBannerImage,
    isDefault: true,
  }]
})

const goToSlide = (index: number) => {
  currentSlide.value = index
}

const periodOptions = [
  { label: '周', value: 'week' },
  { label: '月', value: 'month' },
  { label: '学期', value: 'semester' },
] as const

const dashboardStatLabels = new Set(['实习团队数', '累计投稿数', '覆盖学校数', '实习团队', '累计投稿', '覆盖学校'])

const normalizeDashboardStat = (stat: HomeStatInfo): HomeStatInfo => {
  const labelMap: Record<string, string> = {
    实习团队: '实习团队数',
    累计投稿: '累计投稿数',
    覆盖学校: '覆盖学校数',
  }
  return {
    ...stat,
    label: labelMap[stat.label] || stat.label,
  }
}

const toTeamRank = (team: HomeTeamRankInfo, index: number): TeamRankRow => {
  const articleCount = Number(team.article_count ?? team.articleCount ?? 0)
  const approvedCount = Number(team.approved_count ?? team.approvedCount ?? 0)
  return {
    id: team.team_id ?? team.teamId,
    rank: index + 1,
    name: team.team_name || team.teamName || '未命名分队',
    region: team.region || team.school_name || team.schoolName || '未设置地区',
    avatarUrl: (team as any).avatar_url || (team as any).avatarUrl || (team as any).cover_url || (team as any).banner_url || null,
    articleCount,
    approvedCount,
    likeCount: Number(team.like_count ?? team.likeCount ?? 0),
    commentCount: Number(team.comment_count ?? team.commentCount ?? 0),
    shareCount: Number(team.share_count ?? team.shareCount ?? 0),
    rawArticleCount: articleCount,
    rawApprovedCount: approvedCount,
  }
}

const sortKeyToRaw: Record<SortKey, keyof TeamRankRow> = {
  article_count: 'rawArticleCount',
  approved_count: 'rawApprovedCount',
}

const sortedTeamRankings = computed<TeamRankRow[]>(() => {
  const list = [...teamRankings.value]
  const key = sortKeyToRaw[activeSortKey.value]
  const dir = sortDirection.value === 'desc' ? -1 : 1
  list.sort((a, b) => {
    const diff = ((a[key] as number) || 0) - ((b[key] as number) || 0)
    if (diff !== 0) return diff * dir
    return (a.name || '').localeCompare(b.name || '')
  })
  return list.map((item, index) => ({ ...item, rank: index + 1 }))
})

const totalTeamRankPages = computed(() => Math.max(1, Math.ceil(sortedTeamRankings.value.length / TEAM_RANK_PAGE_SIZE)))

const pagedTeamRankings = computed(() => {
  const start = (teamRankPage.value - 1) * TEAM_RANK_PAGE_SIZE
  return sortedTeamRankings.value.slice(start, start + TEAM_RANK_PAGE_SIZE)
})

const getRankTier = (rank: number) => {
  if (rank <= 3) return 'top'
  if (rank <= 8) return 'mid'
  return 'low'
}

const changeTeamRankPage = (step: number) => {
  const nextPage = teamRankPage.value + step
  if (nextPage < 1 || nextPage > totalTeamRankPages.value) return
  teamRankPage.value = nextPage
}

const selectSortKey = (key: SortKey) => {
  if (activeSortKey.value === key) {
    sortDirection.value = sortDirection.value === 'desc' ? 'asc' : 'desc'
  } else {
    activeSortKey.value = key
    sortDirection.value = 'desc'
  }
  teamRankPage.value = 1
}

const loadHome = async () => {
  loading.value = true
  try {
    const result = await userContentApi.home({ period: activePeriod.value })
    const stats = (result.stats || [])
      .filter((item) => dashboardStatLabels.has(item.label))
      .map(normalizeDashboardStat)
    homeStats.value = stats.length ? stats : homeStats.value
    teamRankings.value = (result.team_ranking || result.teamRanking || []).map(toTeamRank)
    
    const slides = (result.carousel_slides || result.carouselSlides || [])
      .sort((a, b) => Number(a.sort_no || a.sortNo || 0) - Number(b.sort_no || b.sortNo || 0))
    carouselSlides.value = slides
    
    teamRankPage.value = 1
  } finally {
    loading.value = false
  }
}

const selectPeriod = (period: typeof periodOptions[number]['value']) => {
  if (activePeriod.value === period) return
  activePeriod.value = period
  void loadHome()
}

onMounted(() => {
  if (canSubmitMaterials.value) void loadPersonalCounts()
  void loadHome()
})
</script>

<style scoped lang="scss">
.user-home {
  .home-banner {
    height: 420px;
    border-radius: 24px;
    position: relative;
    color: #fff;
    box-shadow: 0 20px 40px rgba(0, 0, 0, 0.1);
    overflow: hidden;

    .banner-track {
      display: flex;
      height: 100%;
      transition: transform 0.5s ease-in-out;
    }

    .banner-slide {
      min-width: 100%;
      height: 100%;
      background-size: cover;
      background-position: center;
      display: flex;
      align-items: center;
      padding: 0 80px;
    }

    .banner-content {
      max-width: 780px;

      h1 {
        font-size: 52px;
        margin: 0 0 15px;
        font-weight: 800;

        .highlight-text {
          position: relative;
          z-index: 1;
          text-shadow: 0 0 20px rgba(255, 255, 255, 0.4);

          &::after {
            content: '';
            position: absolute;
            bottom: 8px;
            left: 0;
            width: 100%;
            height: 12px;
            background: rgba(255, 255, 255, 0.3);
            z-index: -1;
            border-radius: 4px;
          }
        }
      }

      p {
        font-size: 20px;
        opacity: 0.9;
        margin-bottom: 40px;
      }

      .banner-btns {
        display: flex;
        gap: 20px;
      }
    }

    .banner-indicators {
      position: absolute;
      bottom: 42px;
      left: 50%;
      display: flex;
      gap: 10px;
      transform: translateX(-50%);
    }

    .banner-dot {
      width: 30px;
      height: 6px;
      border-radius: 3px;
      background: rgba(255, 255, 255, 0.74);
      border: none;
      cursor: pointer;
      transition: all 0.3s ease;

      &.active {
        width: 50px;
        background: var(--primary-color);
      }
    }
  }

  .quick-stats {
    display: flex;
    justify-content: space-between;
    background: var(--primary-surface-bg);
    border: 1px solid rgba(var(--primary-color-rgb), 0.12);
    margin-top: -40px;
    position: relative;
    z-index: 10;
    margin-left: 60px;
    margin-right: 60px;
    border-radius: 20px;
    padding: 30px;
    box-shadow: 0 15px 35px rgba(0, 0, 0, 0.05);

    .stat-item {
      flex: 1;
      display: flex;
      align-items: center;
      gap: 15px;
      justify-content: center;
      position: relative;

      &:not(:last-child)::after {
          content: '';
          position: absolute;
          right: 0;
          top: 50%;
          transform: translateY(-50%);
          width: 3px;
          height: 100%;
          background: rgba(var(--primary-color-rgb), 0.5);
          border-radius: 50%;
      }

      .icon-wrap {
        width: 72px;
        height: 72px;
        border-radius: 18px;
        display: flex;
        align-items: center;
        justify-content: center;

        .stat-icon {
          width: 36px;
          height: 36px;
        }
      }

      .details {
        .val {
          font-size: 20px;
          font-weight: bold;
          color: #303133;
        }

        .label {
          font-size: 13px;
          color: #909399;
          margin: 2px 0;
        }

        .trend {
          font-size: 11px;
          color: #909399;

          span {
            color: var(--primary-color);
            font-weight: bold;
          }
        }
      }
    }
  }

  .team-data-section {
    margin-top: 28px;
    padding: 24px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.12);
    border-radius: 18px;
    background: var(--primary-surface-bg);
    box-shadow: 0 16px 36px rgba(15, 23, 42, 0.05);
  }

  .team-data-actions {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .sorting-label {
    font-size: 13px;
    color: #64748b;
    font-weight: 600;
  }

  .sort-btn {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    height: 32px;
    padding: 0 14px;
    border: 1px solid #e2e8f0;
    border-radius: 999px;
    background: #fff;
    color: #64748b;
    font-size: 13px;
    font-weight: 600;
    transition: all 0.2s ease;

    &:hover {
      border-color: rgba(var(--primary-color-rgb), 0.4);
      color: var(--primary-color);
    }

    &.active {
      background: rgba(var(--primary-color-rgb), 0.08);
      border-color: rgba(var(--primary-color-rgb), 0.35);
      color: var(--primary-color);
    }

    .sort-arrow {
      font-size: 12px;
      transform: rotate(180deg);
      &.desc {
        transform: rotate(0deg);
      }
    }
  }

  .team-data-pager {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 4px 10px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.14);
    border-radius: 999px;
    background: #fff;

    span {
      min-width: 52px;
      text-align: center;
      color: #64748b;
      font-size: 12px;
      font-weight: 700;
    }

    button {
      display: grid;
      width: 28px;
      height: 28px;
      place-items: center;
      border: 0;
      border-radius: 999px;
      background: rgba(var(--primary-color-rgb), 0.08);
      color: var(--primary-color);
      font-size: 18px;
      line-height: 1;
      cursor: pointer;
      transition: all 0.2s ease;

      &:hover:not(:disabled) {
        background: rgba(var(--primary-color-rgb), 0.16);
      }

      &:disabled {
        opacity: 0.45;
        cursor: not-allowed;
      }
    }
  }

  .period-tabs {
    display: inline-flex;
    gap: 6px;
    padding: 4px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.14);
    border-radius: 999px;
    background: #fff;

    button {
      min-width: 54px;
      height: 30px;
      border: 0;
      border-radius: 999px;
      background: transparent;
      color: #64748b;
      font-size: 13px;
      font-weight: 700;
      cursor: pointer;
      transition: all 0.2s ease;

      &.active {
        background: var(--primary-color);
        color: #fff;
        box-shadow: 0 8px 18px rgba(var(--primary-color-rgb), 0.2);
      }
    }
  }

  .team-data-content {
    min-height: 410px;
  }

  .team-data-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 16px;
    margin-top: 20px;
    width: 100%;
  }

  .team-data-card {
    position: relative;
    display: flex;
    flex-direction: column;
    gap: 20px;
    min-width: 0;
    aspect-ratio: 1.618 / 1;
    padding: 24px 28px;
    border: 2px solid #bfdbfe;
    border-radius: 16px;
    background: #fff;
    transition: all 0.2s ease;

    &:hover {
      border-color: #93c5fd;
      transform: translateY(-2px);
      box-shadow: 0 12px 28px rgba(15, 23, 42, 0.08);
    }
  }

  .rank-badge {
    position: absolute;
    top: -10px;
    left: -10px;
    display: grid;
    place-items: center;
    min-width: 34px;
    height: 34px;
    padding: 0 10px;
    border-radius: 12px;
    font-size: 14px;
    font-weight: 800;
    color: #fff;
    background: #2563eb;
    box-shadow: 0 6px 14px rgba(37, 99, 235, 0.3);
    letter-spacing: 0;

    &.rank-top {
      background: linear-gradient(135deg, #f97316, #ef4444);
      box-shadow: 0 6px 14px rgba(239, 68, 68, 0.32);
    }

    &.rank-mid {
      background: linear-gradient(135deg, #22c55e, #16a34a);
      box-shadow: 0 6px 14px rgba(22, 163, 74, 0.28);
    }

    &.rank-low {
      background: linear-gradient(135deg, #64748b, #475569);
      box-shadow: 0 6px 14px rgba(71, 85, 105, 0.25);
    }
  }

  .team-card-main {
    display: flex;
    align-items: center;
    gap: 14px;
    min-width: 0;
    padding-bottom: 16px;
    border-bottom: 1px solid rgba(var(--primary-color-rgb), 0.08);
  }

  .team-avatar {
    flex: 0 0 auto;
    width: 52px;
    height: 52px;
    border-radius: 50%;
    overflow: hidden;
    background: rgba(var(--primary-color-rgb), 0.08);
    display: flex;
    align-items: center;
    justify-content: center;
    border: 2px solid rgba(var(--primary-color-rgb), 0.15);
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  }

  .team-avatar-img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .team-avatar-fallback {
    width: 100%;
    height: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    border-radius: 50%;
    font-size: 22px;
    font-weight: 700;
  }

  .team-card-title {
    min-width: 0;
    flex: 1;

    strong {
      display: block;
      overflow: hidden;
      color: #1f2937;
      font-size: 17px;
      font-weight: 700;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    span {
      display: block;
      overflow: hidden;
      margin-top: 4px;
      color: #64748b;
      font-size: 12px;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .team-card-metrics {
    flex: 1;
    display: grid;
    grid-template-columns: repeat(5, minmax(0, 1fr));
    gap: 10px;
  }

  .metric-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    aspect-ratio: 1 / 1;
    padding: 8px 6px;
    border-radius: 12px;

    .metric-icon {
      width: 22px !important;
      height: 22px !important;
      margin-bottom: 6px;
      flex-shrink: 0;
    }

    span:first-of-type {
      color: #111827;
      font-size: 18px;
      font-weight: 800;
      line-height: 1.1;
      flex-shrink: 0;
    }

    .metric-label {
      color: #64748b;
      font-size: 11px;
      margin-top: 4px;
      flex-shrink: 0;
    }

    &.metric-submit {
      background: rgba(37, 99, 235, 0.08);
      .metric-icon { color: #2563eb; }
    }

    &.metric-approve {
      background: rgba(22, 163, 74, 0.08);
      .metric-icon { color: #16a34a; }
    }

    &.metric-like {
      background: rgba(236, 72, 153, 0.08);
      .metric-icon { color: #ec4899; }
    }

    &.metric-comment {
      background: rgba(245, 158, 11, 0.08);
      .metric-icon { color: #f59e0b; }
    }

    &.metric-share {
      background: rgba(139, 92, 246, 0.08);
      .metric-icon { color: #8b5cf6; }
    }
  }

  .team-data-empty {
    display: flex;
    min-height: 150px;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    color: #909399;
  }

  .section-header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .title-wrap {
      display: flex;
      align-items: center;
      gap: 12px;

          .line {
            width: 6px;
            height: 22px;
            border-radius: 3px;
            box-shadow: 0 0 8px rgba(var(--primary-color-rgb), 0.5);
          }

      h3 {
        margin: 0;
        font-size: 18px;
        color: #303133;
      }
    }
  }

}
.personal-submissions { margin: 24px 0; padding: 24px; background: #fff; border: 1px solid #d8e3ec; border-radius: 16px; }
.personal-submissions h2 { font-size: 20px; font-weight: 700; color: #243b53; }
.personal-submissions p { margin: 8px 0 16px; color: #64748b; font-size: 14px; }
.personal-links { display: flex; flex-wrap: wrap; gap: 16px; }
.personal-links a { display: flex; gap: 24px; align-items: center; padding: 16px 24px; border-radius: 8px; background: #edf3f8; color: #315b7a; }
.personal-links strong { font-size: 24px; }
.user-home .team-data-card .metric-icon { color: #315b7a; }
@media (max-width: 1200px) {
  .user-home .team-data-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 760px) {
  .user-home .home-banner { height: 260px; }
  .user-home .home-banner .banner-slide { padding: 24px; }
  .user-home .home-banner .banner-content h1 { font-size: 34px; }
  .user-home .home-banner .banner-content p { font-size: 15px; line-height: 1.7; margin-bottom: 20px; }
  .user-home .quick-stats { margin: 16px 0 0; padding: 16px 8px; display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); }
  .user-home .quick-stats .stat-item { min-width: 0; flex-direction: column; gap: 8px; text-align: center; }
  .user-home .quick-stats .stat-item .icon-wrap { width: 44px; height: 44px; border-radius: 12px; }
  .user-home .quick-stats .stat-item .icon-wrap .stat-icon { width: 24px; height: 24px; }
  .user-home .quick-stats .stat-item .details .val { font-size: 17px; }
  .user-home .quick-stats .stat-item::after { display: none; }
  .user-home .team-data-grid { grid-template-columns: minmax(0, 1fr); }
  .user-home .team-data-section { padding: 16px; }
  .user-home .section-header { flex-wrap: wrap; gap: 16px; }
  .user-home .team-data-actions { flex-wrap: wrap; }
  .personal-submissions { padding: 20px; }
}
</style>
