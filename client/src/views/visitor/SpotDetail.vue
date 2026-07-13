<!--
  景点详情页面 - 展示单个景点的完整信息
-->
<template>
  <div class="spot-detail-page" v-loading="loading">
    <el-button text class="back-link" @click="$router.push('/spots')">
      <el-icon><ArrowLeft /></el-icon> 返回景点列表
    </el-button>

    <div v-if="spot.id" class="detail-content">
      <div class="detail-header">
        <span class="spot-badge">{{ spot.code }}</span>
        <h1>{{ spot.name }}</h1>
        <el-tag type="warning">{{ spot.category }}</el-tag>
      </div>

      <div class="detail-grid">
        <div class="detail-card">
          <h4><el-icon><Location /></el-icon> 位置</h4>
          <p>{{ spot.location }}</p>
        </div>
        <div class="detail-card">
          <h4><el-icon><Collection /></el-icon> 建筑/景观参数</h4>
          <p>{{ spot.feature }}</p>
        </div>
        <div class="detail-card">
          <h4><el-icon><Aim /></el-icon> 核心功能</h4>
          <p>{{ spot.function }}</p>
        </div>
        <div class="detail-card">
          <h4><el-icon><Reading /></el-icon> 文化内涵</h4>
          <p>{{ spot.culture }}</p>
        </div>
      </div>

      <div class="detail-section">
        <h4>详细介绍</h4>
        <p class="desc-text">{{ spot.description }}</p>
      </div>

      <div class="detail-section">
        <h4>游玩亮点</h4>
        <p class="desc-text">{{ spot.experience }}</p>
      </div>

      <div class="detail-section">
        <h4>温馨提示</h4>
        <p class="desc-text">{{ spot.notice }}</p>
      </div>

      <div v-if="spot.policy" class="detail-section">
        <h4>备注</h4>
        <p class="desc-text">{{ spot.policy }}</p>
      </div>
    </div>

    <el-empty v-else description="景点未找到" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { spotApi } from '@/api'

const route = useRoute()
const spot = ref({})
const loading = ref(true)

onMounted(async () => {
  try {
    spot.value = await spotApi.detail(route.params.id)
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.spot-detail-page { max-width: 900px; margin: 0 auto; padding: 24px; }
.back-link { margin-bottom: 16px; }
.detail-header { display: flex; align-items: center; gap: 12px; margin-bottom: 32px; flex-wrap: wrap; }
.detail-header h1 { font-size: 28px; }
.spot-badge { background: var(--primary); color: #fff; padding: 4px 12px; border-radius: 4px; font-size: 13px; }
.detail-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-bottom: 32px; }
.detail-card {
  background: var(--bg-card); border-radius: var(--radius-md); padding: 20px; border: 1px solid var(--border);
}
.detail-card h4 { font-size: 15px; color: var(--primary-dark); margin-bottom: 8px; display: flex; align-items: center; gap: 6px; }
.detail-card p { font-size: 14px; color: var(--text-secondary); line-height: 1.7; }
.detail-section { margin-bottom: 28px; }
.detail-section h4 { font-size: 18px; color: var(--text-primary); margin-bottom: 12px; padding-bottom: 8px; border-bottom: 2px solid var(--primary-light); }
.desc-text { font-size: 14px; color: var(--text-secondary); line-height: 2; text-indent: 2em; }

@media (max-width: 768px) {
  .detail-grid { grid-template-columns: 1fr; }
}
</style>
