<!--
  个性化推荐页面 - 基于游客兴趣偏好推荐游览路线
  支持兴趣选择和自定义偏好，生成个性化游览建议
-->
<template>
  <div class="recommend-page">
    <el-button text class="back-link" @click="$router.push('/')">
      <el-icon><ArrowLeft /></el-icon> 返回首页
    </el-button>

    <div class="page-top">
      <h2>个性化游览推荐</h2>
      <p>请选择您的兴趣偏好，小灵将为您定制专属游览路线</p>
    </div>

    <!-- 兴趣选择 -->
    <div class="interest-select">
      <div v-for="opt in interestOptions" :key="opt.value"
           :class="['interest-card', { active: selected.includes(opt.value) }]"
           @click="toggleInterest(opt.value)">
        <div class="interest-icon">
          <el-icon :size="32"><component :is="opt.icon" /></el-icon>
        </div>
        <h4>{{ opt.label }}</h4>
        <p>{{ opt.desc }}</p>
      </div>
    </div>

    <!-- 生成推荐按钮 -->
    <div class="recommend-action">
      <el-button type="warning" size="large" :disabled="selected.length === 0" @click="generatePlan">
        <el-icon><MagicStick /></el-icon> 生成专属游览方案
      </el-button>
    </div>

    <!-- 生成的推荐结果 -->
    <div v-if="planGenerated" class="plan-result">
      <el-alert title="您的专属游览方案已生成！" type="success" :closable="false" />

      <div class="plan-section">
        <h4><el-icon><MapLocation /></el-icon> 推荐路线</h4>
        <div class="route-steps">
          <div v-for="(step, i) in routeSteps" :key="i" class="route-step">
            <div class="step-num">{{ i + 1 }}</div>
            <div class="step-content">
              <h5>{{ step.name }}</h5>
              <p>{{ step.desc }}</p>
            </div>
          </div>
        </div>
      </div>

      <div class="plan-section">
        <h4><el-icon><Star /></el-icon> 讲解重点</h4>
        <ul class="key-points">
          <li v-for="(pt, i) in keyPoints" :key="i">{{ pt }}</li>
        </ul>
      </div>

      <div class="plan-section">
        <h4><el-icon><Clock /></el-icon> 建议时长</h4>
        <p>{{ suggestedTime }}</p>
      </div>

      <!-- 相关景点展示 -->
      <div class="plan-section">
        <h4><el-icon><Place /></el-icon> 重点推荐景点</h4>
        <div class="spot-mini-grid">
          <div v-for="spot in recommendedSpots.slice(0, 6)" :key="spot.id"
               class="spot-mini" @click="$router.push(`/spot/${spot.id}`)">
            <el-icon :size="28"><Place /></el-icon>
            <span>{{ spot.name }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { spotApi } from '@/api'

const selected = ref([])
const planGenerated = ref(false)
const recommendedSpots = ref([])
const routeSteps = ref([])
const keyPoints = ref([])
const suggestedTime = ref('')

const interestOptions = [
  { value: 'history', label: '历史爱好者', desc: '对佛教历史、文化传承和古建筑有浓厚兴趣', icon: 'Reading' },
  { value: 'nature', label: '自然风光迷', desc: '喜爱自然景观、园林花卉和山水风光', icon: 'Sunny' },
  { value: 'culture', label: '佛教文化', desc: '希望深入了解佛教文化、禅修和宗教艺术', icon: 'Moon' },
  { value: 'photo', label: '摄影打卡', desc: '热衷于摄影创作，寻找最佳拍摄点位', icon: 'Camera' },
  { value: 'family', label: '亲子家庭', desc: '携带老人小孩，需要轻松舒适的游览体验', icon: 'UserFilled' },
  { value: 'foodie', label: '美食探索', desc: '喜爱品尝地方美食，关注餐饮体验', icon: 'Dish' },
]

function toggleInterest(val) {
  const idx = selected.value.indexOf(val)
  if (idx >= 0) selected.value.splice(idx, 1)
  else selected.value.push(val)
}

async function generatePlan() {
  const params = { interest: selected.value[0] }
  try {
    recommendedSpots.value = await spotApi.list(params)
  } catch {
    recommendedSpots.value = []
  }

  // 根据选择的兴趣生成路线和讲解重点
  const interest = selected.value[0] || 'history'

  const plans = {
    history: {
      steps: [
        { name: '灵山大照壁', desc: '从赵朴初题字开始，感受灵山的文化底蕴' },
        { name: '佛足坛', desc: '瞻仰佛祖脚印，了解佛教圣迹文化' },
        { name: '五智门', desc: '解读六度波罗蜜的佛教智慧' },
        { name: '祥符禅寺', desc: '探访千年古刹，了解灵山佛教历史' },
        { name: '灵山大佛', desc: '登顶抱佛脚，感受88米大佛的庄严' },
        { name: '五印坛城', desc: '领略藏传佛教建筑的艺术魅力' },
      ],
      points: ['唐代玄奘法师与灵山的渊源', '灵山大佛的建造过程与象征意义', '禅宗文化在江南的传播与发展', '佛教建筑艺术的跨文化融合'],
      time: '建议时长：5-6小时（含登顶大佛和用餐时间）',
    },
    nature: {
      steps: [
        { name: '菩提大道', desc: '漫步印度菩提树拱廊，感受自然禅意' },
        { name: '九龙灌浴', desc: '观赏动态喷泉表演，感受水景魅力' },
        { name: '灵山大佛观景台', desc: '登高望远，俯瞰太湖山水画卷' },
        { name: '曼飞龙塔', desc: '欣赏白塔周围的园林景观' },
        { name: '拈花湾梵天花海', desc: '沉浸式体验禅意花海景观' },
        { name: '五灯湖', desc: '湖边漫步，欣赏水景倒影' },
      ],
      points: ['灵山与太湖的地理关系', '菩提树的象征意义', '景区内的植物景观特色', '四季景观变化与最佳观赏期'],
      time: '建议时长：4-5小时',
    },
    culture: {
      steps: [
        { name: '五明桥', desc: '理解佛教五明智慧的深刻内涵' },
        { name: '佛足坛', desc: '解读佛足32种吉祥瑞相' },
        { name: '梵宫', desc: '欣赏星空穹顶与琉璃壁画' },
        { name: '五印坛城', desc: '体验藏传佛教仪式与转经筒祈福' },
        { name: '灵山精舍', desc: '感受禅意生活与静修氛围' },
        { name: '拈花湾拈花堂', desc: '体验禅坐、抄经等文化活动' },
      ],
      points: ['佛教核心教义与灵山景点的对应关系', '唐、藏、东南亚佛教建筑的风格差异', '佛教法器与符号的象征意义', '禅修文化在当代生活中的实践'],
      time: '建议时长：6小时（含梵宫《吉祥颂》演出）',
    },
  }

  const plan = plans[interest] || plans.history
  routeSteps.value = plan.steps
  keyPoints.value = plan.points
  suggestedTime.value = plan.time
  planGenerated.value = true
}
</script>

<style scoped>
.recommend-page { max-width: 1000px; margin: 0 auto; padding: 24px; }
.back-link { margin-bottom: 16px; }
.page-top { margin-bottom: 32px; text-align: center; }
.page-top h2 { font-size: 28px; margin-bottom: 8px; }
.page-top p { color: var(--text-secondary); }
.interest-select { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 16px; margin-bottom: 32px; }
.interest-card {
  background: var(--bg-card); border-radius: var(--radius-md); padding: 28px 20px; text-align: center;
  border: 2px solid var(--border); cursor: pointer; transition: all 0.3s;
}
.interest-card:hover { border-color: var(--primary-light); }
.interest-card.active { border-color: var(--primary); background: var(--bg-secondary); }
.interest-icon {
  width: 60px; height: 60px; border-radius: 50%; margin: 0 auto 12px;
  background: var(--gradient-primary); color: #fff; display: flex; align-items: center; justify-content: center;
}
.interest-card h4 { font-size: 16px; margin-bottom: 8px; }
.interest-card p { font-size: 13px; color: var(--text-light); line-height: 1.5; }
.recommend-action { text-align: center; margin-bottom: 40px; }
.plan-result { background: var(--bg-card); border-radius: var(--radius-md); padding: 28px; border: 1px solid var(--border); }
.plan-section { margin-bottom: 28px; }
.plan-section h4 { font-size: 18px; color: var(--primary-dark); margin-bottom: 16px; display: flex; align-items: center; gap: 8px; }
.route-steps { display: flex; flex-direction: column; gap: 12px; }
.route-step { display: flex; gap: 16px; align-items: flex-start; }
.step-num {
  width: 32px; height: 32px; border-radius: 50%; background: var(--gradient-primary); color: #fff;
  display: flex; align-items: center; justify-content: center; font-weight: 600; font-size: 14px; flex-shrink: 0;
}
.step-content h5 { font-size: 15px; margin-bottom: 4px; }
.step-content p { font-size: 13px; color: var(--text-secondary); }
.key-points { padding-left: 20px; }
.key-points li { margin-bottom: 8px; color: var(--text-secondary); }
.spot-mini-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(140px, 1fr)); gap: 12px; }
.spot-mini {
  background: var(--bg-secondary); border-radius: var(--radius-sm); padding: 16px; text-align: center;
  cursor: pointer; font-size: 13px; transition: transform 0.2s;
}
.spot-mini:hover { transform: translateY(-2px); }
</style>
