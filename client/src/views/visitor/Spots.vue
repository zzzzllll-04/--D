<!--
  景点导览页面 - 展示灵山胜境所有景点信息
  支持搜索、分类和兴趣偏好筛选
-->
<template>
  <div class="spots-page">
    <el-button text class="back-link" @click="$router.push('/')">
      <el-icon><ArrowLeft /></el-icon> 返回首页
    </el-button>

    <div class="page-top">
      <h2>景点导览</h2>
      <div class="search-area">
        <el-input v-model="keyword" placeholder="搜索景点..." clearable @input="fetchSpots"
                  style="width: 280px;" :prefix-icon="Search" />
        <el-select v-model="interest" placeholder="按兴趣筛选" clearable @change="fetchSpots"
                   style="width: 180px;">
          <el-option label="历史文化" value="history" />
          <el-option label="自然风光" value="nature" />
          <el-option label="佛教文化" value="culture" />
          <el-option label="摄影打卡" value="photo" />
        </el-select>
      </div>
    </div>

    <!-- 区域筛选 -->
    <div class="category-bar">
      <el-button v-for="cat in categories" :key="cat" :type="activeCat === cat ? 'warning' : ''"
                 size="small" @click="filterByCat(cat)">{{ cat }}</el-button>
    </div>

    <!-- 景点卡片网格 -->
    <div v-loading="loading" class="spots-grid">
      <div v-for="spot in spots" :key="spot.id" class="spot-card card-hover" @click="$router.push(`/spot/${spot.id}`)">
        <div class="spot-image">
          <el-icon :size="48" color="var(--primary-light)"><Place /></el-icon>
          <span class="spot-code">{{ spot.code }}</span>
        </div>
        <div class="spot-info">
          <h3>{{ spot.name }}</h3>
          <p class="spot-feature">{{ spot.feature }}</p>
          <p class="spot-location">
            <el-icon><Location /></el-icon>
            {{ spot.location?.slice(0, 50) }}{{ spot.location?.length > 50 ? '...' : '' }}
          </p>
          <div class="spot-tags">
            <el-tag size="small" type="warning">{{ spot.category }}</el-tag>
          </div>
        </div>
      </div>
    </div>

    <el-empty v-if="!loading && spots.length === 0" description="暂无景点数据" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { spotApi } from '@/api'
import { Search } from '@element-plus/icons-vue'

const spots = ref([])
const categories = ref([])
const activeCat = ref('')
const keyword = ref('')
const interest = ref('')
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    spots.value = await spotApi.list({})
    categories.value = await spotApi.categories()
  } finally {
    loading.value = false
  }
})

async function fetchSpots() {
  loading.value = true
  try {
    spots.value = await spotApi.list({
      keyword: keyword.value || undefined,
      category: activeCat.value || undefined,
      interest: interest.value || undefined,
    })
  } finally {
    loading.value = false
  }
}

function filterByCat(cat) {
  activeCat.value = activeCat.value === cat ? '' : cat
  fetchSpots()
}
</script>

<style scoped>
.spots-page { max-width: 1200px; margin: 0 auto; padding: 24px; }
.back-link { margin-bottom: 16px; }
.page-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; flex-wrap: wrap; gap: 12px; }
.page-top h2 { font-size: 24px; }
.search-area { display: flex; gap: 8px; }
.category-bar { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 24px; }
.spots-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(360px, 1fr)); gap: 20px; }
.spot-card {
  background: var(--bg-card); border-radius: var(--radius-md); overflow: hidden;
  border: 1px solid var(--border); cursor: pointer; display: flex; gap: 16px; padding: 16px;
}
.spot-image {
  width: 120px; height: 120px; background: var(--bg-secondary); border-radius: var(--radius-sm);
  display: flex; flex-direction: column; align-items: center; justify-content: center; flex-shrink: 0;
  position: relative;
}
.spot-code { font-size: 11px; color: var(--text-light); margin-top: 8px; }
.spot-info { flex: 1; display: flex; flex-direction: column; gap: 6px; }
.spot-info h3 { font-size: 17px; color: var(--text-primary); }
.spot-feature { font-size: 13px; color: var(--text-secondary); line-height: 1.5; }
.spot-location { font-size: 12px; color: var(--text-light); display: flex; align-items: center; gap: 4px; }
.spot-tags { margin-top: auto; }
</style>
