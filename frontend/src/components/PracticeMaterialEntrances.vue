<template>
  <section class="material-entrances" aria-label="实习素材入口">
    <header>
      <div>
        <h2>{{ management ? '实习素材采编' : '记录实习中的每一个故事' }}</h2>
        <p>{{ management ? '收集师生的一线记录，一键录用或不采编，自动分类归档。' : '写下观察，留下影像。补充时间、地点、人物和事件后，交由管理员采编。' }}</p>
      </div>
      <span v-if="management" class="integration-state">AI 智慧实习 · 暂未接入</span>
    </header>
    <div class="entrance-grid">
      <RouterLink v-for="entry in entries" :key="entry.kind" :to="management ? { path: '/web/materials/inbox', query: { kind: entry.kind } } : entry.path" class="entrance-card" :class="entry.tone">
        <span class="entry-icon"><component :is="entry.icon" aria-hidden="true" /></span>
        <div class="entry-copy">
          <h3>{{ entry.title }}</h3>
          <p>{{ management ? entry.adminDescription : entry.description }}</p>
          <span class="entry-action">{{ management ? '进入采编' : entry.action }} <ArrowRight aria-hidden="true" /></span>
        </div>
      </RouterLink>
    </div>
  </section>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { ArrowRight, Camera, MessageSquareText } from 'lucide-vue-next'

defineProps<{ management?: boolean }>()

const entries = [
  { kind: 'MICRO', title: '微言实习', path: '/web/materials/micro', tone: 'micro', icon: MessageSquareText, description: '一次课堂观察、一段支教感悟，用文字分享实习日常。', adminDescription: '查看实习短文与一线故事，筛选值得采编的文字素材。', action: '写下实习故事' },
  { kind: 'LIGHT', title: '光影实习', path: '/web/materials/light', tone: 'light', icon: Camera, description: '用镜头记录课堂和校园，为每组照片写下发生的故事。', adminDescription: '查看师生摄影与图片说明，保留画面背后的事件信息。', action: '提交图片故事' },
]
</script>

<style scoped>
.material-entrances { margin: 24px 0; }
header { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-bottom: 16px; }
h2 { margin: 0; color: #1e293b; font-size: 18px; font-weight: 700; }
header p { margin: 6px 0 0; color: #64748b; font-size: 13px; line-height: 1.6; }
.integration-state { flex-shrink: 0; border: 1px solid #e2e8f0; border-radius: 20px; padding: 6px 10px; color: #64748b; font-size: 12px; background: #fff; }
.entrance-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 20px; }
.entrance-card { display: flex; align-items: flex-start; gap: 18px; padding: 24px; border: 1px solid #dceee5; border-radius: 16px; color: inherit; background: linear-gradient(120deg, #fff, #f0fdf7); text-decoration: none; transition: border-color .18s, box-shadow .18s; }
.entrance-card:hover { border-color: #80cda8; box-shadow: 0 6px 20px #0f172a08; }
.entrance-card:focus-visible { outline: 3px solid #22c55e; outline-offset: 3px; }
.light { border-color: #e5e0f7; background: linear-gradient(120deg, #fff, #f7f3ff); }
.light:hover { border-color: #b9a4e9; }
.entry-icon { display: grid; flex-shrink: 0; width: 48px; height: 48px; place-items: center; border-radius: 14px; background: #dcfce7; color: #15803d; }
.entry-icon svg { width: 24px; height: 24px; }
.light .entry-icon { background: #ede9fe; color: #7c3aed; }
.entry-copy { min-width: 0; }
h3 { margin: 0; font-size: 18px; font-weight: 700; color: #1e293b; }
.entry-copy p { color: #64748b; font-size: 13px; line-height: 1.8; margin: 6px 0 14px; }
.entry-action { display: inline-flex; align-items: center; gap: 6px; color: #15803d; font-size: 13px; font-weight: 600; }
.entry-action svg { width: 15px; height: 15px; }
.light .entry-action { color: #7c3aed; }
:global(.dark) h2, :global(.dark) h3 { color: #f1f5f9; }
:global(.dark) .entrance-card { background: #0f172a; border-color: #334155; }
:global(.dark) .integration-state { background: #0f172a; border-color: #334155; color: #94a3b8; }
:global(.dark) .entry-copy p, :global(.dark) header p { color: #94a3b8; }
@media (max-width: 760px) { header { align-items: flex-start; flex-direction: column; } .entrance-grid { grid-template-columns: 1fr; gap: 12px; } .entrance-card { padding: 20px; } }
@media (prefers-reduced-motion: reduce) { .entrance-card { transition: none; } }
.entrance-card, .light { background: #f5f8fb; border-color: #d8e3ec; }
.entrance-card:hover, .light:hover { border-color: #6c8ba2; }
.entry-icon, .light .entry-icon { background: #e6eef5; color: #315b7a; }
.entry-action, .light .entry-action { color: #315b7a; }
.entrance-card:focus-visible { outline-color: #315b7a; }
</style>
