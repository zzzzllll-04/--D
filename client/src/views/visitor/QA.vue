<!--
  常见问答页面 - 展示景区常见问题及标准答案
  支持分类筛选和关键词搜索
-->
<template>
  <div class="qa-page">
    <el-button text class="back-link" @click="$router.push('/')">
      <el-icon><ArrowLeft /></el-icon> 返回首页
    </el-button>

    <div class="page-top">
      <h2>常见问答</h2>
      <el-input v-model="keyword" placeholder="搜索您关心的问题..." clearable @input="search" size="large"
                style="width: 360px;" :prefix-icon="Search" />
    </div>

    <!-- 分类筛选 -->
    <div class="category-bar">
      <el-button v-for="cat in categories" :key="cat" :type="activeCat === cat ? 'warning' : ''"
                 size="small" @click="filterByCat(cat)">{{ cat }}</el-button>
    </div>

    <!-- 问答卡片列表 -->
    <div class="qa-grid" v-loading="loading">
      <div v-for="item in qaList" :key="item.id" class="qa-card card-hover">
        <div class="qa-question">
          <el-icon color="var(--primary)"><QuestionFilled /></el-icon>
          <span>{{ item.question }}</span>
        </div>
        <div class="qa-answer">{{ item.answer }}</div>
        <div class="qa-footer">
          <el-tag :type="item.category === '票务' ? 'danger' : 'warning'" size="small">
            {{ item.category }}
          </el-tag>
          <span class="qa-stats">{{ item.viewCount || 0 }} 次浏览</span>
        </div>
      </div>
    </div>

    <el-empty v-if="!loading && qaList.length === 0" description="暂无匹配的问答" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { qaApi } from '@/api'
import { Search } from '@element-plus/icons-vue'

const qaList = ref([])
const categories = ref([])
const activeCat = ref('')
const keyword = ref('')
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    qaList.value = await qaApi.list({})
    categories.value = await qaApi.categories()
  } finally {
    loading.value = false
  }
})

async function search() {
  loading.value = true
  try {
    qaList.value = await qaApi.list({ keyword: keyword.value || undefined, category: activeCat.value || undefined })
  } finally {
    loading.value = false
  }
}

function filterByCat(cat) {
  activeCat.value = activeCat.value === cat ? '' : cat
  search()
}
</script>

<style scoped>
.qa-page { max-width: 1000px; margin: 0 auto; padding: 24px; }
.back-link { margin-bottom: 16px; }
.page-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; flex-wrap: wrap; gap: 12px; }
.page-top h2 { font-size: 24px; }
.category-bar { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 24px; }
.qa-grid { display: flex; flex-direction: column; gap: 16px; }
.qa-card {
  background: var(--bg-card); border-radius: var(--radius-md); padding: 20px 24px;
  border: 1px solid var(--border);
}
.qa-question { display: flex; align-items: flex-start; gap: 8px; font-size: 16px; font-weight: 600; color: var(--text-primary); margin-bottom: 12px; }
.qa-answer { color: var(--text-secondary); font-size: 14px; line-height: 1.8; }
.qa-footer { display: flex; justify-content: space-between; align-items: center; margin-top: 12px; }
.qa-stats { font-size: 12px; color: var(--text-light); }
</style>
