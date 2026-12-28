<template>
  <Card
    class="group flex flex-col min-h-[340px] rounded-2xl overflow-hidden cursor-pointer border border-[rgba(var(--primary-color-rgb),0.12)] bg-[var(--primary-surface-bg)] transition-all duration-500 ease-[cubic-bezier(0.22,1,0.36,1)] hover:-translate-y-2.5 hover:scale-[1.02] hover:shadow-[0_25px_50px_-12px_var(--primary-color-light)] hover:border-[var(--primary-color-light)] relative"
    @click="$emit('open')"
  >
    <div class="h-[180px] relative overflow-hidden shrink-0">
      <img
        v-if="cover"
        :src="cover"
        alt="cover"
        class="w-full h-full object-cover transition-transform duration-[800ms] ease-[cubic-bezier(0.22,1,0.36,1)] group-hover:scale-110"
      />
      <div
        v-else
        class="w-full h-full grid place-items-center bg-gradient-to-br from-[var(--primary-color-light)] to-[var(--primary-color-soft)] text-[var(--primary-color)] transition-transform duration-[800ms] ease-[cubic-bezier(0.22,1,0.36,1)] group-hover:scale-110"
      >
        <span class="w-[58px] h-[58px] grid place-items-center rounded-[18px] bg-white/78 text-[28px] font-extrabold">
          {{ title.slice(0, 1) }}
        </span>
      </div>
      <div class="absolute inset-0 bg-gradient-to-t from-black/40 via-transparent to-transparent pointer-events-none"></div>
      <div v-if="duration" class="absolute right-2.5 bottom-2.5 z-10 px-2 py-0.5 rounded bg-black/60 text-white text-[11px]">
        {{ duration }}
      </div>
    </div>
    
    <Badge
      v-if="type"
      class="absolute top-[168px] left-5 z-10 inline-flex items-center max-w-[calc(100%-40px)] h-6 px-2.5 rounded-[6px] bg-[var(--primary-color)] text-[var(--primary-color-light)] hover:bg-[var(--primary-color)] text-xs font-bold leading-none whitespace-nowrap overflow-hidden text-ellipsis"
    >
      {{ type }}
    </Badge>

    <div class="pt-[22px] px-5 pb-5 flex-1 flex flex-col">
      <h3 class="font-sans text-xl font-extrabold text-slate-900 mb-2.5 leading-[1.4] line-clamp-2">
        {{ title }}
      </h3>
      <p class="text-[13px] text-slate-500 mb-3 leading-relaxed truncate">
        {{ summary }}
      </p>
      
      <div class="flex justify-between items-center gap-3 mt-auto">
        <div
          class="min-w-0 flex items-center gap-2 cursor-pointer rounded-md transition-colors hover:text-[var(--primary-color)]"
          title="进入分队主页"
          @click.stop="$emit('openTeam')"
        >
          <Avatar
            class="w-6 h-6 shrink-0 cursor-pointer transition-transform hover:scale-110"
            title="进入分队主页"
            @click.stop="$emit('openTeam')"
          >
            <AvatarImage :src="avatar" :alt="author" />
            <AvatarFallback class="text-[10px] font-bold">{{ author.slice(0, 2) }}</AvatarFallback>
          </Avatar>
          <div class="min-w-0 flex flex-col gap-0.5">
            <span class="text-[13px] text-slate-600 font-medium max-w-[88px] truncate leading-none">
              {{ author }}
            </span>
            <span class="text-[11px] text-slate-400 leading-none">
              {{ time }}
            </span>
          </div>
        </div>

        <div class="flex items-center gap-2.5 shrink-0" @click.stop>
          <button
            class="inline-flex items-center gap-1 min-w-6 h-7 p-0 border-0 bg-transparent text-slate-400 text-sm cursor-pointer hover:text-[#f53f3f] transition-colors"
            :class="{ 'text-[#f53f3f]': liked }"
            type="button"
            @click="$emit('like')"
          >
            <Heart
              class="w-5 h-5 transition-transform"
              :class="{ 'fill-[#f53f3f] text-[#f53f3f] like-btn-active': liked }"
            />
            <span>{{ likes }}</span>
          </button>
          
          <button
            class="inline-flex items-center gap-1 min-w-6 h-7 p-0 border-0 bg-transparent text-slate-400 text-sm cursor-pointer hover:text-[var(--primary-color)] transition-colors"
            type="button"
            @click="$emit('comment')"
          >
            <MessageSquare class="w-5 h-5" />
            <span>{{ comments }}</span>
          </button>
          
          <button
            class="inline-flex items-center gap-1 min-w-6 h-7 p-0 border-0 bg-transparent text-slate-400 text-sm cursor-pointer hover:text-[var(--primary-color)] transition-colors"
            type="button"
            @click="$emit('share')"
          >
            <Share2 class="w-5 h-5" />
            <span>{{ shares || 0 }}</span>
          </button>
        </div>
      </div>
    </div>
  </Card>
</template>

<script setup lang="ts">
import { Card } from '@/components/ui/card'
import { Avatar, AvatarImage, AvatarFallback } from '@/components/ui/avatar'
import { Badge } from '@/components/ui/badge'
import { Heart, MessageSquare, Share2 } from 'lucide-vue-next'

defineEmits<{
  open: []
  like: []
  comment: []
  share: []
  openTeam: []
}>()

defineProps<{
  cover?: string
  title: string
  summary: string
  author: string
  avatar: string
  time: string
  likes: number | string
  comments: number | string
  shares?: number | string
  type?: string
  duration?: string
  liked?: boolean
}>()
</script>

<style scoped>
@keyframes heart-beat {
  0% { transform: scale(1); }
  50% { transform: scale(1.3); }
  100% { transform: scale(1); }
}
.like-btn-active {
  animation: heart-beat 0.45s cubic-bezier(0.175, 0.885, 0.32, 1.275);
}
</style>
