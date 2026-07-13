<!--
  数据大屏可视化页面 - 展示核心运营指标和趋势图表
  支持实时数据更新和定时统计
-->
<template>
  <div class="dashboard-page" v-loading="loading">
    <div class="dash-header">
      <h2>数据大屏概览</h2>
      <span class="today-label">{{ data.today }}</span>
    </div>

    <!-- 核心指标卡片 -->
    <div class="stat-cards">
      <div class="stat-card">
        <div class="stat-icon" style="background: #e8f5e9;">
          <el-icon :size="28" color="#67c23a"><UserFilled /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ data.todayVisits?.count || 0 }}</div>
          <div class="stat-label">今日服务人次</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: #e3f2fd;">
          <el-icon :size="28" color="#409eff"><TrendCharts /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ data.weekVisits?.count || 0 }}</div>
          <div class="stat-label">本周服务人次</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: #fff3e0;">
          <el-icon :size="28" color="#e6a23c"><Star /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ data.satisfaction?.rate || 0 }}%</div>
          <div class="stat-label">游客满意度</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: #fce4ec;">
          <el-icon :size="28" color="#f56c6c"><ChatLineSquare /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ data.todayChats?.total || 0 }}</div>
          <div class="stat-label">今日交互 (语音{{ data.todayChats?.voiceCount || 0 }})</div>
        </div>
      </div>
    </div>

    <!-- 图表区域 -->
    <div class="chart-grid">
      <div class="chart-card">
        <h4>热门问答关注度</h4>
        <div v-if="data.hotQuestions?.length" class="hot-topics">
          <div v-for="(item, i) in data.hotQuestions.slice(0, 10)" :key="i" class="topic-item">
            <span class="topic-rank" :class="'rank-' + (i + 1)">{{ i + 1 }}</span>
            <span class="topic-name">{{ item.topic }}</span>
            <el-progress :percentage="calcPercent(item.count, data.hotQuestions[0].count)"
                         :show-text="false" :stroke-width="8" color="var(--gradient-primary)" />
            <span class="topic-count">{{ item.count }}</span>
          </div>
        </div>
        <el-empty v-else description="暂无数据" :image-size="60" />
      </div>

      <div class="chart-card">
        <h4>游客满意度趋势</h4>
        <v-chart :option="sentimentChartOption" autoresize style="height: 300px;" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { adminApi } from '@/api'
import { useRouter } from 'vue-router'
import VChart from 'vue-echarts'
import 'echarts'

const data = ref({})
const loading = ref(true)
const router = useRouter()

onMounted(async () => {
  try {
    data.value = await adminApi.dashboard()
  } catch {
    router.replace('/admin/login')
  } finally {
    loading.value = false
  }
})

function calcPercent(current, max) {
  return Math.min((current / (max || 1)) * 100, 100)
}

const sentimentChartOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { top: 20, right: 20, bottom: 30, left: 50 },
  xAxis: {
    type: 'category',
    data: data.value.sentimentTrend?.map(i => i.date?.slice(5)) || [],
    axisLine: { lineStyle: { color: '#ddd' } },
  },
  yAxis: [
    { type: 'value', name: '交互量', axisLine: { lineStyle: { color: '#ddd' } } },
    { type: 'value', name: '满意度%', max: 100, axisLine: { lineStyle: { color: '#ddd' } } },
  ],
  series: [
    {
      name: '交互量', type: 'bar',
      data: data.value.sentimentTrend?.map(i => i.count) || [],
      itemStyle: { borderRadius: [6, 6, 0, 0], color: 'var(--primary)' },
    },
    {
      name: '满意度', type: 'line', yAxisIndex: 1,
      data: data.value.sentimentTrend?.map(i => i.satisfaction) || [],
      lineStyle: { color: '#67c23a', width: 3 }, smooth: true,
      itemStyle: { color: '#67c23a' },
    },
  ],
}))
</script>

<style scoped>
.dashboard-page { max-width: 1200px; }
.dash-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 28px; }
.dash-header h2 { font-size: 22px; }
.today-label { color: var(--text-light); font-size: 14px; }
.stat-cards { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 20px; margin-bottom: 32px; }
.stat-card {
  background: var(--bg-card); border-radius: var(--radius-md); padding: 24px;
  display: flex; align-items: center; gap: 16px; border: 1px solid var(--border);
}
.stat-icon { width: 56px; height: 56px; border-radius: var(--radius-sm); display: flex; align-items: center; justify-content: center; }
.stat-value { font-size: 28px; font-weight: 700; color: var(--text-primary); }
.stat-label { font-size: 13px; color: var(--text-secondary); margin-top: 4px; }
.chart-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 24px; }
.chart-card { background: var(--bg-card); border-radius: var(--radius-md); padding: 24px; border: 1px solid var(--border); }
.chart-card h4 { font-size: 16px; margin-bottom: 16px; }
.hot-topics { display: flex; flex-direction: column; gap: 12px; }
.topic-item { display: grid; grid-template-columns: 28px 1fr 100px 40px; gap: 12px; align-items: center; }
.topic-rank {
  width: 24px; height: 24px; border-radius: 6px; display: flex; align-items: center;
  justify-content: center; font-size: 12px; font-weight: 600; background: #eee; color: #999;
}
.rank-1 { background: var(--gradient-primary); color: #fff; }
.rank-2 { background: #e6a23c; color: #fff; }
.rank-3 { background: #909399; color: #fff; }
.topic-name { font-size: 13px; color: var(--text-primary); }
.topic-count { font-size: 12px; color: var(--text-light); text-align: right; }

@media (max-width: 768px) { .chart-grid { grid-template-columns: 1fr; } }
</style>
