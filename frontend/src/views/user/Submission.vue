<template>
  <div class="submission-center">
    <div v-if="currentView === 'list'" :inert="editorBusy">
      <section v-if="localDrafts.length" class="mx-2 mb-5 rounded-xl border p-4">
        <h3 class="font-semibold">本机备份</h3>
        <p class="mt-1 text-sm text-muted-foreground">仅保存在此浏览器，7 天后过期。打开备份后可保存到平台。</p>
        <div v-for="item in localDrafts" :key="item.key" class="mt-2 flex items-center gap-3 border-t pt-2 text-sm">
          <button type="button" class="flex-1 truncate text-left hover:underline" @click="openLocalDraft(item.key)">{{ item.title || '未填写标题' }}</button>
          <time>{{ new Date(item.savedAt).toLocaleString('zh-CN') }}</time>
          <button type="button" class="text-destructive" @click="removeLocalDraft(item.key)">删除</button>
        </div>
      </section>
      <div class="flex items-center justify-between mb-2 px-2">
        <h2 class="text-xl font-bold text-[#111827]">我的投稿</h2>
      </div>
      <div v-if="isStudentAccount" class="mx-2 mt-4 rounded-xl border border-emerald-100 bg-emerald-50/60 p-4 text-sm leading-7">
        <p class="font-semibold text-emerald-900">个人账号投稿 · 提交后自动进行 AI 初审</p>
        <p class="text-emerald-800">{{ currentUser?.nickname || currentUser?.username }}（{{ currentUser?.username }}） · {{ currentUser?.team_name || '尚未绑定分队，请联系负责教师' }}</p>
        <p class="text-muted-foreground">使用自己的账号提交稿件，AI 初审通过后自动进入分队宣传员审核。点击“查看初审”可查看进度和修改建议。</p>
      </div>

      <div class="flex flex-wrap items-center justify-between gap-4 mb-4 mt-6 px-2">
        <div class="flex flex-wrap items-center gap-2">
          <Select v-model="activeStatus" @update:model-value="changeStatus">
            <SelectTrigger class="w-[170px] h-[38px] rounded-lg bg-[#f3f4f6] border-0 font-semibold text-primary shadow-none">
              <SelectValue placeholder="审核状态">{{ statusTabs.find(tab => tab.key === activeStatus)?.label }}（{{ mineLoading ? '…' : page.total }}）</SelectValue>
            </SelectTrigger>
            <SelectContent>
              <SelectItem v-for="tab in statusTabs" :key="tab.key" :value="tab.key">
                {{ tab.label }}
                <span v-if="tab.key === activeStatus">（{{ page.total }}）</span>
              </SelectItem>
            </SelectContent>
          </Select>
          <Button v-if="filters.startDate || filters.endDate" variant="outline" @click="filters.startDate = ''; filters.endDate = ''; loadMineArticles(1)">全部日期</Button>
          <Input v-model="filters.keyword" placeholder="搜索稿件标题..." class="w-[200px] h-[38px]" @keyup.enter="loadMineArticles(1)" />
          <Select v-model="filters.category" @update:model-value="loadMineArticles(1)">
            <SelectTrigger class="w-[150px] h-[38px]">
              <SelectValue placeholder="稿件类型" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem :value="ALL_FILTER_VALUE">全部分类</SelectItem>
              <SelectItem v-for="category in categories" :key="category.id" :value="String(category.id)">
                {{ category.category_name }}
              </SelectItem>
            </SelectContent>
          </Select>
          <div class="flex items-center gap-1">
            <div class="date-filter-control" @click="openNativeDatePicker(startDateInputRef)">
              <span class="date-filter-value">{{ filters.startDate || '开始日期' }}</span>
              <input
                ref="startDateInputRef"
                v-model="filters.startDate"
                type="date"
                class="date-filter-native"
                aria-label="start date"
                :max="filters.endDate || latestSelectableDate"
                @pointerdown="openNativeDatePicker(startDateInputRef)"
                @change="onStartDateFilterChange"
              />
            </div>
            <span class="text-gray-500">~</span>
            <div class="date-filter-control" @click="openNativeDatePicker(endDateInputRef)">
              <span class="date-filter-value">{{ filters.endDate || '结束日期' }}</span>
              <input
                ref="endDateInputRef"
                v-model="filters.endDate"
                type="date"
                class="date-filter-native"
                aria-label="end date"
                :min="filters.startDate || undefined"
                :max="latestSelectableDate"
                @pointerdown="openNativeDatePicker(endDateInputRef)"
                @change="onEndDateFilterChange"
              />
            </div>
          </div>
          <Button class="h-[38px] border border-[#85e5ad] bg-[#effff5] text-[#16b84f] hover:bg-[#daf9e6]" @click="loadMineArticles(1)">
            <RefreshCw class="w-4 h-4 mr-1" />刷新
          </Button>
        </div>
        <div class="flex items-center gap-3">
          <Button class="h-[48px] min-w-[140px] px-6 text-base font-semibold text-white hover:opacity-90 transition-opacity" :style="{ backgroundColor: primaryColor, borderColor: primaryColor }" @click="startNewSubmission">
            <Plus class="!w-6 !h-6 mr-2" />
            新建投稿
          </Button>
          <Button variant="outline" class="h-[48px] min-w-[120px] px-6 text-base font-semibold" @click="changeStatus('draft')">
            <Inbox class="!w-6 !h-6 mr-2" />
            草稿箱
          </Button>
        </div>
      </div>
      
      <div v-if="mineLoading" class="flex items-center justify-center py-20 text-muted-foreground">
          <Loader2 class="w-6 h-6 animate-spin mr-2" />加载中...
        </div>
        <div v-else-if="mineError" class="flex flex-col items-center gap-3 py-20 text-muted-foreground" role="alert"><p>{{ mineError }}</p><Button type="button" variant="outline" @click="loadMineArticles()">重新加载</Button></div>
        <div v-else-if="myArticles.length" class="border rounded-[10px] shadow-[0_10px_26px_rgba(15,23,42,0.03)] overflow-x-auto mt-4">
          <table class="w-full text-sm text-gray-700">
            <thead class="bg-[#fbfcfd] border-b text-center font-bold text-gray-900">
              <tr>
                <th class="py-4 px-6 text-left w-[36%]">稿件信息</th>
                <th class="py-4 px-4 w-[16%]">分队 / 作者</th>
                <th class="py-4 px-4 w-[12%]">稿件类型</th>
                <th class="py-4 px-4 w-[15%]">投稿/更新时间</th>
                <th class="py-4 px-4 w-[15%]">审核状态</th>
                <th class="py-4 px-4 w-[6%]">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="row in myArticles"
                :key="row.id"
                class="border-b hover:bg-[#f9fafb] transition-colors cursor-pointer text-center"
                @click="handleRowClick(row)"
              >
                <td class="py-4 px-6 text-left">
                  <div class="manuscript-cell">
                    <img v-if="row.cover_url" :src="row.cover_url" alt="" />
                    <div v-else class="cover-fallback" aria-label="暂无封面">暂无封面</div>
                    <div>
                      <strong>{{ row.title || '未填写标题' }}</strong>
                      <p>{{ row.summary || '暂无摘要' }}</p>
                    </div>
                  </div>
                </td>
                <td class="py-4 px-4">
                  <div class="team-author">
                    <span>{{ row.team_name || '未知分队' }}</span>
                    <small>{{ row.author_name || currentUser?.nickname || currentUser?.username || '未知作者' }}</small>
                  </div>
                </td>
                <td class="py-4 px-4">
                  <span class="type-chip blue">{{ row.category_name }}</span>
                </td>
                <td class="py-4 px-4">{{ formatDateTime(row.gmt_modified) }}</td>
                <td class="py-4 px-4">
                  <span class="status-chip" :class="getStatusTone(row.status)">
                    {{ getStatusText(row.status) }}
                  </span>
                  <button v-if="getArticleAuthorId(row) === currentUser?.id" type="button" class="mx-auto mt-2 block text-xs text-primary hover:underline" @click.stop="openAiReview(row.id)">查看初审</button>
                </td>
                <td class="py-4 px-4">
                  <div class="flex justify-center gap-2" @click.stop>
                    <Button
                      v-if="canEditArticle(row)"
                      variant="outline"
                      size="icon"
                      class="w-8 h-8 rounded-full border-blue-500 text-blue-500 hover:bg-blue-500 hover:text-white"
                      title="编辑"
                      @click.stop="handleRowClick(row)"
                    >
                      <Pencil class="w-4 h-4" />
                    </Button>
                    <Button
                      v-else
                      variant="outline"
                      size="icon"
                      class="w-8 h-8 rounded-full border-blue-500 text-blue-500 hover:bg-blue-500 hover:text-white"
                      title="查看"
                      @click.stop="handleRowClick(row)"
                    >
                      <Eye class="w-4 h-4" />
                    </Button>
                    <template v-if="canWithdrawArticle(row)">
                      <button
                        class="w-8 h-8 rounded-full border inline-flex items-center justify-center border-orange-500 text-orange-500 hover:bg-orange-500 hover:text-white transition-colors"
                        title="撤销"
                        @click.stop="handleWithdrawArticle(row)"
                      >
                        <RotateCcw class="w-4 h-4" />
                      </button>
                    </template>
                    <template v-if="canEditArticle(row)">
                      <button
                        class="w-8 h-8 rounded-full border inline-flex items-center justify-center border-red-400 text-red-500 hover:bg-red-500 hover:text-white transition-colors"
                        title="删除"
                        @click.stop="handleDeleteMyArticle(row)"
                      >
                        <Trash2 class="w-4 h-4" />
                      </button>
                    </template>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>

          <div class="flex items-center justify-between p-4 border-t bg-white">
            <div class="text-sm text-muted-foreground min-w-[120px]">
              共 {{ page.total }} 条
            </div>
            <div class="flex-1 flex items-center justify-center gap-2">
              <Button variant="outline" size="icon" class="h-8 w-8" @click="changePage(page.page_no - 1)" :disabled="page.page_no <= 1">
                <ChevronLeft class="w-4 h-4" />
              </Button>
              <span class="text-sm text-muted-foreground whitespace-nowrap">第</span>
              <Input 
                v-model="jumpPage" 
                class="w-14 h-8 text-center px-1" 
                @keyup.enter="handleJumpPage" 
                @blur="handleJumpPage" 
              />
              <span class="text-sm text-muted-foreground whitespace-nowrap">页 / 共 {{ totalPages }} 页</span>
              <Button variant="outline" size="icon" class="h-8 w-8" @click="changePage(page.page_no + 1)" :disabled="page.page_no >= totalPages">
                <ChevronRight class="w-4 h-4" />
              </Button>
            </div>
            <div class="flex items-center space-x-2 min-w-[120px] justify-end">
              <span class="text-sm text-muted-foreground">显示条数</span>
              <Select :model-value="String(page.page_size)" @update:model-value="v => { page.page_size = Number(v); changePage(1) }">
                <SelectTrigger class="w-[100px] h-8">
                  <SelectValue placeholder="10条/页" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="10">10条/页</SelectItem>
                  <SelectItem value="20">20条/页</SelectItem>
                  <SelectItem value="50">50条/页</SelectItem>
                </SelectContent>
              </Select>
            </div>
          </div>
        </div>
        <div v-else class="flex flex-col items-center py-16 text-gray-400">
          <Inbox class="w-16 h-16 mb-4 opacity-50" />
          <p>暂无投稿</p>
        </div>
    </div>

    <div v-else class="submission-editor-shell" :aria-busy="editorBusy">
      <p v-if="editorBusy" role="status" class="text-sm text-muted-foreground">{{ saving ? '正在保存，请稍候…' : '正在打开稿件…' }}</p>
      <div class="submission-editor-back">
        <Button variant="ghost" class="text-muted-foreground hover:text-foreground px-0" :disabled="editorBusy" @click="leaveEditor">
          <ArrowLeft class="w-4 h-4 mr-1" /> {{ auditEditMode ? '返回审核详情' : '返回列表' }}
        </Button>
      </div>
      <div v-if="auditEditMode" class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
        当前为审核改稿模式，可使用右侧秀米导入和模板。点击“保存修改并通过”后，修改内容与本级审核通过会一次完成。
      </div>
      <div v-else-if="pendingLocalBackup" class="mt-2 flex flex-wrap items-center justify-between gap-2 rounded-lg border border-amber-300 bg-amber-50 px-3 py-2 text-sm text-amber-950">
        <span>平台版本：{{ platformModified || '更新时间未知' }}。本机备份：{{ new Date(pendingLocalBackup.savedAt).toLocaleString('zh-CN') }}。请选择要编辑的版本。</span>
        <span class="flex gap-2">
          <Button variant="outline" size="sm" type="button" :disabled="editorBusy" @click="restorePendingLocalBackup">恢复本机备份</Button>
          <Button variant="ghost" size="sm" type="button" :disabled="editorBusy" @click="pendingLocalBackup = null">继续使用平台版本</Button>
        </span>
      </div>
      <div v-else class="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 text-xs text-slate-600">
        <span>{{ localBackupMessage }} 本机备份 7 天后自动过期。</span>
        <span class="flex items-center gap-2">
          <Button v-if="localBackupState === 'saved' || localBackupState === 'restored'" variant="ghost" size="sm" class="h-6 px-2 text-xs" type="button" :disabled="editorBusy" @click="clearLocalBackup(currentArticleId)">清除本机备份</Button>
          <span>本机备份不等于平台保存。可按 Ctrl+S 保存草稿。</span>
        </span>
      </div>
      <div :inert="editorBusy || !!pendingLocalBackup" class="submission-editor-columns grid grid-cols-12 gap-6">
        <div class="submission-editor-main col-span-12 lg:col-span-9">
          <Card class="h-full border-none rounded-xl p-2">
            <CardContent class="h-full p-0">
              <form class="h-full" @submit.prevent>
                <div class="rich-editor h-full overflow-hidden rounded-xl border border-[#dcdfe6]">
                  <div
                    class="editor-surface h-full w-full"
                    :class="{ 'editor-surface-hidden': editorFallbackVisible }"
                  >
                    <Editor
                      :id="EDITOR_DOM_ID"
                      v-model="form.content"
                      :init="editorConfig"
                      tinymce-script-src="/tinymce/tinymce.min.js"
                      license-key="gpl"
                      @init="onEditorReady"
                    />
                  </div>

                  <div v-if="editorFallbackVisible" class="editor-fallback-wrap h-full">
                    <div class="editor-fallback-alert">
                      富文本编辑器加载失败，已切换为普通正文输入框。
                    </div>
                    <textarea
                      v-model="form.content"
                      class="editor-fallback-textarea"
                      placeholder="请输入正文内容"
                    ></textarea>
                  </div>
                </div>
              </form>
            </CardContent>
          </Card>
        </div>

        <div class="submission-editor-sidebar col-span-12 lg:col-span-3">
          <div class="side-card xiumi-tools-card border border-[#e4e7ed] bg-[#fcfdff] shadow-sm">
            <div class="grid grid-cols-4 gap-1.5">
              <Button size="sm" class="h-auto min-w-0 flex-col gap-1 px-1 py-2 text-[11px] leading-none text-white hover:opacity-90 shadow-sm" :style="{ backgroundColor: primaryColor, borderColor: primaryColor }" type="button" title="从剪贴板导入秀米排版" @click="importXiumiFromClipboard">
                <ClipboardPaste class="w-3.5 h-3.5" />
                剪贴板
              </Button>
              <Button size="sm" variant="outline" class="h-auto min-w-0 flex-col gap-1 px-1 py-2 text-[11px] leading-none" type="button" title="秀米模板导入" @click="openXiumiImport">
                <ClipboardPaste class="w-3.5 h-3.5" />
                导入
              </Button>
              <Button size="sm" variant="outline" class="h-auto min-w-0 flex-col gap-1 px-1 py-2 text-[11px] leading-none" type="button" title="使用秀米模板" @click="xiumiTemplateOpen = true">
                <Image class="w-3.5 h-3.5" />
                模板
              </Button>
              <Button size="sm" variant="outline" class="h-auto min-w-0 flex-col gap-1 px-1 py-2 text-[11px] leading-none" type="button" title="去秀米排版编辑" @click="openXiumiEditor">
                <Send class="w-3.5 h-3.5" />
                秀米
              </Button>
            </div>
          </div>

          <div class="side-card">
            <div class="section-header">
              <h3>稿件信息</h3>
            </div>
            <div class="mt-4 space-y-4">
              <div class="space-y-2">
                <Label>封面图（提交时必填）</Label>
                <input ref="coverInputRef" type="file" accept="image/*" class="hidden" @change="handleCoverChange" />
                <Button variant="outline" :disabled="coverUploading" type="button" class="w-full" @click="openCoverPicker">
                  <Loader2 v-if="coverUploading" class="w-4 h-4 animate-spin mr-1" />
                  <Upload v-else class="w-4 h-4 mr-1" />
                  上传封面
                </Button>
                <Input v-model="form.cover_url" placeholder="粘贴封面 URL" class="text-xs" @paste="handleCoverPaste" />
                <img v-if="form.cover_url" class="block w-full aspect-video rounded-lg object-cover border" :src="form.cover_url" alt="封面预览" />
              </div>

              <div class="space-y-2">
                <Label class="after:content-['*'] after:text-destructive after:ml-0.5">标题</Label>
                <div class="relative">
                  <Input v-model="form.title" placeholder="请输入稿件标题" class="pr-14" />
                  <span class="absolute right-3 top-1/2 -translate-y-1/2 text-xs text-muted-foreground pointer-events-none" :class="{ 'text-destructive': titleCharacterCount > MAX_TITLE_LENGTH }">{{ titleCharacterCount }}/{{ MAX_TITLE_LENGTH }}</span>
                </div>
              </div>

              <div class="space-y-2">
                <Label class="after:content-['*'] after:text-destructive after:ml-0.5">投稿类别</Label>
                <Select v-model="stringCategoryId">
                  <SelectTrigger class="w-full">
                    <SelectValue placeholder="请选择投稿类别" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem
                      v-for="category in categories"
                      :key="category.id"
                      :value="String(category.id)"
                    >
                      {{ category.category_name }}
                    </SelectItem>
                  </SelectContent>
                </Select>
              </div>

              <div class="space-y-2">
                <Label>摘要</Label>
                <div class="relative">
                  <Input v-model="form.summary" placeholder="用于动态列表展示，可留空" maxlength="160" class="pr-16" />
                  <span class="absolute right-3 top-1/2 -translate-y-1/2 text-xs text-muted-foreground pointer-events-none">{{ form.summary.length }}/160</span>
                </div>
              </div>
            </div>
          </div>

          <div class="side-card">
            <div class="section-header">
              <h3><CircleCheck class="w-4 h-4 inline" /> {{ auditEditMode ? 'AI 初审记录' : '个人提交 / AI 初审' }}</h3>
            </div>
            <div class="mt-4 space-y-4 text-[13px] text-[#606266]">
              <div v-if="!auditEditMode && currentUser" class="rounded-lg bg-slate-50 p-3 leading-6">
                <p>投稿账号：{{ currentUser.username }}</p>
                <p>投稿人：{{ currentUser.nickname || currentUser.username }}</p>
                <p>所属分队：{{ currentUser.team_name || '尚未绑定分队' }}</p>
              </div>
              <div class="flex items-start gap-2">
                <CircleCheck class="mt-0.5 w-4 h-4 shrink-0" :class="checkResult ? (checkResult.passed ? 'text-green-500' : 'text-[#f56c6c]') : 'text-slate-400'" />
                <span>{{ checkMessage }}</span>
              </div>
              <div v-if="blockingIssues.length" class="space-y-2">
                <div
                  v-for="issue in blockingIssues"
                  :key="`${issue.type}-${issue.text || issue.message}`"
                  class="rounded-md border border-red-200 bg-red-50 p-3 text-xs text-red-700"
                >
                  <p class="font-semibold">命中片段：{{ issue.text || '未返回原文片段' }}</p>
                  <p v-if="issue.rule" class="mt-1">审核规则：{{ issue.rule }}</p>
                  <p v-if="issue.suggestion" class="mt-1">修改建议：{{ issue.suggestion }}</p>
                </div>
              </div>
            </div>
          </div>

        <div v-if="!auditEditMode" class="side-card">
          <div class="section-header">
            <h3><Inbox class="w-4 h-4 inline" /> 平台草稿</h3>
            <button v-if="draftTotal > drafts.length" type="button" class="text-xs underline" @click="showAllDrafts">查看全部（{{ draftTotal }}）</button>
          </div>
          <div v-if="draftLoading" class="flex justify-center py-4">
             <Loader2 class="w-5 h-5 animate-spin text-muted-foreground" />
          </div>
          <button v-else-if="draftsError" type="button" class="text-sm underline" @click="loadDrafts">草稿加载失败，点击重试</button>
          <div v-else-if="drafts.length" class="mt-4 space-y-2.5 max-h-[260px] overflow-y-auto pr-1">
            <div
              v-for="draft in drafts"
              :key="draft.id"
              class="p-3 rounded-lg border border-[#eef1f5] hover:border-primary/50 hover:bg-primary/5 transition-all cursor-pointer group relative"
              :class="{ 'border-primary/50 bg-primary/5': currentArticleId === draft.id }"
              @click="editDraft(draft)"
            >
               <div class="text-[13px] font-medium line-clamp-1 group-hover:text-primary transition-colors" :class="{ 'text-primary': currentArticleId === draft.id }">{{ draft.title || '无标题' }}</div>
               <div class="flex items-center justify-between mt-2">
                 <span class="text-[11px] text-muted-foreground">{{ formatDateTime(draft.gmt_modified) }}</span>
                 <div class="flex items-center gap-1.5 opacity-0 group-hover:opacity-100 transition-opacity">
                   <Button variant="ghost" size="icon" class="h-5 w-5 text-green-600 hover:text-green-700 hover:bg-green-100" @click.stop="submitDraft(draft)" title="提交">
                     <Upload class="w-3 h-3" />
                   </Button>
                   <Button variant="ghost" size="icon" class="h-5 w-5 text-destructive hover:text-destructive hover:bg-destructive/10" @click.stop="deleteDraft(draft)" title="删除">
                     <Trash2 class="w-3 h-3" />
                   </Button>
                 </div>
               </div>
            </div>
          </div>
          <div v-else class="text-center py-6 text-muted-foreground text-[13px]">
             暂无草稿
          </div>
        </div>

        <div class="side-card">
          <div class="grid gap-3">
            <p class="text-xs text-muted-foreground">正文字数（不含空白）：{{ bodyCharacterCount }} 字</p>
            <Button v-if="!auditEditMode" variant="outline" size="lg" class="w-full" type="button" :disabled="saving" @click="saveDraft">
              <Loader2 v-if="saving" class="w-4 h-4 animate-spin" />
              保存草稿
            </Button>
            <Button v-if="!auditEditMode" variant="outline" size="lg" class="w-full" type="button" @click="openPreview">预览</Button>
            <Button
              size="lg"
              class="w-full text-white hover:opacity-90"
              :style="{ backgroundColor: primaryColor, borderColor: primaryColor }"
              type="button"
              :disabled="saving"
              @click="submit"
            >
              <Loader2 v-if="saving" class="w-4 h-4 animate-spin" />
              {{ auditEditMode ? '保存修改并通过' : '提交并启动 AI 初审' }}
            </Button>
          </div>
        </div>

        </div>
      </div>
    </div>

    <Dialog v-model:open="previewOpen">
      <DialogContent class="w-[92vw] max-w-[1100px]">
        <DialogHeader>
          <DialogTitle>稿件预览 · {{ form.title.trim() || '未命名稿件' }}</DialogTitle>
        </DialogHeader>
        <p class="text-xs text-muted-foreground">这里显示当前编辑内容。预览不会保存或提交稿件。</p>
        <iframe
          ref="previewFrame"
          title="当前稿件预览"
          :srcdoc="fitArticleDocument(previewDocument, previewFrameWidth)"
          sandbox=""
          referrerpolicy="no-referrer"
          class="h-[70vh] w-full rounded-md border bg-white"
        ></iframe>
        <DialogFooter>
          <Button type="button" @click="previewOpen = false">返回编辑</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>

    <Dialog v-model:open="xiumiImportOpen">
      <DialogContent class="w-[94vw] max-w-[1100px] max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>导入秀米排版</DialogTitle>
        </DialogHeader>
        <div class="grid gap-4 lg:grid-cols-2">
          <div class="grid gap-2">
            <Label for="xiumi-import-html">粘贴从秀米复制的排版内容</Label>
            <textarea
              id="xiumi-import-html"
              v-model="xiumiImportHtml"
              @paste.prevent="handleXiumiHtmlPaste"
              class="min-h-[420px] w-full resize-y rounded-md border border-input bg-background px-3 py-2 font-mono text-xs leading-5 outline-none focus-visible:ring-2 focus-visible:ring-ring"
              placeholder="直接从秀米复制文章内容后粘贴到这里"
            ></textarea>
          </div>
          <div class="grid min-w-0 gap-2">
            <Label>排版预览</Label>
            <iframe v-if="xiumiImportPreview" ref="importFrame" title="秀米导入预览" :srcdoc="fitArticleDocument(createArticleDocument(xiumiImportPreview), importFrameWidth)" sandbox="" referrerpolicy="no-referrer" class="h-[420px] w-full rounded-md border bg-white"></iframe>
            <p v-else class="min-h-[420px] rounded-md border bg-white pt-20 text-center text-sm text-muted-foreground">粘贴 HTML 后将在这里显示预览</p>
          </div>
        </div>
        <p class="text-xs leading-relaxed text-muted-foreground">可将排版导入当前正文，或另存到“我的模板”（仅当前账号在此浏览器可见）。替换已有正文前会再次确认；脚本和危险链接会自动移除。</p>
        <DialogFooter>
          <Button variant="outline" @click="xiumiImportOpen = false">取消</Button>
          <Button variant="secondary" :disabled="!xiumiImportPreview" @click="importPastedXiumiLayout">导入到正文</Button>
          <Button :disabled="!xiumiImportPreview" @click="importXiumiLayout">保存为模板</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>

    <Dialog v-model:open="xiumiTemplateOpen">
      <DialogContent class="max-w-[980px]">
        <DialogHeader>
          <DialogTitle>排版模板</DialogTitle>
        </DialogHeader>
        <div class="grid gap-4 sm:grid-cols-2">
          <div v-for="template in allXiumiTemplates" :key="template.id" class="overflow-hidden rounded-lg border bg-white">
            <div class="h-48 overflow-hidden border-b bg-slate-50 p-2">
              <div class="pointer-events-none w-[220%] origin-top-left scale-[0.45]" v-html="template.content"></div>
            </div>
            <div class="flex items-center justify-between gap-3 p-3">
              <div class="min-w-0">
                <h3 class="text-sm font-semibold text-foreground">{{ template.name }}<span v-if="template.isCustom" class="ml-2 text-xs font-normal text-muted-foreground">我的模板</span></h3>
                <p class="mt-1 text-xs text-muted-foreground">{{ template.description }}</p>
              </div>
              <div class="flex items-center gap-2">
                <Button v-if="template.isCustom" variant="ghost" size="sm" type="button" class="text-destructive hover:text-destructive" @click="deleteXiumiTemplate(template)">删除</Button>
                <Button size="sm" type="button" @click="useXiumiTemplate(template)">使用</Button>
              </div>
            </div>
          </div>
        </div>
      </DialogContent>
    </Dialog>
    <ArticleAiReviewDialog v-model:open="aiReviewOpen" :article-id="aiReviewArticleId" @refreshed="updateArticleReview" />
  </div>
</template>

<script setup lang="ts">
import { articleContentStyle, createArticleDocument, fitArticleDocument } from '@/utils/articleLayout'
import { useElementSize } from '@vueuse/core'
import { computed, nextTick, onMounted, onUnmounted, ref, watch, markRaw, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import {
  Send, Upload, Pencil, Trash2, RotateCcw,
  CircleCheck, Loader2, Inbox, Plus, ArrowLeft, Eye, RefreshCw, ChevronLeft, ChevronRight, ClipboardPaste
} from 'lucide-vue-next'
import { toast } from '@/lib/toast'
import { confirm, prompt } from '@/lib/confirm'
import { useThemeStore } from '@/store/theme'
import { userAuthApi, type AuthUserInfo } from '@/api/auth'
import ArticleAiReviewDialog from '@/components/submission/ArticleAiReviewDialog.vue'
import {
  adminContentApi,
  userContentApi,
  type ArticleAssetRequest,
  type ArticleInfo,
  type CategoryInfo,
  type ContentCheckIssue,
  type ContentCheckResult,
  type PageResult,
} from '@/api/content'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent } from '@/components/ui/card'
import { Separator } from '@/components/ui/separator'
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import {
  Table, TableHeader, TableBody, TableRow, TableHead, TableCell,
} from '@/components/ui/table'
interface UploadedAsset {
  url: string
  file_name?: string
  file_size?: number
}

interface XiumiTemplate {
  id: string
  name: string
  description: string
  content: string
  isCustom?: boolean
}

const iconMap: Record<string, Component> = {
  Picture: markRaw(Image),
  ChatLineRound: markRaw(MessageCircle),
  Notebook: markRaw(BookOpen),
  Flag: markRaw(Flag),
  Calendar: markRaw(Calendar),
}
import { MessageCircle, Flag, Calendar, Image, BookOpen } from 'lucide-vue-next'

const resolveIcon = (name: string): Component => iconMap[name] ?? markRaw(Image)

const themeStore = useThemeStore()
const { primaryColor } = storeToRefs(themeStore)
const route = useRoute()
const router = useRouter()
const auditArticleId = computed(() => {
  const id = Number(route.query.audit_article_id)
  return Number.isFinite(id) && id > 0 ? id : null
})
const auditEditMode = computed(() => auditArticleId.value !== null)

import Editor from '@tinymce/tinymce-vue'
import { formatDateInput, formatDateTime } from '@/utils/date'

const currentView = ref<'list' | 'edit'>('list')
const mineLoading = ref(false)
const mineError = ref('')
let mineRequestVersion = 0
const myArticles = ref<ArticleInfo[]>([])

const activeStatus = ref(route.query.tab === 'drafts' ? 'draft' : 'all')
const ALL_FILTER_VALUE = 'all'
const latestSelectableDate = formatDateInput(new Date())
const filters = ref({
  keyword: '',
  category: ALL_FILTER_VALUE,
  startDate: '',
  endDate: '',
})
const page = ref<PageResult<ArticleInfo>>({ items: [], page_no: 1, page_size: 10, total: 0 })
const jumpPage = ref(1)
const totalPages = computed(() => Math.max(1, Math.ceil(page.value.total / page.value.page_size)))

const statusTabs = [
    { key: 'all', label: '全部稿件' },
    { key: 'pending', label: '审核中' },
    { key: 'approved', label: '审核通过' },
    { key: 'published', label: '已发布' },
    { key: 'draft', label: '草稿箱' },
    { key: 'returned', label: '已退回' },
    { key: 'rejected', label: '已驳回' },
  ]
const SUBMIT_SUCCESS_MESSAGE = '稿件已提交，AI 初审已启动，可在“查看初审”中查看进度'

const changeStatus = (val: unknown) => {
  if (val === null || val === undefined) return
  activeStatus.value = String(val)
  loadMineArticles(1)
}

const changePage = (p: number) => {
  if (p < 1 || p > totalPages.value) return
  loadMineArticles(p)
}

const openNativeDatePicker = (input: (HTMLInputElement & { showPicker?: () => void }) | null) => {
  if (!input) return
  input.focus({ preventScroll: true })
  try {
    input.showPicker?.()
  } catch {
    // Some browsers only allow showPicker during direct user interaction.
  }
}

const handleJumpPage = () => {
  const p = Number(jumpPage.value)
  if (!Number.isNaN(p) && p >= 1 && p <= totalPages.value) {
    changePage(p)
  } else {
    jumpPage.value = page.value.page_no
  }
}
const saving = ref(false)
const opening = ref(false)
const editorBusy = computed(() => saving.value || opening.value)
const localDrafts = ref<Array<{ key: string; title: string; savedAt: number }>>([])
const draftTotal = ref(0)
const draftsError = ref(false)
const draftLoading = ref(false)
const coverUploading = ref(false)
const xiumiOpening = ref(false)
const xiumiOpened = ref(false)
const xiumiImportOpen = ref(false)
const xiumiTemplateOpen = ref(false)
const xiumiImportHtml = ref('')
const customXiumiTemplates = ref<XiumiTemplate[]>([])
const currentUser = ref<AuthUserInfo | null>(null)
const isStudentAccount = computed(() => Boolean(currentUser.value && ['STUDENT', 'INTERN', 'STUDENT_CAPTAIN'].includes(currentUser.value.role_code)))
const aiReviewOpen = ref(false)
const aiReviewArticleId = ref<number | null>(null)
const openAiReview = (articleId: number) => { aiReviewArticleId.value = articleId; aiReviewOpen.value = true }
const updateArticleReview = (article: ArticleInfo) => {
  const row = myArticles.value.find(item => item.id === article.id)
  if (row) Object.assign(row, article)
}
const categories = ref<CategoryInfo[]>([])
const drafts = ref<ArticleInfo[]>([])
const currentArticleId = ref<number | null>(null)
const checkResult = ref<ContentCheckResult | null>(null)
const editorRef = ref<HTMLDivElement | null>(null)
const savedRange = ref<Range | null>(null)
const uploadedAssets = ref<UploadedAsset[]>([])
const coverInputRef = ref<HTMLInputElement | null>(null)
const startDateInputRef = ref<HTMLInputElement | null>(null)
const endDateInputRef = ref<HTMLInputElement | null>(null)
const MAX_TITLE_LENGTH = 30
const titleCharacterCount = computed(() => Array.from(form.value.title).length)

const form = ref({
  team_id: 0,
  category_id: 0,
  title: '',
  summary: '',
  content: '',
  cover_url: '',
})

const previewOpen = ref(false)
const previewDocument = ref('')
const previewFrame = ref<HTMLIFrameElement | null>(null)
const importFrame = ref<HTMLIFrameElement | null>(null)
const { width: previewFrameWidth } = useElementSize(previewFrame)
const { width: importFrameWidth } = useElementSize(importFrame)
let previewBookmark: any = null
const localBackupState = ref<'idle' | 'pending' | 'saved' | 'restored' | 'failed'>('idle')
const localBackupSavedAt = ref<number | null>(null)
const localBackupTime = computed(() => localBackupSavedAt.value
  ? new Date(localBackupSavedAt.value).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  : '')
const localBackupMessage = computed(() => {
  if (localBackupState.value === 'pending') return '正在备份到本机浏览器…'
  if (localBackupState.value === 'saved') return `编辑内容已于 ${localBackupTime.value} 备份到本机浏览器，尚未保存到平台。`
  if (localBackupState.value === 'restored') return `已恢复 ${localBackupTime.value} 的本机编辑内容，请核对后保存草稿。`
  if (localBackupState.value === 'failed') return '本机备份失败，请尽快手动保存草稿。'
  return '编辑内容将在本机浏览器自动备份。'
})
const bodyCharacterCount = computed(() => {
  const holder = document.createElement('div')
  holder.innerHTML = form.value.content
  return Array.from((holder.textContent || '').replace(/\s/g, '')).length
})

const XIUMI_IMAGE_SOURCE_ATTRIBUTES = [
  'data-src',
  'data-original',
  'data-original-src',
  'data-actualsrc',
  'data-lazy-src',
  'data-echo',
  'data-url',
  'data-croporisrc',
  '_src',
  'src',
] as const

const XIUMI_HTTPS_IMAGE_HOST_PATTERN = /(^|\.)(xiumi\.us|xiumi\.us\.com|qpic\.cn|gtimg\.cn)$/i

const firstSrcsetUrl = (value: string) => value.split(',')[0]?.trim().split(/\s+/)[0] || ''

const normalizeXiumiImageUrl = (value: string) => {
  const source = value.trim()
  if (!source || /^(?:javascript|blob|file):/i.test(source)) return ''
  if (/^data:image\//i.test(source)) return source

  try {
    const url = new URL(source, 'https://xiumi.us/')
    if (url.protocol === 'http:' && XIUMI_HTTPS_IMAGE_HOST_PATTERN.test(url.hostname)) {
      url.protocol = 'https:'
    }
    return /^https?:$/i.test(url.protocol) ? url.toString() : ''
  } catch {
    return ''
  }
}

const resolveXiumiImageSource = (image: HTMLImageElement) => {
  const candidates = XIUMI_IMAGE_SOURCE_ATTRIBUTES.map(attribute => image.getAttribute(attribute) || '')
  candidates.push(firstSrcsetUrl(image.getAttribute('data-srcset') || ''))
  candidates.push(firstSrcsetUrl(image.getAttribute('srcset') || ''))

  for (const candidate of candidates) {
    const normalized = normalizeXiumiImageUrl(candidate)
    if (normalized) return normalized
  }
  return ''
}

const restoreXiumiImages = (document: Document) => {
  document.body.querySelectorAll<HTMLImageElement>('img').forEach(image => {
    const source = resolveXiumiImageSource(image)
    if (!source) return

    image.setAttribute('src', source)
    image.setAttribute('data-src', source)
    image.setAttribute('referrerpolicy', 'no-referrer')
    image.removeAttribute('crossorigin')
    image.removeAttribute('srcset')
    image.removeAttribute('data-srcset')
  })
}

const sanitizeXiumiHtml = (html: string) => {
  const input = html.trim()
  if (!input) return ''

  const document = new DOMParser().parseFromString(input, 'text/html')
  document.querySelectorAll('script, iframe, object, embed, form, link, meta, base').forEach(node => node.remove())
  restoreXiumiImages(document)

  document.body.querySelectorAll('*').forEach(element => {
    Array.from(element.attributes).forEach(attribute => {
      const name = attribute.name.toLowerCase()
      const value = attribute.value.trim().toLowerCase()
      if (name.startsWith('on') || ((name === 'href' || name === 'src' || name === 'xlink:href') && value.startsWith('javascript:'))) {
        element.removeAttribute(attribute.name)
      }
    })
  })

  return document.body.innerHTML.trim()
}

const xiumiImportPreview = computed(() => sanitizeXiumiHtml(xiumiImportHtml.value))

const builtinXiumiTemplates: XiumiTemplate[] = [
  {
    id: 'daily-notes',
    name: '实习日常',
    description: '适合日常记录、随笔与成长感悟',
    content: `<section style="max-width:680px;margin:0 auto;padding:24px 18px;color:#24333f;font-family:Arial,'Microsoft YaHei',sans-serif;box-sizing:border-box;"><section style="padding:28px 24px;border:1px solid #bfe3d1;border-radius:12px;background:#effaf4;text-align:center;"><p style="margin:0 0 12px;color:#31835b;font-size:14px;letter-spacing:4px;">实 习 支 教 日 常</p><p style="margin:0;font-size:28px;font-weight:700;line-height:1.45;">在课堂与孩子们相遇</p><p style="margin:14px 0 0;color:#638071;font-size:13px;">2026 年 X 月 X 日</p></section><section style="margin-top:22px;padding:4px 4px 0;border-left:4px solid #4db986;"><p style="margin:0 0 0 16px;font-size:16px;line-height:2;color:#3e4d57;">在这里写下今天最想记录的一个瞬间。可以是一堂课、一次谈话，也可以是孩子们的一个笑脸。</p></section><section style="display:flex;gap:12px;margin-top:24px;"><section style="flex:1;height:150px;border-radius:10px;background:#d8efe2;display:flex;align-items:center;justify-content:center;color:#438464;font-size:14px;">图片一</section><section style="flex:1;height:150px;border-radius:10px;background:#d8efe2;display:flex;align-items:center;justify-content:center;color:#438464;font-size:14px;">图片二</section></section><section style="margin-top:24px;padding:20px;border-radius:10px;background:#f8fbf9;"><p style="margin:0;font-size:16px;line-height:2;color:#3e4d57;">继续补充正文内容。把真实的细节写出来，让读者看到实习支教中的温度与成长。</p></section></section>`,
  },
  {
    id: 'classroom-report',
    name: '课堂纪实',
    description: '适合公开课、课堂活动与教学反思',
    content: `<section style="max-width:680px;margin:0 auto;padding:24px 18px;color:#263247;font-family:Arial,'Microsoft YaHei',sans-serif;box-sizing:border-box;"><section style="overflow:hidden;border-radius:12px;background:#edf4ff;"><section style="padding:26px 24px;background:#3168b5;color:#fff;"><p style="margin:0 0 10px;font-size:13px;letter-spacing:3px;">课 堂 纪 实</p><p style="margin:0;font-size:28px;font-weight:700;line-height:1.4;">一堂有温度的语文课</p></section><section style="padding:22px 24px;"><p style="margin:0;color:#4f6282;font-size:15px;line-height:1.9;">课程主题：__________　　授课班级：__________</p></section></section><section style="margin-top:24px;display:flex;gap:12px;align-items:stretch;"><section style="width:54px;border-radius:9px;background:#f1b64b;color:#fff;display:flex;align-items:center;justify-content:center;font-size:18px;font-weight:700;">01</section><section style="flex:1;padding:18px;border:1px solid #d9e5f5;border-radius:9px;"><p style="margin:0 0 8px;font-size:18px;font-weight:700;">课堂片段</p><p style="margin:0;font-size:16px;line-height:2;color:#4d5d73;">在这里记录课堂中的提问、互动和孩子们的回应。</p></section></section><section style="margin-top:16px;display:flex;gap:12px;"><section style="flex:1;height:150px;border-radius:9px;background:#d7e7ff;display:flex;align-items:center;justify-content:center;color:#386bb0;">课堂图片</section><section style="flex:1;height:150px;border-radius:9px;background:#e8f0fc;display:flex;align-items:center;justify-content:center;color:#386bb0;">课堂图片</section></section><section style="margin-top:24px;padding:18px;border-left:4px solid #3168b5;background:#f4f8ff;"><p style="margin:0;font-size:16px;line-height:2;color:#4d5d73;">教学反思：在这里总结本节课的收获与下一次改进方向。</p></section></section>`,
  },
  {
    id: 'activity-brief',
    name: '活动简报',
    description: '适合主题活动、志愿服务与新闻快讯',
    content: `<section style="max-width:680px;margin:0 auto;padding:24px 18px;color:#403331;font-family:Arial,'Microsoft YaHei',sans-serif;box-sizing:border-box;"><section style="padding:28px 24px;border-radius:12px;background:#fff1ec;border:1px solid #ffd1c2;"><p style="margin:0;color:#e66a42;font-size:13px;font-weight:700;letter-spacing:3px;">活 动 简 报</p><p style="margin:14px 0 0;font-size:29px;font-weight:700;line-height:1.38;">用行动点亮成长时光</p><section style="margin-top:18px;height:3px;width:72px;background:#ef8e6d;"></section></section><section style="margin-top:22px;padding:20px;border-radius:10px;background:#fffaf7;"><p style="margin:0;font-size:16px;line-height:2;color:#57423d;">【活动时间】2026 年 X 月 X 日</p><p style="margin:6px 0 0;font-size:16px;line-height:2;color:#57423d;">【活动地点】__________</p><p style="margin:6px 0 0;font-size:16px;line-height:2;color:#57423d;">【参与人员】__________</p></section><section style="margin-top:22px;padding:0 8px;"><p style="margin:0;font-size:16px;line-height:2;color:#57423d;">在这里概述活动背景、主要过程和现场亮点。正文尽量写清楚时间、地点、人物与成果。</p></section><section style="display:flex;gap:12px;margin-top:22px;"><section style="flex:1;height:155px;border-radius:10px;background:#ffe1d5;display:flex;align-items:center;justify-content:center;color:#ce6f50;">活动图片</section><section style="flex:1;height:155px;border-radius:10px;background:#fff0e9;display:flex;align-items:center;justify-content:center;color:#ce6f50;">活动图片</section></section><section style="margin-top:24px;padding:18px;border-radius:10px;background:#473532;color:#fff;"><p style="margin:0;font-size:16px;line-height:1.9;">活动成效：在这里补充成果、反馈和下一步安排。</p></section></section>`,
  },
  {
    id: 'people-story',
    name: '人物故事',
    description: '适合学生、教师与实习队员人物报道',
    content: `<section style="max-width:680px;margin:0 auto;padding:24px 18px;color:#33323f;font-family:Arial,'Microsoft YaHei',sans-serif;box-sizing:border-box;"><section style="padding:28px 24px;border-radius:12px;background:#f3f0ff;text-align:center;"><p style="margin:0;color:#7564b7;font-size:13px;letter-spacing:4px;">人 物 故 事</p><p style="margin:13px 0 0;font-size:29px;font-weight:700;line-height:1.4;">把平凡日子讲成温暖故事</p><p style="margin:12px 0 0;color:#817c99;font-size:14px;">记录身边值得被看见的人</p></section><section style="margin-top:24px;display:flex;gap:16px;align-items:center;"><section style="width:118px;height:118px;border-radius:59px;background:#d9d0f7;display:flex;align-items:center;justify-content:center;color:#7564b7;font-size:14px;">人物照片</section><section style="flex:1;"><p style="margin:0;font-size:21px;font-weight:700;">人物姓名</p><p style="margin:10px 0 0;font-size:15px;line-height:1.8;color:#686577;">一句话介绍人物身份、特点或与实习支教的故事关联。</p></section></section><section style="margin-top:24px;padding:20px;border-radius:10px;border:1px solid #e3ddf8;"><p style="margin:0;font-size:17px;line-height:2;color:#4d4a59;">“在这里放一段最能代表人物性格或情感的原话，让故事更有现场感。”</p></section><section style="margin-top:20px;padding:0 8px;"><p style="margin:0;font-size:16px;line-height:2;color:#4d4a59;">从一个具体场景开始，写人物做了什么、说了什么，以及这件事带来的变化。</p></section><section style="margin-top:24px;padding:18px;border-left:4px solid #7564b7;background:#faf9ff;"><p style="margin:0;font-size:16px;line-height:2;color:#4d4a59;">结尾可以写下这段相遇带来的启发，让人物故事自然收束。</p></section></section>`,
  },
]

const templateKey = () => `hebtu-xiumi-custom-templates-${backupUserId()}`
const allXiumiTemplates = computed(() => [...customXiumiTemplates.value, ...builtinXiumiTemplates])

const persistCustomXiumiTemplates = (templates: XiumiTemplate[]) => {
  if (!backupUserId()) { toast.error('未读取到账号，无法保存模板'); throw new Error('未读取到账号') }
  try {
    localStorage.setItem(templateKey(), JSON.stringify(templates))
    customXiumiTemplates.value = templates
  } catch (error) {
    toast.error('本机模板保存失败，请检查浏览器存储空间')
    throw error
  }
}

const loadCustomXiumiTemplates = () => {
  try {
    const saved = JSON.parse(localStorage.getItem(templateKey()) || '[]')
    if (!Array.isArray(saved)) return
    customXiumiTemplates.value = saved
      .filter((item): item is XiumiTemplate => Boolean(item?.id && item?.name && item?.content))
      .map(item => ({ ...item, isCustom: true }))
  } catch (error) {
    console.warn('读取本地秀米模板失败:', error)
  }
}

const isManagedArticleList = computed(() => {
  const roleCode = currentUser.value?.role_code
  return roleCode === 'ADMIN' || roleCode === 'SYSTEM_ADMIN' || roleCode === 'TEACHER' || roleCode === 'INSTRUCTOR'
})

const getArticleAuthorId = (row: ArticleInfo) => Number(row.author_id ?? row.authorId ?? 0)

const canEditArticle = (row: ArticleInfo) => {
  const currentUserId = Number(currentUser.value?.id || 0)
  return currentUserId > 0
    && getArticleAuthorId(row) === currentUserId
    && (row.status === 0 || row.status === 8 || row.status === 9)
}

const canWithdrawArticle = (row: ArticleInfo) => {
  const currentUserId = Number(currentUser.value?.id || 0)
  return currentUserId > 0
    && getArticleAuthorId(row) === currentUserId
    && isReviewingStatus(row.status)
}

const stringCategoryId = computed({
  get: () => form.value.category_id ? String(form.value.category_id) : undefined,
  set: (val: string | undefined) => form.value.category_id = val ? Number(val) : 0
})

const EDITOR_DOM_ID = 'submission-content-editor'

const uploadEditorImageBlob = async (blobInfo: { blob: () => Blob; filename: () => string }) => {
  const formData = new FormData()
  formData.append('file', blobInfo.blob(), blobInfo.filename())
  const result = await userContentApi.uploadArticleImage(formData)
  uploadedAssets.value.push({ url: result.url, file_name: result.file_name, file_size: result.file_size })
  return result.url
}

// TinyMCE 采用 HTML 直通配置：不清洗标签与内联样式，保证秀米排版（section 嵌套 + 内联样式 + SVG）原样保留。
// 危险内容由 sanitizeXiumiHtml 与后端内容检测负责过滤。
const editorConfig: Record<string, any> = {
  license_key: 'gpl',
  language: 'zh_CN',
  language_url: '/tinymce/langs/zh_CN.js',
  height: '100%',
  menubar: false,
  branding: false,
  promotion: false,
  statusbar: false,
  resize: false,
  toolbar_mode: 'wrap',
  plugins: 'lists advlist link autolink image table charmap emoticons searchreplace preview',
  toolbar: [
    'undo redo | blocks fontfamily fontsize | bold italic underline strikethrough removeformat | forecolor backcolor | blockquote bullist numlist',
    'alignleft aligncenter alignright alignjustify | link unlink image table | hr charmap emoticons | pastetext searchreplace preview',
  ],
  font_family_formats:
    "微软雅黑='Microsoft YaHei',sans-serif;宋体=SimSun,serif;黑体=SimHei,sans-serif;楷体=KaiTi,serif;仿宋=FangSong,serif;Arial=arial,helvetica,sans-serif;Times New Roman='times new roman',times,serif",
  font_size_formats: '12px 14px 15px 16px 18px 20px 24px 28px 32px 36px',
  block_formats: '正文=p; 标题 1=h1; 标题 2=h2; 标题 3=h3; 标题 4=h4; 预格式化=pre',
  valid_elements: '*[*]',
  valid_children: '+body[style]',
  invalid_elements: 'script,iframe,object,embed,form,link,meta,base',
  xss_sanitization: false,
  convert_urls: false,
  entity_encoding: 'raw',
  paste_data_images: true,
  paste_webkit_styles: 'all',
  paste_merge_formats: false,
  automatic_uploads: true,
  images_upload_handler: uploadEditorImageBlob,
  body_class: 'article-content',
  content_style: articleContentStyle,
}


const editorInstance = ref<any>(null)
const editorFallbackVisible = ref(false)
let editorReadyTimer: ReturnType<typeof window.setTimeout> | null = null
const startEditorFallbackTimer = () => {
  editorFallbackVisible.value = false
  if (editorReadyTimer) {
    window.clearTimeout(editorReadyTimer)
  }
  editorReadyTimer = window.setTimeout(() => {
    if (!editorInstance.value && currentView.value === 'edit') {
      editorFallbackVisible.value = true
    }
    editorReadyTimer = null
  }, 3500)
}

const onEditorReady = (_event: unknown, editor: any) => {
  editorFallbackVisible.value = false
  if (editorReadyTimer) {
    window.clearTimeout(editorReadyTimer)
    editorReadyTimer = null
  }
  editorInstance.value = editor
  editor.on?.('input keyup change undo redo', queueLocalBackup)
  editor.on?.('keydown', handleSaveShortcut)
  editor.on?.('remove', () => {
    if (editorInstance.value === editor) {
      editorInstance.value = null
    }
  })
  void syncEditorContent(form.value.content)
}

const syncEditorContent = async (html = form.value.content) => {
  await nextTick()
  const editor = editorInstance.value
  if (!editor?.setContent) return
  try {
    editor.setContent(html || '')
  } catch (error) {
    console.warn('同步富文本内容失败:', error)
  }
}

const getCleanEditorContent = () => editorInstance.value?.getContent?.() ?? form.value.content

type LocalSubmissionBackup = {
  version: 1
  articleId: number | null
  savedAt: number
  form: typeof form.value
  assets: UploadedAsset[]
}

const LOCAL_BACKUP_PREFIX = 'hebtu-submission-backup-v1-'
const makeDraftId = () => `new-${Array.from(crypto.getRandomValues(new Uint32Array(4))).join('-')}`
let localDraftId = makeDraftId()
const pendingLocalBackup = ref<LocalSubmissionBackup | null>(null)
const platformModified = ref('')
const LOCAL_BACKUP_MAX_AGE = 7 * 24 * 60 * 60 * 1000
let localBackupReady = false
let localBackupTimer: ReturnType<typeof setTimeout> | null = null

const backupUserId = () => Number(currentUser.value?.id || 0)
const backupKey = (articleId: number | null) => `${LOCAL_BACKUP_PREFIX}${backupUserId()}-${articleId ?? localDraftId}`

const clearLocalBackupTimer = () => {
  if (!localBackupTimer) return
  window.clearTimeout(localBackupTimer)
  localBackupTimer = null
}

const openLocalDraft = async (key: string) => {
  if (editorBusy.value) return
  opening.value = true
  localBackupReady = false
  try {
    if (!restoreLocalBackup(key, null)) {
      toast.error('无法读取本机备份，请刷新后重试')
      refreshLocalDrafts()
      return
    }
    pendingLocalBackup.value = null
    checkResult.value = null
    await nextTick()
  } finally {
    localBackupReady = true
    opening.value = false
  }
}

const removeLocalDraft = async (key: string) => {
  if (editorBusy.value || !localDrafts.value.some(item => item.key === key)) return
  try {
    await confirm('删除后无法恢复，确认删除这份本机备份吗？', '删除本机备份', {
      confirmButtonText: '删除', cancelButtonText: '取消',
    })
  } catch { return }
  try {
    localStorage.removeItem(key)
    refreshLocalDrafts()
  } catch { toast.error('删除本机备份失败，请重试') }
}

const showAllDrafts = () => {
  leaveEditor()
  if (currentView.value !== 'list') return
  filters.value = { keyword: '', category: ALL_FILTER_VALUE, startDate: '', endDate: '' }
  changeStatus('draft')
}

const clearLocalBackup = (articleId: number | null) => {
  if (!backupUserId()) return
  const active = articleId === currentArticleId.value
  if (active) clearLocalBackupTimer()
  const key = backupKey(articleId)
  try {
    localStorage.removeItem(key)
    refreshLocalDrafts()
  } catch (error) {
    console.warn('清理本机稿件备份失败:', error)
  }
  if (!active) return
  localBackupState.value = 'idle'
  localBackupSavedAt.value = null
}

const readLocalBackup = (key: string): LocalSubmissionBackup | null => {
  try {
    const raw = localStorage.getItem(key)
    if (!raw) return null
    const backup = JSON.parse(raw) as LocalSubmissionBackup
    if (backup.version !== 1 || !backup.form || !Number.isFinite(backup.savedAt)
      || Date.now() - backup.savedAt > LOCAL_BACKUP_MAX_AGE
      || backup.savedAt > Date.now() + 60_000) {
      localStorage.removeItem(key)
      return null
    }
    return backup
  } catch (error) {
    console.warn('读取本机稿件备份失败:', error)
    try { localStorage.removeItem(key) } catch { /* Storage is unavailable. */ }
    return null
  }
}

const refreshLocalDrafts = () => {
  localDrafts.value = []
  const prefix = `${LOCAL_BACKUP_PREFIX}${backupUserId()}-`
  if (!backupUserId()) return
  try {
    for (let index = localStorage.length - 1; index >= 0; index--) {
      const key = localStorage.key(index)
      if (!key?.startsWith(prefix)) continue
      const backup = readLocalBackup(key)
      if (backup && backup.articleId === null) {
        localDrafts.value.push({ key, title: backup.form.title, savedAt: backup.savedAt })
      }
    }
  } catch (error) {
    console.warn('清理过期稿件备份失败:', error)
  }
  localDrafts.value.sort((a, b) => b.savedAt - a.savedAt)
}

const persistLocalBackup = () => {
  localBackupTimer = null
  if (!localBackupReady || auditEditMode.value || currentView.value !== 'edit' || !backupUserId()) return
  const content = getCleanEditorContent()
  if (![form.value.title, form.value.summary, form.value.cover_url, content].some(value => value.trim())) {
    clearLocalBackup(currentArticleId.value)
    return
  }
  const savedAt = Date.now()
  const backup: LocalSubmissionBackup = {
    version: 1,
    articleId: currentArticleId.value,
    savedAt,
    form: { ...form.value, content },
    assets: uploadedAssets.value.map(asset => ({ ...asset })),
  }
  try {
    const key = backupKey(currentArticleId.value)
    localStorage.setItem(key, JSON.stringify(backup))
    localBackupSavedAt.value = savedAt
    localBackupState.value = 'saved'
  } catch (error) {
    console.warn('本机稿件备份失败:', error)
    localBackupState.value = 'failed'
  }
}

const queueLocalBackup = () => {
  if (!localBackupReady || opening.value || pendingLocalBackup.value || auditEditMode.value || currentView.value !== 'edit') return
  if (!backupUserId()) { localBackupState.value = 'failed'; return }
  clearLocalBackupTimer()
  localBackupState.value = 'pending'
  localBackupTimer = window.setTimeout(persistLocalBackup, 600)
}

const flushLocalBackup = () => {
  if (localBackupState.value !== 'pending' && localBackupState.value !== 'failed') return
  clearLocalBackupTimer()
  persistLocalBackup()
}

const restoreLocalBackup = (key: string, articleId: number | null) => {
  if (!backupUserId()) return false
  try {
    if (!key || !key.startsWith(`${LOCAL_BACKUP_PREFIX}${backupUserId()}-`)) return false
    const backup = readLocalBackup(key)
    if (!backup || backup.articleId !== articleId) return false
    if (articleId === null) localDraftId = key.slice(`${LOCAL_BACKUP_PREFIX}${backupUserId()}-`.length)
    currentArticleId.value = backup.articleId
    form.value = {
      team_id: Number(backup.form.team_id || currentUser.value?.team_id || 0),
      category_id: Number(backup.form.category_id || 0),
      title: String(backup.form.title || ''),
      summary: String(backup.form.summary || ''),
      content: String(backup.form.content || ''),
      cover_url: String(backup.form.cover_url || ''),
    }
    uploadedAssets.value = Array.isArray(backup.assets) ? backup.assets.filter(asset => asset?.url).map(asset => ({ ...asset })) : []
    localBackupSavedAt.value = backup.savedAt
    localBackupState.value = 'restored'
    currentView.value = 'edit'
    void syncEditorContent(form.value.content)
    return true
  } catch (error) {
    console.warn('恢复本机稿件备份失败:', error)
    return false
  }
}

const handleSaveShortcut = (event: KeyboardEvent) => {
  if (auditEditMode.value || currentView.value !== 'edit' || !(event.ctrlKey || event.metaKey)
    || event.key.toLowerCase() !== 's') return
  event.preventDefault()
  void saveDraft()
}

watch(form, queueLocalBackup, { deep: true })

const handlePageHide = () => {
  if (currentView.value === 'edit' && !auditEditMode.value) flushLocalBackup()
}

const blockingIssues = computed(() => checkResult.value?.issues || [])
const checkMessage = computed(() => {
  if (auditEditMode.value) return checkResult.value ? '以下为学生上次提交的 AI 初审记录，本次编辑并通过后继续人工审核。' : '暂无 AI 初审记录，本次编辑并通过后继续人工审核。'
  if (!checkResult.value) return '提交即自动启动 AI 初审，通过后进入人工审核，无需另行发起检测。'
  if (checkResult.value.passed) return '上次提交的 AI 初审已通过；修改后重新提交将再次检测。'
  return `上次 AI 初审命中 ${blockingIssues.value.length} 条规则，请按提示修改后重新提交。`
})

const plainContent = () => {
  const holder = document.createElement('div')
  holder.innerHTML = getCleanEditorContent()
  return holder.textContent?.replace(/\u00a0/g, ' ').trim() || ''
}

const handleCoverChange = async (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  await uploadCoverFile(file)
  input.value = ''
}

const openCoverPicker = () => {
  if (!coverInputRef.value) {
    toast.error('封面上传控件未就绪，请刷新页面后重试')
    return
  }
  coverInputRef.value.click()
}

const uploadCoverFile = async (file: File) => {
  coverUploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', file)
    const result = await userContentApi.uploadArticleCover(formData)
    form.value.cover_url = result.url
    toast.success('封面已上传')
  } finally {
    coverUploading.value = false
  }
}

const handleCoverPaste = async (event: ClipboardEvent) => {
  const file = Array.from(event.clipboardData?.items || [])
    .find(item => item.kind === 'file' && item.type.startsWith('image/'))
    ?.getAsFile()
  if (!file) return
  event.preventDefault()
  await uploadCoverFile(file)
}

const collectAssets = (): ArticleAssetRequest[] => {
  const urls = Array.from(new Set(uploadedAssets.value.map(asset => asset.url)))
  const contentUrls = new Set<string>()
  const holder = document.createElement('div')
  holder.innerHTML = getCleanEditorContent()
  holder.querySelectorAll('img').forEach(img => {
    const src = img.getAttribute('src')
    if (src) contentUrls.add(src)
  })
  return urls
    .filter(url => contentUrls.has(url))
    .map((url, index) => {
      const asset = uploadedAssets.value.find(item => item.url === url)
      return {
        asset_type: 1,
        url,
        file_name: asset?.file_name,
        file_size: asset?.file_size,
        sort_no: index,
      }
    })
}

const validateForm = (requireCover = true) => {
  const title = form.value.title.trim()
  if (requireCover && !title) {
    toast.warning('请填写标题')
    return false
  }
  if (Array.from(title).length > MAX_TITLE_LENGTH) {
    toast.warning(`标题最多${MAX_TITLE_LENGTH}个字`)
    return false
  }
  if (requireCover && !form.value.category_id) {
    toast.warning('请选择投稿类别')
    return false
  }
  if (requireCover && !form.value.cover_url.trim()) {
    toast.warning('请上传封面图')
    return false
  }
  const cleanContent = getCleanEditorContent()
  if (!requireCover && !title && !form.value.summary.trim() && !form.value.cover_url.trim() && !cleanContent.trim()) {
    toast.warning('请先填写草稿内容')
    return false
  }
  if (requireCover && !plainContent()) {
    toast.warning('请填写正文内容')
    return false
  }
  return true
}

const validateXiumiEntry = () => {
  if (!form.value.category_id) {
    toast.warning('请先选择投稿类别')
    return false
  }
  return true
}

const buildPayload = (isSubmit: boolean, overrides: Partial<typeof form.value> = {}) => ({
  id: currentArticleId.value,
  title: overrides.title ?? form.value.title,
  summary: overrides.summary ?? form.value.summary,
  content: overrides.content ?? getCleanEditorContent(),
  category_id: (overrides.category_id ?? form.value.category_id) || null,
  type: 1,
  cover_url: overrides.cover_url ?? form.value.cover_url,
  is_submit: isSubmit,
  assets: collectAssets(),
})

const saveDraft = async () => {
  if (editorBusy.value || pendingLocalBackup.value) return
  if (!validateForm(false)) return
  saving.value = true
  let serverSaved = false
  try {
    const previousArticleId = currentArticleId.value
    flushLocalBackup()
    const result = currentArticleId.value
      ? await userContentApi.updateArticle(currentArticleId.value, buildPayload(false)).then(() => ({ id: currentArticleId.value! }))
      : await userContentApi.saveArticle(buildPayload(false))
    if (!result?.id) throw new Error('保存结果缺少稿件编号')
    clearLocalBackup(previousArticleId)
    currentArticleId.value = result.id
    serverSaved = true
    toast.success('草稿已保存')
    await Promise.all([loadDrafts(), loadMineArticles()]).catch(error => {
      console.warn('草稿已保存，但列表刷新失败:', error)
    })
  } catch (error) {
    if (!serverSaved) flushLocalBackup()
    toast.error(error instanceof Error && error.name !== 'AxiosError' ? error.message : '平台保存失败，请重试')
  } finally {
    saving.value = false
  }
}

const openXiumiEditor = async () => {
  window.open('https://xiumi.us/', '_blank', 'noopener,noreferrer')
}

const openXiumiImport = () => {
  xiumiImportHtml.value = ''
  xiumiImportOpen.value = true
}

const handleXiumiHtmlPaste = (event: ClipboardEvent) => {
  const clipboard = event.clipboardData
  if (!clipboard) return
  xiumiImportHtml.value = clipboard.getData('text/html') || clipboard.getData('text/plain')
}

const applyXiumiLayout = async (html: string, confirmOverwrite = true) => {
  const content = sanitizeXiumiHtml(html)
  if (!content) {
    toast.warning('请先粘贴秀米 HTML 内容')
    return false
  }
  if (confirmOverwrite && getCleanEditorContent().trim()) {
    try {
      await confirm('导入秀米排版会替换当前正文，是否继续？', '导入秀米排版', {
        confirmButtonText: '替换正文',
        cancelButtonText: '取消',
      })
    } catch {
      return false
    }
  }

  form.value.content = content
  xiumiImportOpen.value = false
  await syncEditorContent(content)
  toast.success('秀米排版已导入当前正文编辑器')
  return true
}

const importPastedXiumiLayout = async () => {
  await applyXiumiLayout(xiumiImportHtml.value)
}

const importXiumiLayout = async () => {
  const content = xiumiImportPreview.value
  if (!content) {
    toast.warning('请先粘贴秀米 HTML 内容')
    return
  }

  try {
    const name = (await prompt('请输入模板名称', '保存为我的模板', {
      confirmButtonText: '保存模板',
      inputPattern: /\S+/,
      inputErrorMessage: '模板名称不能为空',
    })).trim()
    if (!name) return

    const template = {
      id: `custom-${Date.now()}`,
      name,
      description: '从秀米手动导入',
      content,
      isCustom: true,
    }
    persistCustomXiumiTemplates([template, ...customXiumiTemplates.value])
    xiumiImportHtml.value = ''
    xiumiImportOpen.value = false
    xiumiTemplateOpen.value = true
    toast.success('已保存到我的模板')
  } catch {
    // The user closed the template naming dialog.
  }
}

const useXiumiTemplate = async (template: XiumiTemplate) => {
  const hasContent = Boolean(getCleanEditorContent().trim())
  if (hasContent) {
    try {
      await confirm('使用模板会覆盖当前正文，是否继续？', '使用排版模板', {
        confirmButtonText: '继续使用',
        cancelButtonText: '取消',
      })
    } catch {
      return
    }
  }
  await applyXiumiLayout(template.content, false)
  xiumiTemplateOpen.value = false
}

const deleteXiumiTemplate = async (template: XiumiTemplate) => {
  if (!template.isCustom) return
  try {
    await confirm(`确认删除模板“${template.name}”吗？`, '删除我的模板', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
    persistCustomXiumiTemplates(customXiumiTemplates.value.filter(item => item.id !== template.id))
    toast.success('模板已删除')
  } catch {
    // cancelled
  }
}

const importXiumiFromClipboard = async () => {
  try {
    if (!navigator.clipboard?.read) {
      toast.warning('当前浏览器不支持直接读取排版，请使用手动导入')
      openXiumiImport()
      return
    }

    const items = await navigator.clipboard.read()
    for (const item of items) {
      if (!item.types.includes('text/html')) continue
      const html = await (await item.getType('text/html')).text()
      await applyXiumiLayout(html)
      return
    }

    toast.warning('剪贴板中没有找到秀米排版，请先在秀米复制正文内容')
  } catch (error) {
    console.warn('读取秀米剪贴板失败:', error)
    toast.warning('浏览器未允许读取剪贴板，请使用手动导入')
    openXiumiImport()
  }
}

const submit = async () => {
  if (editorBusy.value || pendingLocalBackup.value) return
  if (!validateForm()) return
  flushLocalBackup()
  const wasNew = !currentArticleId.value
  saving.value = true
  try {
    if (auditEditMode.value && auditArticleId.value) {
      await adminContentApi.processAudit({
        article_id: auditArticleId.value,
        action: 1,
        comment: '审核人使用投稿编辑器修改稿件后通过',
        notify_related_auditors: true,
        edited_article: {
          title: form.value.title.trim(),
          summary: form.value.summary,
          content: getCleanEditorContent(),
          category_id: form.value.category_id,
          type: 1,
          cover_url: form.value.cover_url,
        },
      })
      toast.success('修改已保存，稿件已通过本级审核')
      window.dispatchEvent(new Event('audit-todos-change'))
      await router.replace({ name: 'AdminAuditDetail', params: { id: auditArticleId.value } })
      return
    }
    if (currentArticleId.value) {
      await userContentApi.updateArticle(currentArticleId.value, buildPayload(true))
    } else {
      const saved = await userContentApi.saveArticle(buildPayload(true))
      currentArticleId.value = saved.id
    }
    clearLocalBackup(currentArticleId.value)
    if (wasNew) clearLocalBackup(null)
    toast.success(SUBMIT_SUCCESS_MESSAGE)
    returnToSubmissionListAfterSubmit()
  } finally {
    saving.value = false
  }
}

const submitDraft = async (row: ArticleInfo) => {
  if (editorBusy.value || pendingLocalBackup.value) return
  if (currentArticleId.value === row.id) {
    await submit()
    return
  }
  flushLocalBackup()
  if (localBackupState.value === 'failed') { toast.error('备份失败，请先保存当前稿件'); return }
  if (readLocalBackup(backupKey(row.id))) {
    toast.warning('这份草稿还有本机备份，请先打开核对版本再提交')
    return
  }
  if (Array.from(row.title.trim()).length > MAX_TITLE_LENGTH) {
    toast.warning(`标题最多${MAX_TITLE_LENGTH}个字，请编辑后再提交`)
    return
  }
  try {
    await confirm('确认以当前个人账号提交这篇草稿，并自动启动 AI 初审吗？', '提交草稿', {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
    })
  } catch { return }
  saving.value = true
  try {
    await userContentApi.submitArticle(row.id)
    toast.success(SUBMIT_SUCCESS_MESSAGE)
    await refreshSubmissionLists()
  } catch (error) {
    toast.error(error instanceof Error ? error.message : '提交失败，请打开草稿核对内容')
  } finally {
    saving.value = false
  }
}

const editDraft = async (row: Pick<ArticleInfo, 'id'>) => {
  if (editorBusy.value || (pendingLocalBackup.value && currentView.value === 'edit')) return
  if (!row.id) { toast.error('缺少稿件编号，无法打开'); return }
  if (currentView.value === 'edit') {
    flushLocalBackup()
    if (localBackupState.value === 'failed') { toast.error('备份失败，请先保存草稿'); return }
  }
  try {
    await loadEditingArticle(row.id)
    currentView.value = 'edit'
  } catch (error) {
    if (restoreLocalBackup(backupKey(row.id), row.id)) {
      checkResult.value = null
      toast.warning('平台草稿读取失败，已打开本机备份，请核对内容')
    } else {
      toast.error(error instanceof Error ? error.message : '加载草稿失败，请稍后重试')
    }
  }
}

const onStartDateFilterChange = () => {
  if (filters.value.startDate > latestSelectableDate) {
    filters.value.startDate = latestSelectableDate
  }
  if (!filters.value.endDate || filters.value.startDate > filters.value.endDate) {
    filters.value.endDate = filters.value.startDate
  }
  void loadMineArticles(1)
}

const onEndDateFilterChange = () => {
  if (filters.value.endDate > latestSelectableDate) {
    filters.value.endDate = latestSelectableDate
  }
  if (!filters.value.startDate || filters.value.endDate < filters.value.startDate) {
    filters.value.startDate = filters.value.endDate
  }
  void loadMineArticles(1)
}

const loadLatestAiReviewResult = async (articleId: number) => {
  try {
    const history = auditEditMode.value && articleId === auditArticleId.value
      ? await adminContentApi.auditRecords({ page_no: 1, page_size: 20, article_id: articleId })
      : await userContentApi.auditRecords(articleId, { page_no: 1, page_size: 20 })
    checkResult.value = history.items.find(record => record.ai_review_result)?.ai_review_result ?? null
  } catch (error) {
    console.warn('读取 AI 审核结果失败:', error)
    checkResult.value = null
  }
}

const restorePendingLocalBackup = () => {
  if (!pendingLocalBackup.value || currentArticleId.value == null) return
  const key = backupKey(currentArticleId.value)
  if (restoreLocalBackup(key, currentArticleId.value)) pendingLocalBackup.value = null
  else toast.error('备份已失效，请继续使用平台版本')
}

const loadEditingArticle = async (articleId: number) => {
  if (editorBusy.value) return
  opening.value = true
  localBackupReady = false
  clearLocalBackupTimer()
  try {
    const article = auditEditMode.value && articleId === auditArticleId.value
      ? await adminContentApi.article(articleId)
      : await userContentApi.article(articleId)
    pendingLocalBackup.value = null
    localBackupSavedAt.value = null
    localBackupState.value = 'idle'
    currentArticleId.value = article.id
    form.value = {
      team_id: Number(article.team_id || currentUser.value?.team_id || 0),
      category_id: Number(article.category_id || 0),
      title: article.title || '',
      summary: article.summary || '',
      content: article.content || '',
      cover_url: article.cover_url || '',
    }
    uploadedAssets.value = (article.assets || [])
      .filter(asset => asset.asset_type === 1 && asset.url)
      .map(asset => ({
        url: asset.url,
        file_name: asset.file_name || undefined,
        file_size: asset.file_size || undefined,
    }))
    await syncEditorContent(form.value.content)
    await loadLatestAiReviewResult(articleId)
    if (!auditEditMode.value && backupUserId()) {
      const backup = readLocalBackup(backupKey(articleId))
      if (backup && backup.articleId === articleId) {
        platformModified.value = article.gmt_modified ? formatDateTime(article.gmt_modified) : ''
        pendingLocalBackup.value = backup
      }
    }
  } finally {
    localBackupReady = true
    opening.value = false
  }
}

const handleRowClick = async (row: ArticleInfo) => {
  if (canEditArticle(row)) {
    await editDraft(row)
  } else if (isManagedArticleList.value) {
    router.push({ name: 'AdminAuditDetail', params: { id: row.id } })
  } else {
    router.push(`/web/articles/${row.id}`)
  }
}

watch(currentView, (view) => {
  if (view === 'edit' && !editorInstance.value) {
    startEditorFallbackTimer()
  }
  if (view === 'list') {
    editorFallbackVisible.value = false
  }
})

const deleteDraft = async (draft: ArticleInfo | number) => {
  const id = typeof draft === 'number' ? draft : draft.id
  if (!id) {
    toast.error('缺少草稿 ID，无法删除')
    return
  }
  try {
    await confirm('确认删除该草稿吗？', '删除草稿', {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
    })
    await userContentApi.deleteDraft(id)
    toast.success('草稿已删除')
    clearLocalBackup(id)
    if (currentArticleId.value === id) {
      await resetForm()
    }
    await loadDrafts()
    await loadMineArticles()
  } catch (err) {
    if (err !== 'cancel') {
      console.error('删除草稿失败:', err)
      toast.error(err instanceof Error ? err.message : '删除草稿失败，请稍后重试')
    }
  }
}

const handleDeleteMyArticle = async (row: ArticleInfo) => {
  try {
    await confirm('确认删除该稿件吗？删除后不可恢复。', '删除稿件', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
    })
    await userContentApi.deleteMineArticle(row.id)
    toast.success('稿件已删除')
    clearLocalBackup(row.id)
    if (currentArticleId.value === row.id) {
      await resetForm()
    }
    await loadDrafts()
    await loadMineArticles()
  } catch (err) {
    if (err !== 'cancel') {
      console.error('删除稿件失败:', err)
      toast.error(err instanceof Error ? err.message : '删除失败，请稍后重试')
    }
  }
}

const handleWithdrawArticle = async (row: ArticleInfo) => {
  try {
    await confirm('确认撤销该稿件吗？撤回后将回到草稿箱。', '撤销稿件', {
      confirmButtonText: '确认撤销',
      cancelButtonText: '取消',
    })
    await userContentApi.withdrawArticle(row.id)
    toast.success('稿件已撤回至草稿箱')
    if (currentArticleId.value === row.id) {
      await resetForm()
    }
    await loadDrafts()
    await loadMineArticles()
  } catch (err) {
    if (err !== 'cancel') {
      console.error('撤回稿件失败:', err)
      toast.error(err instanceof Error ? err.message : '撤回失败，请稍后重试')
    }
  }
}

const resetForm = async () => {
  pendingLocalBackup.value = null
  localBackupReady = false
  clearLocalBackupTimer()
  currentArticleId.value = null
  localDraftId = makeDraftId()
  form.value = {
    team_id: Number(currentUser.value?.team_id || 0),
    category_id: 0,
    title: '',
    summary: '',
    content: '',
    cover_url: '',
  }
  uploadedAssets.value = []
  checkResult.value = null
  await syncEditorContent('')
  localBackupState.value = 'idle'
  localBackupSavedAt.value = null
  localBackupReady = true
}

const startNewSubmission = async () => {
  if (editorBusy.value) return
  await resetForm()
  currentView.value = 'edit'
}

const leaveEditor = () => {
  if (editorBusy.value) return
  if (auditEditMode.value && auditArticleId.value) {
    void router.push({ name: 'AdminAuditDetail', params: { id: auditArticleId.value } })
    return
  }
  flushLocalBackup()
  if (localBackupState.value === 'failed') { toast.error('备份失败，请先保存草稿'); return }
  pendingLocalBackup.value = null
  refreshLocalDrafts()
  currentView.value = 'list'
}

const refreshSubmissionLists = async () => {
  await Promise.all([
    loadDrafts(),
    loadMineArticles(1),
  ])
}

const returnToSubmissionListAfterSubmit = () => {
  void resetForm()
  activeStatus.value = 'all'
  currentView.value = 'list'
  void nextTick(() => {
    void refreshSubmissionLists().catch(error => {
      console.error('刷新投稿列表失败:', error)
    })
  })
}

const openPreview = () => {
  const rawContent = getCleanEditorContent()
  if (!rawContent.trim()) {
    toast.warning('请先填写正文内容')
    return
  }
  const content = sanitizeXiumiHtml(rawContent)
  if (!content) {
    toast.warning('当前正文无法生成预览，请检查内容后重试')
    return
  }
  previewBookmark = editorInstance.value?.selection?.getBookmark?.(2, true) ?? null
  const escapeHtml = (value: string) => value.replace(/[&<>"']/g, character => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
  })[character] || character)
  const safeTitle = escapeHtml(form.value.title.trim() || '未命名稿件')
  const safeSummary = escapeHtml(form.value.summary.trim())
  const safeCover = escapeHtml(form.value.cover_url.trim())
  const cover = safeCover ? `<img class="cover" src="${safeCover}" alt="稿件封面">` : ''
  const summary = safeSummary ? `<p class="summary">${safeSummary}</p>` : ''
  previewDocument.value = createArticleDocument(content, `${cover}<h1>${safeTitle}</h1>${summary}`)
  previewOpen.value = true
}

watch(previewOpen, async (isOpen) => {
  if (isOpen) return
  previewDocument.value = ''
  await nextTick()
  if (editorInstance.value && previewBookmark) {
    editorInstance.value.focus?.()
    editorInstance.value.selection?.moveToBookmark?.(previewBookmark)
  }
  previewBookmark = null
})

  const getStatusTone = (status?: number) => {
      if (status === 0) return 'yellow'
      if (status === 10) return 'purple'
      if (isReviewingStatus(status)) return 'blue'
      if (status === 6) return 'cyan'
      if (status === 7) return 'green' // Published
      if (status === 8 || status === 9) return 'red' // Returned, Rejected
      return ''
    }

    const getStatusText = (status?: number) => {
      if (status === 0) return '草稿'
      if (status === 10) return 'AI 初审中'
      if (status === 1) return '分队宣传员审核中'
      if (status === 2) return '驻县教师审核中'
      if (status === 3) return '中心宣传员审核中'
      if (status === 4) return '新闻宣传负责人审核中'
      if (status === 5) return '中心负责人审核中'
      if (status === 6) return '审核通过'
      if (status === 7) return '已发布'
      if (status === 8) return '已退回'
      if (status === 9) return '已驳回'
      return '未知'
    }

  const isReviewingStatus = (status?: number) => Number(status || 0) >= 1 && Number(status || 0) <= 5

const loadMineArticles = async (pageNo = page.value.page_no) => {
  const requestVersion = ++mineRequestVersion
  mineLoading.value = true
  mineError.value = ''
  try {
    const params: Record<string, any> = { 
      page_no: pageNo, 
      page_size: page.value.page_size 
    }
    
    if (filters.value.keyword) params.keyword = filters.value.keyword
    if (filters.value.category !== ALL_FILTER_VALUE) params.category_id = filters.value.category
    if (filters.value.startDate) params.start_date = filters.value.startDate
    if (filters.value.endDate) params.end_date = filters.value.endDate

      if (activeStatus.value === 'pending') params.status = -1
      else if (activeStatus.value === 'approved') params.status = 6
      else if (activeStatus.value === 'published') params.status = 7
      else if (activeStatus.value === 'draft') params.status = 0
      else if (activeStatus.value === 'returned') params.status = 8
      else if (activeStatus.value === 'rejected') params.status = 9

    const result = isManagedArticleList.value && activeStatus.value !== 'draft'
      ? await adminContentApi.articles(params)
      : await userContentApi.mine(params)
    if (requestVersion !== mineRequestVersion) return
    page.value = result
    myArticles.value = result.items
    jumpPage.value = result.page_no
  } catch (error) {
    if (requestVersion === mineRequestVersion) mineError.value = error instanceof Error ? error.message : '投稿列表加载失败，请重试'
  } finally {
    if (requestVersion === mineRequestVersion) mineLoading.value = false
  }
}

const loadDrafts = async () => {
  draftLoading.value = true
  try {
    const result = await userContentApi.drafts({ page_no: 1, page_size: 20 })
    drafts.value = result.items
    draftTotal.value = result.total
    draftsError.value = false
  } catch {
    draftsError.value = true
  } finally {
    draftLoading.value = false
  }
}

const handleWindowFocus = async () => {
  if (!editorBusy.value && xiumiOpened.value && currentArticleId.value) {
    await loadEditingArticle(currentArticleId.value)
    toast.success('已从秀米同步最新内容')
    xiumiOpened.value = false
  }
}

onMounted(async () => {
  opening.value = true
  window.addEventListener('focus', handleWindowFocus)
  window.addEventListener('pagehide', handlePageHide)
  document.addEventListener('keydown', handleSaveShortcut)
  const [user, categoryList] = await Promise.all([
    userAuthApi.me().catch(() => null),
    userContentApi.categories().catch(() => []),
  ])
  currentUser.value = user
  if (user) loadCustomXiumiTemplates()
  categories.value = categoryList
  refreshLocalDrafts()
  await resetForm()
  opening.value = false
  if (auditEditMode.value && auditArticleId.value) {
    await loadEditingArticle(auditArticleId.value)
    currentView.value = 'edit'
    startEditorFallbackTimer()
    return
  }
  void loadDrafts()
  void loadMineArticles()
  const articleId = Number(route.query.article_id)
  if (Number.isFinite(articleId) && articleId > 0) {
    await editDraft({ id: articleId })
  }
})

onUnmounted(() => {
  handlePageHide()
  clearLocalBackupTimer()
  mineRequestVersion++
  window.removeEventListener('focus', handleWindowFocus)
  window.removeEventListener('pagehide', handlePageHide)
  document.removeEventListener('keydown', handleSaveShortcut)
  if (editorReadyTimer) {
    window.clearTimeout(editorReadyTimer)
    editorReadyTimer = null
  }
})
</script>

<style scoped lang="scss">
.submission-center {
  .date-filter-control {
    position: relative;
    width: 120px;
    height: 38px;
    display: inline-flex;
    align-items: center;
    border: 1px solid hsl(var(--input));
    border-radius: 6px;
    background: hsl(var(--background));
    overflow: hidden;
    cursor: pointer;

    &:focus-within {
      border-color: #22c55e;
      box-shadow: 0 0 0 2px rgba(34, 197, 94, 0.18);
    }
  }

  .date-filter-value {
    width: 100%;
    padding: 0 12px;
    color: #111827;
    font-size: 14px;
    line-height: 38px;
    pointer-events: none;
    white-space: nowrap;
  }

  .date-filter-native {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    border: 0;
    opacity: 0;
    cursor: pointer;

    &::-webkit-calendar-picker-indicator {
      position: absolute;
      inset: 0;
      width: 100%;
      height: 100%;
      cursor: pointer;
    }
  }

  .manuscript-cell {
    display: flex;
    gap: 16px;
    align-items: flex-start;

    .cover-fallback { display: grid; place-items: center; background: #f1f5f9; color: #64748b; font-size: 13px; }
    img, .cover-fallback {
      width: 140px;
      height: 84px;
      border-radius: 8px;
      object-fit: cover;
      flex-shrink: 0;
      border: 1px solid #f3f4f6;
    }

    strong {
      display: block;
      color: #111827;
      font-size: 15px;
      font-weight: 600;
    }

    p {
      max-width: 240px;
      margin: 12px 0 0;
      overflow: hidden;
      color: #6b7280;
      font-size: 13px;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .team-author {
    display: grid;
    gap: 8px;

    span {
      color: #374151;
      font-weight: 500;
    }

    small {
      color: #6b7280;
      font-size: 13px;
    }
  }

  .type-chip,
  .status-chip {
    display: inline-flex;
    align-items: center;
    height: 26px;
    padding: 0 10px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 700;
    white-space: nowrap;
  }

  .type-chip.green,
  .status-chip.green {
    background: #daf9e6;
    color: #16a34a;
  }

  .type-chip.blue,
  .status-chip.blue {
    background: #e4f2ff;
    color: #1687e8;
  }

  .type-chip.yellow,
  .status-chip.yellow {
    background: #fff3dc;
    color: #f08a00;
  }

  .type-chip.red,
  .status-chip.red {
    background: #ffe5e8;
    color: #f0444f;
  }

  .status-chip.orange {
    background: #fff1d9;
    color: #f09600;
  }

  .status-chip.purple {
    background: #f1eaff;
    color: #7c50e8;
  }

  .submission-editor-shell {
    display: flex;
    height: calc(100vh - 44px);
    min-height: 0;
    flex-direction: column;
    gap: 12px;
    overflow: hidden;
  }

  .submission-editor-back {
    flex: 0 0 auto;
  }

  .submission-editor-columns {
    min-height: 0;
    flex: 1 1 auto;
  }

  .submission-editor-main {
    min-height: 0;
    overflow: hidden;
  }

  .submission-editor-sidebar {
    min-height: 0;
    padding-right: 6px;
    overflow-y: auto;
    overscroll-behavior: contain;
    scrollbar-width: none;

    &::-webkit-scrollbar {
      display: none;
    }
  }

  .rich-editor {
    position: relative;
    z-index: 0;
    isolation: isolate;
    overflow: hidden;
    border: 1px solid #dcdfe6;
    background: #fff;
  }

  .editor-surface {
    /* TinyMCE 外观与页面卡片风格对齐 */
    :deep(.tox-tinymce) {
      height: 100% !important;
      border: 0;
      border-radius: 0;
    }

    :deep(.tox .tox-toolbar-overlord),
    :deep(.tox .tox-toolbar__primary) {
      background: #f8f9fa;
    }

    :deep(.tox .tox-toolbar__group) {
      padding: 0 6px;
    }

    :deep(.tox:not(.tox-tinymce-inline) .tox-editor-header) {
      border-bottom: 1px solid #dcdfe6;
      box-shadow: none;
      padding: 2px 0;
    }
  }

  .editor-surface-hidden {
    display: none;
  }

  .editor-fallback-wrap {
    display: flex;
    flex-direction: column;
    padding: 12px;
    background: #fff;
  }

  .editor-fallback-alert {
    margin-bottom: 10px;
    padding: 10px 12px;
    border: 1px solid #fde68a;
    border-radius: 8px;
    background: #fffbeb;
    color: #92400e;
    font-size: 13px;
    line-height: 1.5;
  }

  .editor-fallback-textarea {
    width: 100%;
    min-height: 0;
    flex: 1 1 auto;
    padding: 14px 16px;
    border: 1px solid #dcdfe6;
    border-radius: 10px;
    outline: none;
    color: #111827;
    font-size: 15px;
    line-height: 1.75;
    resize: vertical;

    &:focus {
      border-color: var(--primary-color);
      box-shadow: 0 0 0 3px var(--primary-color-light);
    }
  }

  .side-card {
    margin-bottom: 20px;
    padding: 22px;
    border-radius: 12px;
    background: #fff;

    h3 {
      display: flex;
      gap: 6px;
      align-items: center;
      margin: 0;
      font-size: 16px;
    }
  }

  .xiumi-tools-card {
    margin-bottom: 12px;
    padding: 14px;
  }

  .cat-item {
    display: flex;
    min-height: 70px;
    flex-direction: column;
    gap: 8px;
    align-items: center;
    justify-content: center;
    padding: 8px;
    border-radius: 8px;
    background: #f8fafc;
    color: #606266;
    cursor: pointer;
    transition: all 0.2s ease;

    &:hover { background: #eef2f7; }

    &.border-primary {
      border-color: var(--primary-color);
      color: var(--primary-color);
    }

    span {
      max-width: 100%;
      overflow-wrap: anywhere;
      font-size: 12px;
      line-height: 1.3;
      text-align: center;
    }
  }
}

@media (max-width: 1023px) {
  .submission-center {
    .submission-editor-shell {
      height: auto;
      overflow: visible;
    }

    .submission-editor-columns {
      display: block;
    }

    .submission-editor-main {
      height: 640px;
      margin-bottom: 24px;
    }

    .submission-editor-sidebar {
      padding-right: 0;
      overflow: visible;
    }
  }
}

@media (max-width: 768px) {
  .submission-center {
    .submission-editor-main {
      height: 520px;
    }

    .editor-surface {
      min-height: 0;
      padding: 0;
    }
  }
}
</style>
