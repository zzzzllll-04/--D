<!--
  灵山圣境智慧景区 - 根组件
  根据路由区分游客端和后台管理端的布局
-->
<template>
  <div id="app" :class="{ 'admin-app': $route.path.startsWith('/admin') }">
    <router-view />
  </div>
</template>

<script setup>
</script>

<style>
#app {
  min-height: 100vh;
  font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif;
}
.admin-app {
  background: var(--bg-secondary);
}
</style>
