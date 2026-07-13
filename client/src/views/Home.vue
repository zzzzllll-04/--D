<!--
  灵山圣境智慧景区 - 首页
  展示景区数字人核心功能和入口导航
-->
<template>
  <div class="home-page">
    <!-- 主视觉英雄区 -->
    <header class="hero">
      <div class="hero-overlay"></div>
      <div class="hero-content">
        <h1 class="hero-title">
          <span class="gradient-text">灵山圣境</span>
        </h1>
        <p class="hero-subtitle">智慧景区 · AI数字人导游</p>
        <p class="hero-desc">以千年佛韵为魂，以智能科技为翼，开启一场沉浸式的灵山智慧之旅</p>
        <div class="hero-actions">
          <el-button type="warning" size="large" round class="enter-btn" @click="$router.push('/chat')">
            <el-icon><ChatDotRound /></el-icon>
            与数字人对话
          </el-button>
          <el-button size="large" round class="explore-btn" @click="$router.push('/spots')">
            <el-icon><Place /></el-icon>
            探索景点
          </el-button>
          <el-button size="large" round class="admin-btn" @click="$router.push('/admin')">
            <el-icon><Setting /></el-icon>
            管理后台
          </el-button>
        </div>
      </div>
      <div class="scroll-hint">
        <el-icon><ArrowDown /></el-icon>
        向下滚动了解更多
      </div>
    </header>

    <!-- 智慧服务功能区 -->
    <section class="features">
      <h2 class="section-title">智慧服务</h2>
      <div class="feature-grid">
        <div class="feature-card card-hover" @click="$router.push('/chat')">
          <div class="feature-icon">
            <el-icon :size="40"><ChatDotRound /></el-icon>
          </div>
          <h3>智能语音对话</h3>
          <p>支持语音/文本双输入，AI数字人实时应答，口型表情同步呈现，打造沉浸式交互体验</p>
        </div>
        <div class="feature-card card-hover" @click="$router.push('/qa')">
          <div class="feature-icon">
            <el-icon :size="40"><QuestionFilled /></el-icon>
          </div>
          <h3>智能问答讲解</h3>
          <p>覆盖景区历史、文化内涵、景点特色，数字人精准解答每一个关于灵山的问询</p>
        </div>
        <div class="feature-card card-hover" @click="$router.push('/recommend')">
          <div class="feature-icon">
            <el-icon :size="40"><StarFilled /></el-icon>
          </div>
          <h3>个性化推荐</h3>
          <p>根据您的兴趣偏好，智能推荐专属游览路线，调整讲解重点和内容深度</p>
        </div>
        <div class="feature-card card-hover" @click="$router.push('/spots')">
          <div class="feature-icon">
            <el-icon :size="40"><Place /></el-icon>
          </div>
          <h3>全景导览</h3>
          <p>沉浸式探索灵山胜境与拈花湾的每一处美景，深入了解佛教文化的博大精深</p>
        </div>
      </div>
    </section>

    <!-- 底部信息栏 -->
    <footer class="site-footer">
      <p>灵山圣境智慧景区 · AI数字人导游系统</p>
      <p class="sub">以科技传承千年佛教文化 · 让每一段旅程都充满智慧</p>
    </footer>
  </div>
</template>

<script setup>
</script>

<style scoped>
.home-page { min-height: 100vh; }

/* ========== 英雄区 ========== */
.hero {
  position: relative; height: 100vh; display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #1a1510 0%, #2c2416 30%, #1a1510 60%, #2c1810 100%);
  overflow: hidden;
}
.hero-overlay {
  position: absolute; inset: 0;
  background: radial-gradient(ellipse at 50% 40%, rgba(200,164,92,0.15) 0%, transparent 70%),
              radial-gradient(ellipse at 80% 80%, rgba(139,105,20,0.1) 0%, transparent 60%);
}
.hero-content {
  position: relative; z-index: 1; text-align: center; padding: 0 20px; max-width: 800px;
}
.hero-title {
  font-size: 72px; font-weight: 700; margin-bottom: 16px; letter-spacing: 12px;
  animation: fadeInUp 1s ease;
}
.hero-subtitle {
  color: var(--primary-light); font-size: 24px; margin-bottom: 12px;
  animation: fadeInUp 1s ease 0.2s both;
}
.hero-desc {
  color: var(--text-light); font-size: 16px; margin-bottom: 48px;
  animation: fadeInUp 1s ease 0.4s both;
}
.hero-actions {
  display: flex; gap: 16px; justify-content: center; flex-wrap: wrap;
  animation: fadeInUp 1s ease 0.6s both;
}
.enter-btn { background: var(--gradient-primary); border: none; color: #fff; padding: 14px 36px !important; font-size: 16px; }
.explore-btn { border: 2px solid var(--primary); color: var(--primary); padding: 14px 36px !important; }
.admin-btn { border: 2px solid rgba(255,255,255,0.3); color: rgba(255,255,255,0.7); padding: 14px 36px !important; }
.scroll-hint {
  position: absolute; bottom: 40px; color: var(--text-light); font-size: 13px;
  display: flex; flex-direction: column; align-items: center; gap: 8px; animation: bounce 2s infinite;
}

/* ========== 功能区 ========== */
.features { padding: 100px 40px; background: var(--bg-primary); }
.section-title { text-align: center; font-size: 36px; font-weight: 600; color: var(--text-primary); margin-bottom: 60px; }
.feature-grid {
  display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 32px;
  max-width: 1200px; margin: 0 auto;
}
.feature-card {
  background: var(--bg-card); border-radius: var(--radius-lg); padding: 40px 28px;
  text-align: center; cursor: pointer; border: 1px solid var(--border);
}
.feature-icon {
  width: 80px; height: 80px; border-radius: 50%; margin: 0 auto 24px;
  display: flex; align-items: center; justify-content: center;
  background: var(--gradient-primary); color: #fff;
}
.feature-card h3 { font-size: 20px; margin-bottom: 12px; color: var(--text-primary); }
.feature-card p { color: var(--text-secondary); line-height: 1.8; font-size: 14px; }

/* ========== 底部 ========== */
.site-footer {
  text-align: center; padding: 40px; background: var(--bg-secondary);
  color: var(--text-secondary); font-size: 14px;
}
.site-footer .sub { font-size: 12px; margin-top: 8px; color: var(--text-light); }
</style>
