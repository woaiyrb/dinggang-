<template>
  <div class="latest-comments animate-fade-in-up">
    <div class="page-head">
      <div>
        <h2>最新评论</h2>
        <p>查看全站公开评论，并快速跳转到对应稿件详情。</p>
      </div>
      <div class="head-actions">
        <div class="relative w-[320px]">
          <Search class="absolute left-2.5 top-2.5 h-4 w-4 text-muted-foreground" />
          <Input
            v-model="keyword"
            placeholder="搜索评论内容、用户或稿件"
            class="pl-9"
            @keyup.enter="resetPage"
            @keydown.esc="keyword = ''; resetPage()"
          />
        </div>
        <Select v-model="sort" @update:model-value="resetPage">
          <SelectTrigger class="w-[132px]">
            <SelectValue placeholder="排序" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="latest">最新优先</SelectItem>
            <SelectItem value="likes">点赞优先</SelectItem>
          </SelectContent>
        </Select>
        <Button variant="outline" @click="reload">刷新</Button>
      </div>
    </div>

    <div class="summary-row">
      <div class="summary-card">
        <span class="label">评论总数</span>
        <strong>{{ page.total }}</strong>
      </div>
      <div class="summary-card">
        <span class="label">筛选结果</span>
        <strong>{{ page.total }}</strong>
      </div>
      <div class="summary-card">
        <span class="label">有点赞评论</span>
        <strong>{{ likedComments }}</strong>
      </div>
      <div class="summary-card">
        <span class="label">涉及稿件</span>
        <strong>{{ relatedArticleCount }}</strong>
      </div>
    </div>

    <Card class="comments-card p-6">
      <div class="relative min-h-[200px]">
        <div v-if="loading" class="absolute inset-0 z-10 flex items-center justify-center bg-background/50">
          <Loader2 class="h-8 w-8 animate-spin text-muted-foreground" />
        </div>
        <div v-if="comments.length === 0 && !loading" class="flex flex-col items-center justify-center py-10 text-muted-foreground">
          <Inbox class="w-12 h-12 mb-4 opacity-20" />
          <p>暂无最新评论</p>
        </div>
        <div v-else class="comment-list">
          <article
            v-for="item in comments"
            :key="item.id"
            class="comment-item"
            @click="openArticle(item.article_id)"
          >
            <div class="comment-top">
              <div class="comment-meta">
                <span class="author">{{ item.user_name || '匿名用户' }}</span>
                <Badge
                  variant="outline"
                  class="bg-primary/5 text-primary border-primary/20"
                >
                  {{ item.team_name || '未分队' }}
                </Badge>
                <span class="time">{{ formatTime(item.gmt_create) }}</span>
              </div>
              <div class="comment-stats">
                <span class="stat">
                  <ThumbsUp class="w-4 h-4 mr-1" />
                    {{ item.like_count || 0 }}
                  </span>
                  <ArrowRight class="jump-icon w-4 h-4" />
                </div>
              </div>
            <h3 class="article-title">
              <span v-if="item.article_title">{{ item.article_title }}</span>
              <span v-else class="text-red-500 italic">该稿件已删除</span>
            </h3>
              <p class="content">{{ item.content }}</p>
            </article>
        </div>

        <div v-if="page.total > page.page_size" class="pagination-wrap">
          <Pagination v-model:page="page.page_no" :total="page.total" :items-per-page="page.page_size">
            <PaginationContent>
              <PaginationPrevious />
              <template v-for="(p, i) in getPageNumbers()" :key="i">
                <PaginationEllipsis v-if="p === '...'" />
                <PaginationItem v-else :value="Number(p)" :is-active="Number(p) === page.page_no">
                  {{ p }}
                </PaginationItem>
              </template>
              <PaginationNext />
            </PaginationContent>
          </Pagination>
        </div>
      </div>
    </Card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { toast } from '@/lib/toast'
import { ArrowRight, ThumbsUp, Search, Loader2, Inbox } from 'lucide-vue-next'
import { useThemeStore } from '@/store/theme'
import { userContentApi, type LatestCommentInfo, type PageResult } from '@/api/content'

import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import {
  Pagination,
  PaginationContent,
  PaginationEllipsis,
  PaginationItem,
  PaginationNext,
  PaginationPrevious,
} from '@/components/ui/pagination'

const router = useRouter()
const themeStore = useThemeStore()
const { primaryColor } = storeToRefs(themeStore)

const loading = ref(false)
const keyword = ref('')
const sort = ref<string>('latest')
const comments = ref<LatestCommentInfo[]>([])
const page = ref<PageResult<LatestCommentInfo>>({
  items: [],
  page_no: 1,
  page_size: 10,
  total: 0,
})

const likedComments = computed(() => comments.value.filter(item => Number(item.like_count || 0) > 0).length)
const relatedArticleCount = computed(() => new Set(comments.value.map(item => item.article_id)).size)

const formatTime = (value?: string) => {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

const loadComments = async () => {
  loading.value = true
  try {
    const result = await userContentApi.latestComments({
      page_no: page.value.page_no,
      page_size: page.value.page_size,
      keyword: keyword.value.trim() || undefined,
      sort: sort.value,
    })
    comments.value = result.items || []
    page.value.page_no = Number(result.page_no || page.value.page_no)
    page.value.page_size = Number(result.page_size || page.value.page_size)
    page.value.total = Number(result.total || 0)
  } catch (error) {
    comments.value = []
    page.value.total = 0
    toast.error(error instanceof Error ? error.message : '最新评论加载失败')
  } finally {
    loading.value = false
  }
}

const resetPage = () => {
  page.value.page_no = 1
}

const reload = async () => {
  await loadComments()
}

const openArticle = (articleId?: number) => {
  if (!articleId) return
  void router.push(`/web/articles/${articleId}`)
}

function getPageNumbers() {
  const totalPages = Math.max(1, Math.ceil(page.value.total / page.value.page_size))
  const current = page.value.page_no
  const pages: (number | string)[] = []

  if (totalPages <= 7) {
    for (let i = 1; i <= totalPages; i++) pages.push(i)
    return pages
  }

  pages.push(1)
  if (current > 3) pages.push('...')
  const start = Math.max(2, current - 1)
  const end = Math.min(totalPages - 1, current + 1)
  for (let i = start; i <= end; i++) pages.push(i)
  if (current < totalPages - 2) pages.push('...')
  pages.push(totalPages)

  return pages
}

watch([keyword, sort], async () => {
  if (page.value.page_no !== 1) {
    page.value.page_no = 1
    return
  }
  await loadComments()
})

watch([() => page.value.page_no, () => page.value.page_size], async () => {
  await loadComments()
})

onMounted(loadComments)
</script>

<style scoped lang="scss">
.latest-comments {
  color: #111827;

  .page-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 20px;
    margin-bottom: 24px;
    padding: 26px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.14);
    border-radius: 16px;
    background: linear-gradient(135deg, var(--primary-color-light), #fff);

    h2 {
      margin: 0;
      font-size: 28px;
      font-weight: 700;
    }

    p {
      margin: 8px 0 0;
      color: #6b7280;
      font-size: 14px;
    }
  }

  .head-actions {
    display: flex;
    gap: 12px;
    align-items: center;
  }

  .summary-row {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 16px;
    margin-bottom: 22px;
  }

  .summary-card {
    padding: 18px 20px;
    border: 1px solid rgba(var(--primary-color-rgb), 0.12);
    border-radius: 10px;
    background: #fff;

    .label {
      display: block;
      color: #6b7280;
      font-size: 13px;
    }

    strong {
      display: block;
      margin-top: 10px;
      font-size: 28px;
      line-height: 1;
    }
  }

  .comments-card {
    border-radius: 12px;
  }

  .comment-list {
    display: flex;
    flex-direction: column;
    gap: 14px;
  }

  .comment-item {
    padding: 18px 20px;
    border: 1px solid #e5e7eb;
    border-radius: 10px;
    background: #fff;
    cursor: pointer;
    transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;

    &:hover {
      border-color: rgba(var(--primary-color-rgb), 0.38);
      box-shadow: 0 12px 28px rgba(15, 23, 42, 0.08);
      transform: translateY(-1px);
    }
  }

  .comment-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 10px;
  }

  .comment-meta {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
  }

  .author {
    font-weight: 600;
  }

  .time,
  .stat {
    color: #6b7280;
    font-size: 13px;
  }

  .comment-stats {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .jump-icon {
    color: var(--primary-color);
  }

  .stat {
    display: inline-flex;
    align-items: center;
    gap: 6px;
  }

  .article-title {
    margin: 0 0 8px;
    font-size: 16px;
    font-weight: 600;
  }

  .content {
    margin: 0;
    color: #374151;
    line-height: 1.75;
    white-space: pre-wrap;
  }

  .pagination-wrap {
    display: flex;
    justify-content: flex-end;
    margin-top: 22px;
  }
}
</style>
