<!--
  游客感受度分析报告页面
  提供情感分析、话题分布、时段分布的可视化展示和优化建议
-->
<template>
  <div class="report-page" v-loading="loading">
    <div class="page-top">
      <h2>游客感受度报告</h2>
      <div class="report-filter">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          @change="fetchReport"
        />
        <el-button type="warning" @click="fetchReport">
          <el-icon><Search /></el-icon> 生成报告
        </el-button>
      </div>
    </div>

    <div v-if="report.period">
      <!-- 报告摘要 -->
      <div class="report-summary">
        <el-alert title="报告摘要" type="success" :closable="false">
          <p>统计周期：{{ report.period?.start }} ~ {{ report.period?.end }}</p>
          <p>总交互量：{{ report.totalInteractions }} 次</p>
          <p>报告生成时间：{{ report.generatedAt }}</p>
        </el-alert>
      </div>

      <!-- 分析图表 -->
      <div class="report-grid">
        <div class="report-card">
          <h4>情感分析</h4>
          <v-chart :option="sentimentPieOption" autoresize style="height: 280px;" />
        </div>
        <div class="report-card">
          <h4>话题关注度分布</h4>
          <v-chart :option="topicBarOption" autoresize style="height: 280px;" />
        </div>
        <div class="report-card">
          <h4>时段分布</h4>
          <v-chart :option="timePieOption" autoresize style="height: 280px;" />
        </div>
        <div class="report-card">
          <h4>服务优化建议</h4>
          <div class="recommendations">
            <div v-for="(rec, i) in report.recommendations" :key="i" class="rec-item">
              <el-icon color="#e6a23c"><InfoFilled /></el-icon>
              <span>{{ rec }}</span>
            </div>
            <el-empty v-if="!report.recommendations?.length" description="暂无建议" :image-size="60" />
          </div>
        </div>
      </div>
    </div>

    <el-empty v-else description="请选择日期范围生成分析报告" :image-size="120" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { adminApi } from '@/api'
import VChart from 'vue-echarts'
import 'echarts'

const report = ref({})
const loading = ref(false)
const dateRange = ref([])

onMounted(() => {
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - 7)
  dateRange.value = [start.toISOString().slice(0, 10), end.toISOString().slice(0, 10)]
  fetchReport()
})

async function fetchReport() {
  if (!dateRange.value || dateRange.value.length < 2) return
  loading.value = true
  try {
    report.value = await adminApi.report({
      startDate: dateRange.value[0],
      endDate: dateRange.value[1],
    })
  } finally {
    loading.value = false
  }
}

/** 情感分析饼图 */
const sentimentPieOption = computed(() => ({
  tooltip: { trigger: 'item' },
  series: [{
    type: 'pie', radius: ['45%', '75%'],
    label: { formatter: '{b}\n{d}%' },
    data: [
      { name: '积极', value: report.value.sentimentAnalysis?.positive || 0, itemStyle: { color: '#67c23a' } },
      { name: '中性', value: report.value.sentimentAnalysis?.neutral || 0, itemStyle: { color: '#409eff' } },
      { name: '消极', value: report.value.sentimentAnalysis?.negative || 0, itemStyle: { color: '#f56c6c' } },
    ],
  }],
}))

/** 话题关注度柱状图 */
const topicBarOption = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { top: 10, right: 20, bottom: 30, left: 80 },
  xAxis: { type: 'value' },
  yAxis: {
    type: 'category',
    data: (report.value.topicAnalysis || []).map(i => i.name).reverse(),
    inverse: true,
  },
  series: [{
    type: 'bar',
    data: (report.value.topicAnalysis || []).map(i => i.value).reverse(),
    itemStyle: { color: 'var(--primary)', borderRadius: [0, 6, 6, 0] },
  }],
}))

/** 时段分布饼图 */
const timePieOption = computed(() => ({
  tooltip: { trigger: 'item' },
  series: [{
    type: 'pie', radius: ['50%', '75%'],
    label: { formatter: '{b}: {c}次' },
    data: [
      { name: '上午', value: report.value.timeDistribution?.morning || 0, itemStyle: { color: '#e6a23c' } },
      { name: '下午', value: report.value.timeDistribution?.afternoon || 0, itemStyle: { color: '#409eff' } },
      { name: '晚上', value: report.value.timeDistribution?.evening || 0, itemStyle: { color: '#8b5cf6' } },
    ],
  }],
}))
</script>

<style scoped>
.report-page { max-width: 1200px; }
.page-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; flex-wrap: wrap; gap: 12px; }
.page-top h2 { font-size: 22px; }
.report-filter { display: flex; gap: 8px; }
.report-summary { margin-bottom: 28px; }
.report-summary p { margin: 4px 0; font-size: 14px; }
.report-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 24px; }
.report-card {
  background: var(--bg-card); border-radius: var(--radius-md); padding: 24px; border: 1px solid var(--border);
}
.report-card h4 { font-size: 16px; margin-bottom: 16px; }
.recommendations { display: flex; flex-direction: column; gap: 14px; }
.rec-item { display: flex; align-items: flex-start; gap: 8px; font-size: 14px; color: var(--text-secondary); line-height: 1.7; }

@media (max-width: 768px) { .report-grid { grid-template-columns: 1fr; } }
</style>
