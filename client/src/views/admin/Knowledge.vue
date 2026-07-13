<!--
  知识库管理系统页面 - 文档管理和常见问答管理
  支持文档上传/更新/删除以及问答增删改查
-->
<template>
  <div class="knowledge-page" v-loading="loading">
    <!-- 顶部操作栏 -->
    <div class="page-top">
      <h2>知识库管理</h2>
      <div class="top-actions">
        <el-upload :before-upload="uploadDoc" :show-file-list="false"
                   accept=".docx,.pdf,.txt,.md">
          <el-button type="warning">
            <el-icon><Upload /></el-icon> 上传知识文档
          </el-button>
        </el-upload>
        <el-button type="success" @click="openQADialog(null)">
          <el-icon><Plus /></el-icon> 新增问答
        </el-button>
      </div>
    </div>

    <!-- 标签页切换：文档 / 问答 -->
    <el-tabs v-model="activeTab" type="card">
      <!-- 知识文档Tab -->
      <el-tab-pane label="知识文档" name="docs">
        <div class="filter-bar">
          <el-select v-model="docCategory" placeholder="按分类筛选" clearable @change="fetchDocs" size="small">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
          <el-input v-model="docKeyword" placeholder="搜索文档标题..." clearable @input="searchDoc"
                    size="small" style="width: 240px;">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
        </div>

        <el-table :data="docs" stripe empty-text="暂无知识文档，请上传">
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
          <el-table-column prop="category" label="分类" width="120">
            <template #default="{ row }">
              <el-tag size="small" type="warning">{{ row.category }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="fileName" label="文件名" min-width="160" show-overflow-tooltip />
          <el-table-column prop="fileSize" label="大小" width="100">
            <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
          </el-table-column>
          <el-table-column prop="createTime" label="上传时间" width="160">
            <template #default="{ row }">{{ row.createTime?.slice(0, 16) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <el-button text type="warning" size="small" @click="viewDoc(row)">查看</el-button>
              <el-button text type="danger" size="small" @click="deleteDoc(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 常见问答Tab -->
      <el-tab-pane label="常见问答" name="qa">
        <el-table :data="qaList" stripe empty-text="暂无问答数据">
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="question" label="问题" min-width="200" show-overflow-tooltip />
          <el-table-column prop="answer" label="答案" min-width="300" show-overflow-tooltip />
          <el-table-column prop="category" label="分类" width="100">
            <template #default="{ row }">
              <el-tag size="small" type="warning">{{ row.category }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <el-button text type="warning" size="small" @click="openQADialog(row)">编辑</el-button>
              <el-button text type="danger" size="small" @click="deleteQA(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 文档内容预览对话框 -->
    <el-dialog v-model="docVisible" :title="currentDoc?.title" width="700px">
      <div v-if="currentDoc" class="doc-preview">
        <pre>{{ currentDoc.content || '暂无内容预览' }}</pre>
      </div>
    </el-dialog>

    <!-- 问答编辑对话框 -->
    <el-dialog v-model="qaVisible" :title="editingQA?.id ? '编辑问答' : '新增问答'" width="600px">
      <el-form label-width="80px">
        <el-form-item label="问题">
          <el-input v-model="qaForm.question" placeholder="请输入常见问题" />
        </el-form-item>
        <el-form-item label="答案">
          <el-input v-model="qaForm.answer" type="textarea" :rows="5" placeholder="请输入标准答案" />
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="qaForm.category" placeholder="如：票务、交通、景点等" />
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="qaForm.keywords" placeholder="关键词用逗号分隔" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="qaVisible = false">取消</el-button>
        <el-button type="warning" @click="saveQA">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { knowledgeApi } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'

// 文档相关状态
const docs = ref([])
const categories = ref([])
const docCategory = ref('')
const docKeyword = ref('')
const docVisible = ref(false)
const currentDoc = ref(null)

// 问答相关状态
const qaList = ref([])
const qaVisible = ref(false)
const editingQA = ref(null)
const qaForm = reactive({ question: '', answer: '', category: '', keywords: '' })

const loading = ref(false)
const activeTab = ref('docs')

onMounted(() => {
  fetchDocs()
  fetchQA()
})

/** 获取文档列表 */
async function fetchDocs() {
  loading.value = true
  try {
    docs.value = await knowledgeApi.list({ category: docCategory.value || undefined })
    categories.value = await knowledgeApi.categories()
  } finally {
    loading.value = false
  }
}

/** 获取问答列表 */
async function fetchQA() {
  qaList.value = await knowledgeApi.qaList()
}

/** 搜索文档 */
function searchDoc() { fetchDocs() }

/** 上传文档 */
async function uploadDoc(file) {
  const fd = new FormData()
  fd.append('file', file)
  fd.append('title', file.name)
  fd.append('category', docCategory.value || 'general')
  try {
    await knowledgeApi.upload(fd)
    ElMessage.success('上传成功')
    fetchDocs()
  } catch { ElMessage.error('上传失败') }
  return false
}

/** 查看文档内容 */
async function viewDoc(row) {
  currentDoc.value = await knowledgeApi.detail(row.id)
  docVisible.value = true
}

/** 删除文档 */
async function deleteDoc(id) {
  await ElMessageBox.confirm('确定删除此文档？', '确认', { type: 'warning' })
  await knowledgeApi.delete(id)
  ElMessage.success('已删除')
  fetchDocs()
}

/** 打开问答编辑框 */
function openQADialog(item) {
  editingQA.value = item
  if (item) {
    qaForm.question = item.question
    qaForm.answer = item.answer
    qaForm.category = item.category
    qaForm.keywords = item.keywords
  } else {
    Object.keys(qaForm).forEach(k => { qaForm[k] = '' })
  }
  qaVisible.value = true
}

/** 保存问答 */
async function saveQA() {
  try {
    if (editingQA.value?.id) {
      await knowledgeApi.qaUpdate(editingQA.value.id, { ...qaForm })
    } else {
      await knowledgeApi.qaCreate({ ...qaForm })
    }
    ElMessage.success('保存成功')
    qaVisible.value = false
    fetchQA()
  } catch { ElMessage.error('保存失败') }
}

/** 删除问答 */
async function deleteQA(id) {
  await ElMessageBox.confirm('确定删除此问答？', '确认', { type: 'warning' })
  await knowledgeApi.qaDelete(id)
  ElMessage.success('已删除')
  fetchQA()
}

function formatSize(bytes) {
  if (!bytes) return '-'
  if (bytes < 1024) return bytes + 'B'
  if (bytes < 1048576) return (bytes / 1024).toFixed(1) + 'KB'
  return (bytes / 1048576).toFixed(1) + 'MB'
}
</script>

<style scoped>
.knowledge-page { max-width: 1200px; }
.page-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.page-top h2 { font-size: 22px; }
.top-actions { display: flex; gap: 8px; }
.filter-bar { display: flex; gap: 8px; margin-bottom: 16px; }
.doc-preview pre { white-space: pre-wrap; line-height: 1.8; font-size: 14px; }
</style>
