<template>
  <article class="material-content">
    <div class="flex flex-wrap items-center gap-2 text-xs">
      <span class="rounded-full bg-slate-100 px-3 py-1 text-slate-600">{{ materialKindLabels[material.kind] }}</span>
      <span class="material-status" :class="material.status">{{ materialStatusLabels[material.status] }}</span>
      <span class="text-muted-foreground">素材编号 #{{ material.id }}</span>
    </div>
    <h3>{{ material.title }}</h3>
    <p class="text-sm text-muted-foreground">{{ material.author_name }} · {{ material.team_name }} · {{ formatDateTime(material.submitted_time) }}</p>
    <dl class="event-grid">
      <div><dt>时间</dt><dd>{{ material.event_time }}</dd></div>
      <div><dt>地点</dt><dd>{{ material.event_location }}</dd></div>
      <div><dt>人物</dt><dd>{{ material.event_people }}</dd></div>
      <div class="event-description"><dt>具体事件</dt><dd>{{ material.event_description }}</dd></div>
    </dl>
    <div class="material-body">{{ material.content }}</div>
    <div v-if="material.image_urls?.length" class="material-gallery">
      <a v-for="(url, index) in material.image_urls" :key="url" :href="url" target="_blank" rel="noopener noreferrer" :aria-label="`查看第 ${index + 1} 张原图（新窗口）`">
        <img :src="url" :alt="`${material.title}，图片 ${index + 1}`" loading="lazy" />
        <span>查看原图 {{ index + 1 }}</span>
      </a>
    </div>
    <p v-if="material.status !== 'PENDING'" class="archive-note">已归档至“{{ materialStatusLabels[material.status] }}”文件夹<span v-if="material.status === 'ADOPTED'"> · 录用归属：{{ material.team_name }}</span><span v-if="material.decided_time"> · {{ formatDateTime(material.decided_time) }}</span></p>
  </article>
</template>

<script setup lang="ts">
import { materialKindLabels, materialStatusLabels, type PracticeMaterialInfo } from '@/api/internshipMaterials'
import { formatDateTime } from '@/utils/date'
defineProps<{ material: PracticeMaterialInfo }>()
</script>

<style scoped>
.material-content { display: flex; flex-direction: column; gap: 20px; min-width: 0; overflow-wrap: anywhere; }
.material-content h3 { font-size: 24px; font-weight: 700; line-height: 1.5; }
.event-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; padding: 20px; border-radius: 12px; background: #f8fafc; }
.event-grid dt { margin-bottom: 6px; font-size: 12px; color: #64748b; }
.event-grid dd { font-size: 14px; line-height: 1.8; white-space: pre-wrap; }
.event-description { grid-column: 1 / -1; }
.material-body { font-size: 15px; line-height: 2; white-space: pre-wrap; }
.material-gallery { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
.material-gallery a { overflow: hidden; border: 1px solid #e2e8f0; border-radius: 10px; }
.material-gallery img { width: 100%; aspect-ratio: 4 / 3; object-fit: cover; background: #f1f5f9; }
.material-gallery span { display: block; padding: 8px; font-size: 12px; color: #64748b; }
.archive-note { border-top: 1px solid #e2e8f0; padding-top: 16px; font-size: 13px; color: #64748b; }
.material-status { border-radius: 999px; padding: 4px 10px; font-size: 12px; white-space: nowrap; }
.PENDING { background: #eff6ff; color: #1d4ed8; }.ADOPTED { background: #ecfdf5; color: #047857; }.REJECTED { background: #f1f5f9; color: #64748b; }
@media (max-width: 640px) { .event-grid { grid-template-columns: 1fr; padding: 16px; }.material-gallery { grid-template-columns: repeat(2, minmax(0, 1fr)); }.material-content h3 { font-size: 20px; } }
</style>
