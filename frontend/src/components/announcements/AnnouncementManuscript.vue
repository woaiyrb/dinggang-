<template>
  <article class="manuscript" aria-label="统一格式稿件">
    <p class="manuscript-activity">{{ submission.announcement_title }}</p>
    <h3>{{ submission.title || '稿件标题' }}</h3>
    <dl class="manuscript-meta">
      <div><dt>分队</dt><dd>{{ submission.team_name || '未绑定分队' }}</dd></div>
      <div><dt>学生</dt><dd>{{ submission.student_name || '当前学生' }}</dd></div>
      <div><dt>提交时间</dt><dd>{{ submission.submitted_time ? formatTime(submission.submitted_time) : '提交后生成' }}</dd></div>
    </dl>
    <div class="manuscript-content">
      <p v-for="(paragraph, index) in paragraphs" :key="index">{{ paragraph }}</p>
      <p v-if="!paragraphs.length" class="placeholder">正文将按照统一的段落格式显示。</p>
    </div>
  </article>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { AnnouncementSubmissionInfo } from '@/api/announcementSubmissions'

const props = defineProps<{
  submission: Pick<AnnouncementSubmissionInfo, 'announcement_title' | 'title' | 'content' | 'team_name' | 'student_name'>
    & Partial<Pick<AnnouncementSubmissionInfo, 'submitted_time'>>
}>()

const paragraphs = computed(() => (props.submission.content || '').replace(/\r\n?/g, '\n')
  .split(/\n+/).map(line => line.trim()).filter(Boolean))
const formatTime = (value: string) => value.replace('T', ' ').slice(0, 16)
</script>

<style scoped>
.manuscript { width: 100%; padding: 28px; border: 1px solid #e2e8f0; border-radius: 12px; background: #fff; color: #1e293b; }
.manuscript-activity { margin: 0 0 12px; text-align: center; color: #64748b; font-size: 13px; overflow-wrap: anywhere; }
.manuscript h3 { margin: 0; text-align: center; font-family: var(--font-sans); font-size: 22px; font-weight: 700; line-height: 1.6; overflow-wrap: anywhere; }
.manuscript-meta { display: flex; flex-wrap: wrap; justify-content: center; gap: 8px 20px; margin: 16px 0 24px; padding-bottom: 20px; border-bottom: 1px solid #edf0f4; font-size: 13px; color: #64748b; }
.manuscript-meta div { display: flex; gap: 6px; }
.manuscript-meta dt { flex-shrink: 0; }
.manuscript-meta dd { margin: 0; color: #334155; overflow-wrap: anywhere; }
.manuscript-content { font-size: 16px; line-height: 2; overflow-wrap: anywhere; }
.manuscript-content p { margin: 0 0 1em; text-indent: 2em; white-space: pre-wrap; }
.manuscript-content .placeholder { color: #94a3b8; text-indent: 0; }
@media (max-width: 640px) { .manuscript { padding: 20px 16px; } .manuscript h3 { font-size: 20px; } .manuscript-meta { justify-content: flex-start; } }
</style>
