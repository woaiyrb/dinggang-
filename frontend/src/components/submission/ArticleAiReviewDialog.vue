<template>
  <Dialog :open="open" @update:open="emit('update:open', $event)">
    <DialogScrollContent class="w-[calc(100%_-_2rem)] max-w-2xl">
      <DialogHeader>
        <DialogTitle>个人投稿 / AI 初审</DialogTitle>
        <DialogDescription>提交稿件后自动检测，通过后进入分队宣传员审核。</DialogDescription>
      </DialogHeader>
      <div class="max-h-[65vh] space-y-4 overflow-auto">
        <p v-if="loading" class="py-10 text-center text-muted-foreground" role="status">正在读取初审进度...</p>
        <div v-else-if="errorMessage" class="space-y-3 py-6" role="alert"><p>{{ errorMessage }}</p><Button variant="outline" @click="loadReview">重新加载</Button></div>
        <template v-else-if="article">
          <h3 class="break-words font-semibold">{{ article.title }}</h3>
          <p class="text-sm text-muted-foreground">{{ article.author_name }} · {{ article.team_name }}</p>
          <div v-if="article.status === 10" class="rounded-lg bg-blue-50 p-4 text-sm leading-7 text-blue-800" role="status">稿件已提交，AI 初审进行中。请稍后刷新查看结果。</div>
          <template v-else-if="latestRecord">
            <div class="rounded-lg p-4 text-sm leading-7" :class="latestRecord.ai_review_result?.passed ? 'bg-emerald-50 text-emerald-800' : 'bg-amber-50 text-amber-900'">
              <p class="font-semibold">{{ latestRecord.ai_review_result?.passed ? 'AI 初审通过' : 'AI 初审反馈' }}</p>
              <p>{{ latestRecord.comment || (latestRecord.ai_review_result?.passed ? '请在稿件列表查看后续人工审核进度。' : '请根据以下意见修改稿件后重新提交。') }}</p>
              <p v-if="latestRecord.gmt_create" class="mt-1 text-xs">{{ formatDateTime(latestRecord.gmt_create) }}</p>
            </div>
            <div v-for="(issue, index) in latestRecord.ai_review_result?.issues || []" :key="index" class="space-y-2 rounded-lg border p-4 text-sm leading-6">
              <p v-if="issue.text || issue.keyword"><strong>原文片段：</strong>{{ issue.text || issue.keyword }}</p>
              <p v-if="issue.rule"><strong>审核规则：</strong>{{ issue.rule }}</p>
              <p v-if="issue.message">{{ issue.message }}</p>
              <p v-if="issue.suggestion"><strong>修改建议：</strong>{{ issue.suggestion }}</p>
            </div>
          </template>
          <p v-else class="rounded-lg bg-slate-50 p-4 text-sm leading-7 text-muted-foreground">{{ article.status === 0 ? '稿件尚未提交。提交后会自动启动 AI 初审。' : '暂未读取到 AI 初审记录，请稍后刷新。' }}</p>
        </template>
      </div>
      <DialogFooter><Button variant="outline" :disabled="loading" @click="loadReview">刷新进度</Button><Button @click="emit('update:open', false)">关闭</Button></DialogFooter>
    </DialogScrollContent>
  </Dialog>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { userContentApi, type ArticleInfo, type AuditRecordInfo } from '@/api/content'
import { Button } from '@/components/ui/button'
import { Dialog, DialogDescription, DialogFooter, DialogHeader, DialogScrollContent, DialogTitle } from '@/components/ui/dialog'
import { formatDateTime } from '@/utils/date'

const props = defineProps<{ open: boolean; articleId: number | null }>()
const emit = defineEmits<{ 'update:open': [value: boolean]; refreshed: [article: ArticleInfo] }>()
const article = ref<ArticleInfo | null>(null)
const records = ref<AuditRecordInfo[]>([])
const loading = ref(false)
const errorMessage = ref('')
let version = 0
const latestRecord = computed(() => records.value.find(record => record.ai_review_result || (record.audit_step === 0 && record.from_status === 10)))

async function loadReview() {
  const requestVersion = ++version
  if (!props.open || !props.articleId) return
  loading.value = true
  errorMessage.value = ''
  article.value = null
  records.value = []
  try {
    const [detail, history] = await Promise.all([
      userContentApi.article(props.articleId),
      userContentApi.auditRecords(props.articleId, { page_no: 1, page_size: 100 }),
    ])
    if (requestVersion !== version || !props.open) return
    article.value = detail
    records.value = [...history.items].sort((a, b) => b.id - a.id)
    emit('refreshed', detail)
  } catch (error) {
    if (requestVersion === version && props.open) errorMessage.value = error instanceof Error ? error.message : '初审进度加载失败，请重试'
  } finally {
    if (requestVersion === version) loading.value = false
  }
}
watch(() => [props.open, props.articleId] as const, loadReview, { immediate: true })
onBeforeUnmount(() => { version++ })
</script>
