<template>
  <div class="content-ops">
    <page-header title="内容运营" subtitle="管理投稿分类、评论审核与外部同步任务" />

    <Tabs v-model="activeTab" @update:model-value="loadActiveTab" class="ops-tabs">
        <TabsList class="tabs-list">
          <TabsTrigger value="categories">投稿分类</TabsTrigger>
          <TabsTrigger value="comments">评论审核</TabsTrigger>
          <TabsTrigger value="sync">同步任务</TabsTrigger>
        </TabsList>

        <TabsContent value="categories" class="tabs-content">
          <div class="flex items-center justify-between mb-4 mt-6">
            <div class="flex flex-wrap items-center gap-2">
              <h2 class="text-lg font-bold text-gray-900">分类列表</h2>
            </div>
            <div class="flex items-center gap-2">
              <Button class="h-[38px]" @click="openCategoryEditor()">
                <Plus class="w-4 h-4 mr-1" />新增分类
              </Button>
            </div>
          </div>
          
          <div class="bg-white border rounded-[10px] shadow-[0_10px_26px_rgba(15,23,42,0.03)] overflow-hidden">
            <LoadingWrapper :loading="loading">
              <table class="w-full text-sm text-gray-700">
                <thead class="bg-[#fbfcfd] border-b text-center font-bold text-gray-900">
                  <tr>
                    <th class="py-4 px-4 w-[5%]"></th>
                    <th class="py-4 px-6 text-left w-[15%]">分类名称</th>
                    <th class="py-4 px-4 w-[25%]">说明</th>
                    <th class="py-4 px-4 w-[25%]">写作提示</th>
                    <th class="py-4 px-4 w-[10%]">状态</th>
                    <th class="py-4 px-4 w-[20%]">操作</th>
                  </tr>
                </thead>
                <draggable 
                  v-model="draggableCategories" 
                  tag="tbody" 
                  item-key="id" 
                  handle=".drag-handle" 
                  ghost-class="bg-gray-100" 
                  animation="200"
                  @end="onCategoryDragEnd"
                >
                  <template #item="{ element: item }">
                    <tr class="border-b hover:bg-[#f9fafb] transition-colors text-center">
                      <td class="py-4 px-4">
                        <GripVertical class="w-5 h-5 mx-auto text-gray-400 cursor-move drag-handle" />
                      </td>
                      <td class="py-4 px-6 text-left font-medium">{{ item.category_name }}</td>
                      <td class="py-4 px-4 text-left max-w-[220px] truncate" :title="item.description || undefined">{{ item.description || '-' }}</td>
                      <td class="py-4 px-4 text-left max-w-[260px] truncate" :title="item.writing_tip || undefined">{{ item.writing_tip || '-' }}</td>
                      <td class="py-4 px-4">
                        <span
                          class="inline-flex items-center h-[26px] px-[10px] rounded-full text-xs font-bold"
                          :class="item.status === 1 ? 'bg-[#daf9e6] text-[#16a34a]' : 'bg-[#fff1d9] text-[#f09600]'"
                        >
                          {{ item.status === 1 ? '已启用' : '已停用' }}
                        </span>
                      </td>
                        <td class="py-4 px-4">
                          <div class="flex justify-center gap-2">
                            <Button variant="outline" size="icon-sm" :title="item.status === 1 ? '禁用' : '启用'" @click="toggleCategoryStatus(item)">
                              <Power class="w-4 h-4" :class="item.status === 1 ? 'text-red-600' : 'text-green-600'" />
                            </Button>
                            <Button variant="outline" size="icon-sm" title="编辑" @click="openCategoryEditor(item)">
                              <Pencil class="w-4 h-4" />
                            </Button>
                            <Button variant="outline" size="icon-sm" class="border-red-200 text-red-600 hover:bg-red-50 hover:text-red-700" title="删除" @click="deleteCategory(item.id)">
                              <Trash2 class="w-4 h-4" />
                            </Button>
                          </div>
                        </td>
                    </tr>
                  </template>
                  <template #footer>
                    <tr v-if="!draggableCategories.length">
                      <td colspan="6" class="py-12 text-center text-muted-foreground">暂无数据</td>
                    </tr>
                  </template>
                </draggable>
              </table>

              <div class="flex items-center justify-between p-4 border-t bg-white">
                <div class="text-sm text-muted-foreground min-w-[120px]">
                  共 {{ categories.length }} 条
                </div>
                <div class="flex-1 flex items-center justify-center gap-2">
                  <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changeCategoryPage(categoryPageNo - 1)" :disabled="categoryPageNo <= 1">
                    <ChevronLeft class="w-4 h-4" />
                  </Button>
                  <span class="text-sm text-muted-foreground whitespace-nowrap">第</span>
                  <Input 
                    v-model="categoryJumpPage" 
                    class="w-14 h-8 text-center px-1" 
                    @keyup.enter="handleCategoryJumpPage" 
                    @blur="handleCategoryJumpPage" 
                  />
                  <span class="text-sm text-muted-foreground whitespace-nowrap">页 / 共 {{ categoryTotalPages }} 页</span>
                  <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changeCategoryPage(categoryPageNo + 1)" :disabled="categoryPageNo >= categoryTotalPages">
                    <ChevronRight class="w-4 h-4" />
                  </Button>
                </div>
                <div class="flex items-center space-x-2 min-w-[120px] justify-end">
                  <span class="text-sm text-muted-foreground">显示条数</span>
                  <Select :model-value="String(categoryPageSize)" @update:model-value="onCategoryPageSizeChange">
                    <SelectTrigger class="w-[100px] h-8">
                      <SelectValue placeholder="10条/页" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem :value="'10'">10条/页</SelectItem>
                      <SelectItem :value="'20'">20条/页</SelectItem>
                      <SelectItem :value="'50'">50条/页</SelectItem>
                    </SelectContent>
                  </Select>
                </div>
              </div>
            </LoadingWrapper>
          </div>
        </TabsContent>

        <TabsContent value="comments" class="tabs-content">
          <div class="flex items-center justify-between mb-4 mt-6">
            <div class="flex flex-wrap items-center gap-2">
              <div class="relative w-[320px]">
                <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted-foreground" />
                <Input v-model="commentKeyword" placeholder="搜索评论内容" class="pl-9 h-[38px]" @keyup.enter="loadComments(1)" />
              </div>
              <span class="text-sm text-[#374151] whitespace-nowrap ml-2">状态：</span>
              <Select v-model="commentStatus" @update:model-value="loadComments(1)">
                <SelectTrigger class="w-[120px] h-[38px]">
                  <SelectValue placeholder="全部状态" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem :value="ALL_FILTER_VALUE">全部状态</SelectItem>
                  <SelectItem :value="0">待审核</SelectItem>
                  <SelectItem :value="1">已通过</SelectItem>
                  <SelectItem :value="2">未通过</SelectItem>
                </SelectContent>
              </Select>
            </div>
            <div class="flex items-center gap-2">
            </div>
          </div>
          
          <div class="bg-white border rounded-[10px] shadow-[0_10px_26px_rgba(15,23,42,0.03)] overflow-hidden mt-6">
            <LoadingWrapper :loading="loading">
              <table class="w-full text-sm text-gray-700">
                <thead class="bg-[#fbfcfd] border-b text-center font-bold text-gray-900">
                  <tr>
                    <th class="py-4 px-6 text-left w-[20%]">稿件</th>
                    <th class="py-4 px-4 w-[15%]">评论人</th>
                    <th class="py-4 px-4 w-[25%] text-left">评论内容</th>
                    <th class="py-4 px-4 w-[10%]">状态</th>
                    <th class="py-4 px-4 w-[15%]">提交时间</th>
                    <th class="py-4 px-4 w-[15%] text-center">操作</th>
                  </tr>
                </thead>
                <tbody>
                    <tr v-for="item in comments" :key="item.id" class="border-b hover:bg-[#f9fafb] transition-colors text-center">
                      <td class="py-4 px-6 text-left max-w-[180px] truncate" :title="item.article_title || '该稿件已删除'">
                        <span v-if="item.article_title">{{ item.article_title }}</span>
                        <span v-else class="text-red-500 italic">该稿件已删除</span>
                      </td>
                      <td class="py-4 px-4">{{ item.user_name }}</td>
                      <td class="py-4 px-4 text-left max-w-[260px] truncate" :title="item.content">{{ item.content }}</td>
                      <td class="py-4 px-4">
                        <span
                          class="inline-flex items-center h-[26px] px-[10px] rounded-full text-xs font-bold"
                          :class="item.status === 1 ? 'bg-[#daf9e6] text-[#16a34a]' : item.status === 2 ? 'bg-[#ffe5e8] text-[#f0444f]' : 'bg-[#fff1d9] text-[#f09600]'"
                        >
                          {{ item.status_text }}
                        </span>
                      </td>
                      <td class="py-4 px-4">{{ item.gmt_create }}</td>
                      <td class="py-4 px-4">
                        <div class="flex justify-center gap-2">
                          <template v-if="item.status === 0">
                            <Button variant="outline" size="icon-sm" class="border-green-200 text-green-600 hover:bg-green-50 hover:text-green-700" title="通过" @click="openAuditDialog(item.id, 1)">
                              <Check class="w-4 h-4" />
                            </Button>
                            <Button variant="outline" size="icon-sm" class="border-red-200 text-red-600 hover:bg-red-50 hover:text-red-700" title="不通过" @click="openAuditDialog(item.id, 2)">
                              <X class="w-4 h-4" />
                            </Button>
                          </template>
                          <template v-else>
                            <Button variant="outline" size="icon-sm" class="border-blue-200 text-blue-600 hover:bg-blue-50 hover:text-blue-700" title="编辑" @click="openEditAuditDialog(item)">
                              <Pencil class="w-4 h-4" />
                            </Button>
                            <Button variant="outline" size="icon-sm" class="border-red-200 text-red-600 hover:bg-red-50 hover:text-red-700" title="删除" @click="handleDeleteComment(item.id)">
                              <Trash2 class="w-4 h-4" />
                            </Button>
                          </template>
                        </div>
                      </td>
                  </tr>
                  <tr v-if="!comments.length">
                    <td colspan="6" class="py-12 text-center text-muted-foreground">暂无数据</td>
                  </tr>
                </tbody>
              </table>

              <div class="flex items-center justify-between p-4 border-t bg-white">
                <div class="text-sm text-muted-foreground min-w-[120px]">
                  共 {{ commentPage.total }} 条
                </div>
                <div class="flex-1 flex items-center justify-center gap-2">
                  <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changeCommentPage(commentPage.page_no - 1)" :disabled="commentPage.page_no <= 1">
                    <ChevronLeft class="w-4 h-4" />
                  </Button>
                  <span class="text-sm text-muted-foreground whitespace-nowrap">第</span>
                  <Input 
                    v-model="commentJumpPage" 
                    class="w-14 h-8 text-center px-1" 
                    @keyup.enter="handleCommentJumpPage" 
                    @blur="handleCommentJumpPage" 
                  />
                  <span class="text-sm text-muted-foreground whitespace-nowrap">页 / 共 {{ commentTotalPages }} 页</span>
                  <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changeCommentPage(commentPage.page_no + 1)" :disabled="commentPage.page_no >= commentTotalPages">
                    <ChevronRight class="w-4 h-4" />
                  </Button>
                </div>
                <div class="flex items-center space-x-2 min-w-[120px] justify-end">
                  <span class="text-sm text-muted-foreground">显示条数</span>
                  <Select :model-value="String(commentPage.page_size)" @update:model-value="onCommentPageSizeChange">
                    <SelectTrigger class="w-[100px] h-8">
                      <SelectValue placeholder="10条/页" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem :value="'10'">10条/页</SelectItem>
                      <SelectItem :value="'20'">20条/页</SelectItem>
                      <SelectItem :value="'50'">50条/页</SelectItem>
                    </SelectContent>
                  </Select>
                </div>
              </div>
            </LoadingWrapper>
          </div>
        </TabsContent>

        <TabsContent value="sync" class="tabs-content">
          <div class="flex items-center justify-between mb-4 mt-6">
            <div class="flex flex-wrap items-center gap-2">
              <span class="text-sm text-[#374151] whitespace-nowrap">状态：</span>
              <Select v-model="syncStatus" @update:model-value="loadSyncTasks(1)">
                <SelectTrigger class="w-[140px] h-[38px]">
                  <SelectValue placeholder="全部状态" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem :value="ALL_FILTER_VALUE">全部状态</SelectItem>
                  <SelectItem :value="0">待同步</SelectItem>
                  <SelectItem :value="1">同步成功</SelectItem>
                  <SelectItem :value="2">同步失败</SelectItem>
                </SelectContent>
              </Select>
              <Button variant="outline" class="h-[38px]" @click="loadSyncTasks(syncPage.page_no)">
                <RefreshCw class="w-4 h-4 mr-1" />刷新
              </Button>
            </div>
            <div class="flex items-center gap-2">
            </div>
          </div>
          
          <div class="bg-white border rounded-[10px] shadow-[0_10px_26px_rgba(15,23,42,0.03)] overflow-hidden mt-6">
            <LoadingWrapper :loading="loading">
              <table class="w-full text-sm text-gray-700">
                <thead class="bg-[#fbfcfd] border-b text-center font-bold text-gray-900">
                  <tr>
                    <th class="py-4 px-6 text-left w-[12%]">业务类型</th>
                    <th class="py-4 px-4 w-[12%]">目标平台</th>
                    <th class="py-4 px-4 w-[10%]">状态</th>
                    <th class="py-4 px-4 w-[10%]">重试次数</th>
                    <th class="py-4 px-4 w-[25%] text-left">错误信息</th>
                    <th class="py-4 px-4 w-[15%]">创建时间</th>
                    <th class="py-4 px-4 w-[15%] text-center">操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="item in syncTasks" :key="item.id" class="border-b hover:bg-[#f9fafb] transition-colors text-center">
                    <td class="py-4 px-6 text-left font-medium">{{ item.biz_type }}</td>
                    <td class="py-4 px-4">{{ item.target_platform }}</td>
                    <td class="py-4 px-4">
                      <span
                        class="inline-flex items-center h-[26px] px-[10px] rounded-full text-xs font-bold"
                        :class="item.status === 1 ? 'bg-[#daf9e6] text-[#16a34a]' : item.status === 2 ? 'bg-[#ffe5e8] text-[#f0444f]' : 'bg-[#fff1d9] text-[#f09600]'"
                      >
                        {{ item.status_text }}
                      </span>
                    </td>
                    <td class="py-4 px-4">{{ item.retry_count }}</td>
                    <td class="py-4 px-4 text-left max-w-[240px] truncate" :title="item.error_message">{{ item.error_message || '-' }}</td>
                    <td class="py-4 px-4 text-muted-foreground">{{ item.gmt_create }}</td>
                    <td class="py-4 px-4">
                      <div class="flex justify-center gap-2">
                        <Button variant="outline" size="icon-sm" title="详情" @click="openSyncDetail(item.id)">
                          <Eye class="w-4 h-4" />
                        </Button>
                        <Button variant="outline" size="icon-sm" title="重试" @click="retrySync(item.id)">
                          <RefreshCw class="w-4 h-4" />
                        </Button>
                      </div>
                    </td>
                  </tr>
                  <tr v-if="!syncTasks.length">
                    <td colspan="7" class="py-12 text-center text-muted-foreground">暂无数据</td>
                  </tr>
                </tbody>
              </table>

              <div class="flex items-center justify-between p-4 border-t bg-white">
                <div class="text-sm text-muted-foreground min-w-[120px]">
                  共 {{ syncPage.total }} 条
                </div>
                <div class="flex-1 flex items-center justify-center gap-2">
                  <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changeSyncPage(syncPage.page_no - 1)" :disabled="syncPage.page_no <= 1">
                    <ChevronLeft class="w-4 h-4" />
                  </Button>
                  <span class="text-sm text-muted-foreground whitespace-nowrap">第</span>
                  <Input 
                    v-model="syncJumpPage" 
                    class="w-14 h-8 text-center px-1" 
                    @keyup.enter="handleSyncJumpPage" 
                    @blur="handleSyncJumpPage" 
                  />
                  <span class="text-sm text-muted-foreground whitespace-nowrap">页 / 共 {{ syncTotalPages }} 页</span>
                  <Button variant="outline" size="icon-sm" class="h-8 w-8" @click="changeSyncPage(syncPage.page_no + 1)" :disabled="syncPage.page_no >= syncTotalPages">
                    <ChevronRight class="w-4 h-4" />
                  </Button>
                </div>
                <div class="flex items-center space-x-2 min-w-[120px] justify-end">
                  <span class="text-sm text-muted-foreground">显示条数</span>
                  <Select :model-value="String(syncPage.page_size)" @update:model-value="onSyncPageSizeChange">
                    <SelectTrigger class="w-[100px] h-8">
                      <SelectValue placeholder="10条/页" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem :value="'10'">10条/页</SelectItem>
                      <SelectItem :value="'20'">20条/页</SelectItem>
                      <SelectItem :value="'50'">50条/页</SelectItem>
                    </SelectContent>
                  </Select>
                </div>
              </div>
            </LoadingWrapper>
          </div>
        </TabsContent>
      </Tabs>
    <Dialog v-model:open="categoryEditorVisible">
      <DialogContent class="sm:max-w-[560px]">
        <DialogHeader>
          <DialogTitle>{{ categoryForm.id ? '编辑分类' : '新增分类' }}</DialogTitle>
        </DialogHeader>
        <div class="grid gap-4 py-2">
          <div class="grid gap-2">
            <Label>名称 <span class="text-red-500">*</span></Label>
            <Input v-model="categoryForm.category_name" />
          </div>
          <div class="grid gap-2">
            <Label>说明</Label>
            <Input :model-value="categoryForm.description || ''" @update:model-value="categoryForm.description = String($event || '')" />
          </div>
          <div class="grid gap-2">
            <Label>提示</Label>
            <textarea
              :value="categoryForm.writing_tip || ''"
              @input="categoryForm.writing_tip = ($event.target as HTMLTextAreaElement).value"
              class="flex w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
              :rows="4"
            />
          </div>
          <div class="grid gap-2">
            <Label>排序</Label>
            <Input :model-value="categoryForm.sort_no ?? 0" type="number" :min="0" @update:model-value="categoryForm.sort_no = Number($event || 0)" />
          </div>
          <div class="flex items-center gap-3">
            <Label>状态</Label>
            <Switch v-model:checked="categoryEnabled" />
          </div>
        </div>
        <DialogFooter>
          <Button variant="outline" @click="categoryEditorVisible = false">取消</Button>
          <Button @click="saveCategory">保存</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>

    <Dialog v-model:open="syncDetailVisible">
      <DialogContent class="sm:max-w-[720px]">
        <DialogHeader>
          <DialogTitle>同步任务详情</DialogTitle>
        </DialogHeader>
        <div v-if="syncDetail" class="grid grid-cols-2 gap-x-6 gap-y-3 py-2 text-sm">
          <div><span class="text-muted-foreground">任务 ID</span><p class="font-medium">{{ syncDetail.id }}</p></div>
          <div><span class="text-muted-foreground">状态</span><p class="font-medium">{{ syncDetail.status_text || syncDetail.status }}</p></div>
          <div><span class="text-muted-foreground">业务类型</span><p class="font-medium">{{ syncDetail.biz_type || '-' }}</p></div>
          <div><span class="text-muted-foreground">业务 ID</span><p class="font-medium">{{ syncDetail.biz_id || '-' }}</p></div>
          <div><span class="text-muted-foreground">目标平台</span><p class="font-medium">{{ syncDetail.target_platform || '-' }}</p></div>
          <div><span class="text-muted-foreground">外部 ID</span><p class="font-medium">{{ syncDetail.external_id || '-' }}</p></div>
          <div><span class="text-muted-foreground">操作人</span><p class="font-medium">{{ syncDetail.operator_name || syncDetail.operator_id || '-' }}</p></div>
          <div><span class="text-muted-foreground">重试次数</span><p class="font-medium">{{ syncDetail.retry_count || 0 }}</p></div>
          <div><span class="text-muted-foreground">创建时间</span><p class="font-medium">{{ syncDetail.gmt_create || '-' }}</p></div>
          <div><span class="text-muted-foreground">完成时间</span><p class="font-medium">{{ syncDetail.finished_time || '-' }}</p></div>
        </div>
        <div v-if="syncDetail" class="mt-4 space-y-3">
          <div>
            <h4 class="text-sm font-bold mb-1">请求参数</h4>
            <pre class="max-h-[220px] overflow-auto p-3 border rounded-lg bg-muted text-xs leading-relaxed whitespace-pre-wrap break-words">{{ formatJson(syncDetail.request_payload) }}</pre>
          </div>
          <div>
            <h4 class="text-sm font-bold mb-1">响应内容</h4>
            <pre class="max-h-[220px] overflow-auto p-3 border rounded-lg bg-muted text-xs leading-relaxed whitespace-pre-wrap break-words">{{ formatJson(syncDetail.response_body || syncDetail.error_message) }}</pre>
          </div>
        </div>
        <DialogFooter>
          <Button variant="outline" @click="syncDetailVisible = false">关闭</Button>
          <Button v-if="syncDetail" @click="retrySync(syncDetail.id)">重试任务</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>

      <Dialog v-model:open="auditDialogVisible">
        <DialogContent class="sm:max-w-[500px]">
          <DialogHeader>
            <DialogTitle>评论审核</DialogTitle>
          </DialogHeader>
          <div class="grid gap-4 py-2">
            <div class="grid gap-2" v-if="isEditingAudit">
              <Label>审核状态</Label>
              <Select v-model="auditTargetStatus">
                <SelectTrigger>
                  <SelectValue placeholder="选择状态" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem :value="1">通过</SelectItem>
                  <SelectItem :value="2">未通过</SelectItem>
                </SelectContent>
              </Select>
            </div>
            <p v-else class="text-sm text-muted-foreground">{{ auditActionText }}</p>
            <div class="grid gap-2">
              <Label>审核意见</Label>
              <textarea
                v-model="auditCommentValue"
                class="flex w-full rounded-md border border-input bg-background px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-50"
                :rows="4"
                placeholder="请输入审核意见"
              />
            </div>
          </div>
          <DialogFooter>
            <Button variant="outline" @click="auditDialogVisible = false">取消</Button>
            <Button @click="submitAudit">确认</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, defineComponent, h } from 'vue'
import draggable from 'vuedraggable'
import { Pencil, Trash2, Eye, RefreshCw, Check, X, Search, Loader2, ChevronLeft, ChevronRight, GripVertical, Power } from 'lucide-vue-next'
import { toast } from '@/lib/toast'
import { confirm } from '@/lib/confirm'
import PageHeader from '@/components/PageHeader.vue'
import {
  adminContentApi,
  type CategoryInfo,
  type CommentInfo,
  type PageResult,
  type SyncTaskInfo
} from '@/api/content'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Badge } from '@/components/ui/badge'
import { Card } from '@/components/ui/card'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import {
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
} from '@/components/ui/tabs'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogFooter,
} from '@/components/ui/dialog'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import {
  Pagination,
  PaginationContent,
  PaginationItem,
  PaginationPrevious,
  PaginationNext,
  PaginationEllipsis,
} from '@/components/ui/pagination'
import { Switch } from '@/components/ui/switch'



const LoadingWrapper = defineComponent({ name: 'EmptyNode',
  props: { loading: Boolean },
  setup(props, { slots }) {
    return () => props.loading
      ? h('div', { class: 'flex items-center justify-center py-20 text-muted-foreground' }, [
          h(Loader2, { class: 'w-6 h-6 animate-spin mr-2' }),
          '加载中...'
        ])
      : slots.default?.()
  }
})

const activeTab = ref('categories')
const loading = ref(false)

const categories = ref<CategoryInfo[]>([])
const categoryEditorVisible = ref(false)
const categoryForm = ref<Partial<CategoryInfo>>({})
const categoryEnabled = computed({
  get: () => categoryForm.value.status !== 0,
  set: value => { categoryForm.value.status = value ? 1 : 0 }
})

const categoryPageNo = ref(1)
const categoryPageSize = ref(10)
const categoryJumpPage = ref('1')

const categoryTotalPages = computed(() => Math.max(1, Math.ceil(categories.value.length / categoryPageSize.value)))

const pagedCategories = computed(() => {
  const start = (categoryPageNo.value - 1) * categoryPageSize.value
  const end = start + categoryPageSize.value
  return categories.value.slice(start, end)
})

const draggableCategories = computed({
  get: () => pagedCategories.value,
  set: (val) => {
    const start = (categoryPageNo.value - 1) * categoryPageSize.value
    categories.value.splice(start, categoryPageSize.value, ...val)
  }
})

const onCategoryDragEnd = async () => {
  // Use absolute index across all categories to guarantee uniqueness
  categories.value.forEach((c, idx) => {
    c.sort_no = idx + 1
  })
  
  try {
    // Only update the items on the current page to avoid too many requests
    // Or rather, update all categories since they might all need new sort_nos?
    // Since it's client-side paginated, let's just update all to be safe,
    // or to optimize, only update the ones where sort_no changed. 
    // Actually, Promise.all on 50 categories is fine.
    await Promise.all(categories.value.map(c => adminContentApi.updateCategory(c.id, { 
      category_name: c.category_name, 
      description: c.description,
      writing_tip: c.writing_tip,
      sort_no: c.sort_no,
      status: c.status
    })))
    toast.success('分类排序已保存')
    await loadCategories()
  } catch (e) {
    console.error(e)
  }
}

const changeCategoryPage = (p: number) => {
  if (p < 1 || p > categoryTotalPages.value || p === categoryPageNo.value) return
  categoryPageNo.value = p
}

const handleCategoryJumpPage = () => {
  const p = Number(categoryJumpPage.value)
  if (!Number.isInteger(p) || p < 1 || p > categoryTotalPages.value) {
    categoryJumpPage.value = String(categoryPageNo.value)
    return
  }
  changeCategoryPage(p)
}

const onCategoryPageSizeChange = (val: any) => {
  if (val) {
    categoryPageSize.value = Number(val)
    categoryPageNo.value = 1
  }
}

type NumericFilterValue = number | typeof ALL_FILTER_VALUE

const ALL_FILTER_VALUE = 'all'
const commentKeyword = ref('')
const commentStatus = ref<NumericFilterValue>(ALL_FILTER_VALUE)
const comments = ref<CommentInfo[]>([])
const commentPage = ref<PageResult<CommentInfo>>({ items: [], page_no: 1, page_size: 10, total: 0 })



const syncTasks = ref<SyncTaskInfo[]>([])
const syncPage = ref<PageResult<SyncTaskInfo>>({ items: [], page_no: 1, page_size: 10, total: 0 })
const syncStatus = ref<NumericFilterValue>(ALL_FILTER_VALUE)
const syncDetailVisible = ref(false)
const syncDetail = ref<SyncTaskInfo | null>(null)



  const isEditingAudit = ref(false)
  const auditDialogVisible = ref(false)
  const auditCommentValue = ref('')
  const auditTargetId = ref(0)
  const auditTargetStatus = ref(0)
  const auditActionText = computed(() => `审核操作：${auditTargetStatus.value === 1 ? '通过' : '不通过'}`)

  const loadCategories = async () => {
  loading.value = true
  try {
    categories.value = await adminContentApi.categories()
  } finally {
    loading.value = false
  }
}

const openCategoryEditor = (row?: CategoryInfo) => {
  categoryForm.value = row ? { ...row } : { category_name: '', description: '', writing_tip: '', sort_no: 0, status: 1 }
  categoryEditorVisible.value = true
}

const saveCategory = async () => {
  if (!categoryForm.value.category_name) {
    toast.warning('请填写分类名称')
    return
  }
  if (categoryForm.value.id) {
    await adminContentApi.updateCategory(categoryForm.value.id, categoryForm.value)
  } else {
    await adminContentApi.createCategory(categoryForm.value)
  }
  toast.success('分类已保存')
  categoryEditorVisible.value = false
  await loadCategories()
}

const deleteCategory = async (id: number) => {
  try {
    await confirm('确认删除该分类吗？', '删除分类', { confirmButtonText: '确定', cancelButtonText: '取消' })
    await adminContentApi.deleteCategory(id)
    toast.success('分类已删除')
    await loadCategories()
  } catch { /* cancelled */ }
}

const toggleCategoryStatus = async (item: CategoryInfo) => {
  try {
    const newStatus = item.status === 1 ? 0 : 1
    const actionText = newStatus === 1 ? '启用' : '禁用'
    await confirm(`确认${actionText}该分类吗？`, `${actionText}分类`, { confirmButtonText: '确定', cancelButtonText: '取消' })
    await adminContentApi.updateCategory(item.id, { ...item, status: newStatus })
    toast.success(`分类已${actionText}`)
    await loadCategories()
  } catch { /* cancelled */ }
}

const commentJumpPage = ref('1')
const commentTotalPages = computed(() => Math.max(1, Math.ceil(commentPage.value.total / commentPage.value.page_size)))

const loadComments = async (pageNo = 1) => {
  loading.value = true
  try {
    const result = await adminContentApi.comments({
      page_no: pageNo,
      page_size: commentPage.value.page_size,
      keyword: commentKeyword.value || undefined,
      status: commentStatus.value === ALL_FILTER_VALUE ? undefined : commentStatus.value
    })
    commentPage.value = result
    comments.value = result.items
    commentJumpPage.value = String(result.page_no)
  } finally {
    loading.value = false
  }
}

const changeCommentPage = (p: number) => {
  if (p < 1 || p > commentTotalPages.value || p === commentPage.value.page_no) return
  loadComments(p)
}

const handleCommentJumpPage = () => {
  const p = Number(commentJumpPage.value)
  if (!Number.isInteger(p) || p < 1 || p > commentTotalPages.value) {
    commentJumpPage.value = String(commentPage.value.page_no)
    return
  }
  changeCommentPage(p)
}

const onCommentPageSizeChange = (val: any) => {
  if (val) {
    commentPage.value.page_size = Number(val)
    loadComments(1)
  }
}

  const openAuditDialog = (id: number, status: number) => {
    isEditingAudit.value = false
    auditTargetId.value = id
    auditTargetStatus.value = status
    auditCommentValue.value = status === 1 ? '评论内容符合展示要求' : '评论内容未通过审核'
    auditDialogVisible.value = true
  }

  const openEditAuditDialog = (item: CommentInfo) => {
    isEditingAudit.value = true
    auditTargetId.value = item.id
    auditTargetStatus.value = item.status === 2 ? 2 : 1
    auditCommentValue.value = item.status === 2 ? '评论内容未通过审核' : '评论内容符合展示要求'
    auditDialogVisible.value = true
  }

  const submitAudit = async () => {
    await adminContentApi.auditComment(auditTargetId.value, {
      status: auditTargetStatus.value,
      audit_comment: auditCommentValue.value
    })
    toast.success('评论审核已处理')
    auditDialogVisible.value = false
    await loadComments(commentPage.value.page_no)
  }

  const handleDeleteComment = async (id: number) => {
    try {
      await confirm('确定要删除该评论吗？此操作不可恢复。', '删除评论', { confirmButtonText: '确定', cancelButtonText: '取消' })
      await adminContentApi.deleteComment(id)
      toast.success('删除成功')
      if (comments.value.length === 1 && commentPage.value.page_no > 1) {
        await loadComments(commentPage.value.page_no - 1)
      } else {
        await loadComments(commentPage.value.page_no)
      }
    } catch {
      // cancelled
    }
  }

const syncJumpPage = ref('1')
const syncTotalPages = computed(() => Math.max(1, Math.ceil(syncPage.value.total / syncPage.value.page_size)))

const loadSyncTasks = async (pageNo = 1) => {
  loading.value = true
  try {
    const result = await adminContentApi.syncTasks({
      page_no: pageNo,
      page_size: syncPage.value.page_size,
      status: syncStatus.value === ALL_FILTER_VALUE ? undefined : syncStatus.value
    })
    syncPage.value = result
    syncTasks.value = result.items
    syncJumpPage.value = String(result.page_no)
  } finally {
    loading.value = false
  }
}

const changeSyncPage = (p: number) => {
  if (p < 1 || p > syncTotalPages.value || p === syncPage.value.page_no) return
  loadSyncTasks(p)
}

const handleSyncJumpPage = () => {
  const p = Number(syncJumpPage.value)
  if (!Number.isInteger(p) || p < 1 || p > syncTotalPages.value) {
    syncJumpPage.value = String(syncPage.value.page_no)
    return
  }
  changeSyncPage(p)
}

const onSyncPageSizeChange = (val: any) => {
  if (val) {
    syncPage.value.page_size = Number(val)
    loadSyncTasks(1)
  }
}

const openSyncDetail = async (id: number) => {
  syncDetail.value = await adminContentApi.syncTask(id)
  syncDetailVisible.value = true
}

const retrySync = async (id: number) => {
  await adminContentApi.retrySyncTask(id)
  toast.success('已提交重试')
  await loadSyncTasks(syncPage.value.page_no)
}

const handleSyncPageSizeChange = (val: unknown) => {
  syncPage.value.page_size = Number(val)
  loadSyncTasks(1)
}

const formatJson = (value?: string | null) => {
  if (!value) return '-'
  try {
    return JSON.stringify(JSON.parse(value), null, 2)
  } catch {
    return value
  }
}

const loadActiveTab = async (_value?: unknown) => {
  if (activeTab.value === 'categories') await loadCategories()
  if (activeTab.value === 'comments') await loadComments()
  if (activeTab.value === 'sync') await loadSyncTasks()
}

onMounted(async () => {
  await loadCategories()
})
</script>

<style scoped lang="scss">
.content-ops {
  color: #111827;

  :deep(.page-header) {
    margin-bottom: 28px;
  }

  .tabs-list {
    margin-bottom: 24px;
    background: #f3f4f6;
    padding: 4px;
    border-radius: 8px;

    :deep([data-state="active"]) {
      color: #18c752;
      font-weight: 700;
    }

    :deep([data-state="inactive"]) {
      color: #6b7280;
      font-weight: 600;
    }
  }

  .tabs-content {
    margin-top: 0;
  }

  .toolbar {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 18px;
    padding: 20px;
    border: 1px solid #e7ebf0;
    border-radius: 9px;
    background: #fff;
    box-shadow: 0 10px 26px rgba(15, 23, 42, 0.03);

    label {
      color: #374151;
      font-size: 14px;
      white-space: nowrap;
    }
  }

  .table-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 18px;
    padding: 16px 20px;
    border: 1px solid #e7ebf0;
    border-radius: 9px;
    background: #fff;
    box-shadow: 0 10px 26px rgba(15, 23, 42, 0.03);

    .table-title {
      color: #111827;
      font-size: 15px;
      font-weight: 700;
    }
  }

  .table-footer {
    height: 62px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 12px;
    padding: 0 24px;
    border-top: 1px solid #edf0f4;
    color: #4b5563;
    font-size: 14px;

    > span {
      margin-right: auto;
    }
  }

  .status-chip {
    display: inline-flex;
    align-items: center;
    height: 26px;
    padding: 0 10px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 700;
    white-space: nowrap;

    &.green {
      background: #daf9e6;
      color: #16a34a;
    }

    &.orange {
      background: #fff1d9;
      color: #f09600;
    }
  }

  .row-actions {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
  }
}
</style>


