<!--
  数字人形象管理页面 - 外观配置、服装管理、声音设置
-->
<template>
  <div class="avatar-page" v-loading="loading">
    <div class="page-top">
      <h2>数字人形象管理</h2>
      <el-upload :before-upload="handleUpload" :show-file-list="false" accept="image/*,.vrm">
        <el-button type="warning">
          <el-icon><Upload /></el-icon> 上传形象文件
        </el-button>
      </el-upload>
    </div>

    <!-- 当前形象展示区 -->
    <div class="avatar-preview">
      <div class="preview-left">
        <div class="preview-frame">
          <el-icon :size="60" color="var(--primary-light)"><User /></el-icon>
          <p>{{ activeAvatar?.name || '灵山导游 · 小灵' }}</p>
        </div>
      </div>
      <div class="preview-right">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="形象名称">{{ activeAvatar?.name || '未设置' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="activeAvatar?.active ? 'success' : 'info'" size="small">
              {{ activeAvatar?.active ? '已激活' : '未激活' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="VRM模型">{{ activeAvatar?.vrmPath || '未上传' }}</el-descriptions-item>
          <el-descriptions-item label="语音模型">{{ activeAvatar?.voiceModel || '默认' }}</el-descriptions-item>
          <el-descriptions-item label="语速">{{ activeAvatar?.voiceSpeed || 1.0 }}x</el-descriptions-item>
          <el-descriptions-item label="语调">{{ activeAvatar?.voicePitch || 1.0 }}x</el-descriptions-item>
          <el-descriptions-item label="欢迎语" :span="2">{{ activeAvatar?.welcomeMessage || '未设置' }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </div>

    <!-- 实时预览 + 配置表单 -->
    <div class="config-layout">
      <div class="config-left">
        <h4>形象参数配置</h4>
        <el-form :model="configForm" label-width="100px">
        <el-form-item label="形象名称">
          <el-input v-model="configForm.name" placeholder="请输入形象名称" />
        </el-form-item>
        <el-form-item label="VRM模型">
          <el-select v-model="configForm.vrmPath" placeholder="选择数字人模型" style="width: 100%">
            <el-option label="🏛️ 僧人导游（默认）" value="/vrm/monk.vrm" />
            <el-option label="✨ 灵山AI形象" value="/vrm/lingshan-ai.vrm" />
            <el-option label="🌟 小灵（备用）" value="/vrm-models/ling-shan.vrm" />
          </el-select>
        </el-form-item>
        <el-form-item label="语音模型">
          <el-select v-model="configForm.voiceModel" placeholder="选择语音风格">
            <el-option label="温婉女声" value="female_warm" />
            <el-option label="清亮女声" value="female_clear" />
            <el-option label="庄重男声" value="male_deep" />
            <el-option label="亲和男声" value="male_warm" />
          </el-select>
        </el-form-item>
        <el-form-item label="语速">
          <el-slider v-model="configForm.voiceSpeed" :min="0.5" :max="2.0" :step="0.1" show-input />
        </el-form-item>
        <el-form-item label="语调">
          <el-slider v-model="configForm.voicePitch" :min="0.5" :max="2.0" :step="0.1" show-input />
        </el-form-item>
        <el-divider content-position="left">姿态校准</el-divider>
        <el-form-item label="朝向角度">
          <div class="pose-row">
            <el-slider v-model="configForm.rotationY" :min="-3.14" :max="3.14" :step="0.01" style="flex:1" show-input />
            <el-button type="primary" size="small" @click="flipRotation" style="margin-left:12px">
              翻转180°
            </el-button>
          </div>
          <div class="pose-hint">0 = 模型原始朝向；3.14 ≈ 旋转180° 面向用户。上传新模型后建议点击「自动校准」。</div>
        </el-form-item>
        <el-form-item label="垂直位置">
          <el-slider v-model="configForm.positionY" :min="-1.5" :max="0" :step="0.01" show-input />
        </el-form-item>
        <el-form-item label="手臂校准">
          <el-switch v-model="configForm.reverseArmParams" active-text="反转手臂参数" inactive-text="默认参数" />
          <div class="pose-hint">若手臂姿态与默认模型不一致（如手臂向外张开），请切换此选项。</div>
        </el-form-item>
        <el-form-item label="自动校准">
          <el-button type="primary" :loading="calibrating" @click="runAutoCalibrate">
            自动检测姿态参数
          </el-button>
          <span v-if="calibrateHint" class="calibrate-hint">{{ calibrateHint }}</span>
        </el-form-item>
        <el-form-item label="欢迎语">
          <el-input v-model="configForm.welcomeMessage" type="textarea" :rows="3"
                    placeholder="阿弥陀佛，欢迎施主来到灵山圣境，我是您的智慧导游小灵..." />
        </el-form-item>
        <el-form-item>
          <el-button type="warning" @click="saveConfig">保存配置</el-button>
          <el-button type="success" @click="activateAvatar" v-if="activeAvatar?.id">设为激活</el-button>
        </el-form-item>
      </el-form>
      </div>
      <div class="config-right">
        <h4>实时预览</h4>
        <iframe ref="previewFrame" :src="previewUrl" class="preview-iframe" frameborder="0"></iframe>
        <div class="preview-hint">保存配置后刷新预览</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { avatarApi } from '@/api'
import { ElMessage } from 'element-plus'
import {
  calibrateVrmFromUrl,
  getPresetForPath,
  STANDARD_POSE,
  MODEL_PRESETS,
} from '@/utils/vrmPoseStandardizer.js'

const loading = ref(false)
const calibrating = ref(false)
const calibrateHint = ref('')
const activeAvatar = ref(null)
const previewFrame = ref(null)
const previewUrl = ref('/visitor/chat?preview=1')

const configForm = reactive({
  name: '',
  vrmPath: '',
  voiceModel: 'female_warm',
  voiceSpeed: 1.0,
  voicePitch: 1.0,
  welcomeMessage: '阿弥陀佛，欢迎施主来到灵山圣境！我是您的智慧导游小灵，愿为您解惑引路，伴您畅游灵山。',
  rotationY: STANDARD_POSE.rotationY,
  positionY: STANDARD_POSE.positionY,
  reverseArmParams: STANDARD_POSE.reverseArmParams,
})

/** 切换 VRM 模型时应用已知预设 */
watch(() => configForm.vrmPath, (path) => {
  if (!path) return
  if (MODEL_PRESETS[path]) {
    const preset = getPresetForPath(path)
    configForm.rotationY = preset.rotationY
    configForm.positionY = preset.positionY
    configForm.reverseArmParams = preset.reverseArmParams
    calibrateHint.value = '已应用该模型的出厂预设'
  }
})

onMounted(async () => {
  loading.value = true
  try {
    activeAvatar.value = await avatarApi.active()
    if (activeAvatar.value) {
      configForm.name = activeAvatar.value.name || ''
      configForm.vrmPath = activeAvatar.value.vrmPath || ''
      configForm.voiceModel = activeAvatar.value.voiceModel || 'female_warm'
      configForm.voiceSpeed = activeAvatar.value.voiceSpeed || 1.0
      configForm.voicePitch = activeAvatar.value.voicePitch || 1.0
      configForm.welcomeMessage = activeAvatar.value.welcomeMessage || configForm.welcomeMessage
      configForm.rotationY = activeAvatar.value.rotationY ?? STANDARD_POSE.rotationY
      configForm.positionY = activeAvatar.value.positionY ?? STANDARD_POSE.positionY
      configForm.reverseArmParams = activeAvatar.value.reverseArmParams ?? STANDARD_POSE.reverseArmParams
    }
  } finally {
    loading.value = false
  }
})

async function runAutoCalibrate() {
  if (!configForm.vrmPath) {
    ElMessage.warning('请先选择或上传 VRM 模型')
    return
  }
  calibrating.value = true
  calibrateHint.value = ''
  try {
    const result = await calibrateVrmFromUrl(configForm.vrmPath)
    configForm.rotationY = result.rotationY
    configForm.positionY = result.positionY
    configForm.reverseArmParams = result.reverseArmParams
    const { autoDetected } = result
    calibrateHint.value = `检测完成：朝向 ${autoDetected.rotationY.toFixed(2)}，高度 ${autoDetected.positionY.toFixed(2)}，手臂${autoDetected.reverseArmParams ? '需反转' : '正常'}`
    ElMessage.success('姿态参数已自动校准')
  } catch (e) {
    ElMessage.error('自动校准失败：' + (e.message || '未知错误'))
  } finally {
    calibrating.value = false
  }
}

function flipRotation() {
  configForm.rotationY = Math.abs(configForm.rotationY) < 0.1 ? Math.PI : 0
}

async function saveConfig() {
  try {
    if (activeAvatar.value?.id) {
      await avatarApi.update(activeAvatar.value.id, configForm)
      ElMessage.success('形象配置保存成功')
    } else {
      const created = await avatarApi.create(configForm)
      activeAvatar.value = created
      ElMessage.success('形象配置创建成功')
    }
    // 刷新预览
    if (previewFrame.value) {
      previewFrame.value.src = previewFrame.value.src
    }
  } catch { ElMessage.error('保存失败') }
}

async function activateAvatar() {
  if (!activeAvatar.value?.id) return
  try {
    await avatarApi.update(activeAvatar.value.id, { ...configForm, active: true })
    ElMessage.success('已设为当前激活形象')
  } catch { ElMessage.error('操作失败') }
}

async function handleUpload(file) {
  const fd = new FormData()
  fd.append('file', file)
  try {
    const res = await avatarApi.upload(fd)
    if (file.name.endsWith('.vrm')) {
      configForm.vrmPath = res.path || res.url
      // 上传新模型后自动执行姿态校准
      await runAutoCalibrate()
    }
    ElMessage.success('文件上传成功')
    // 自动保存配置（如果有名称时创建，已有记录时更新）
    if (activeAvatar.value?.id) {
      await avatarApi.update(activeAvatar.value.id, configForm)
    } else if (configForm.name) {
      const created = await avatarApi.create(configForm)
      activeAvatar.value = created
    }
  } catch { ElMessage.error('上传失败') }
  return false
}
</script>

<style scoped>
.avatar-page { max-width: 1000px; }
.page-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-top h2 { font-size: 22px; }
.avatar-preview {
  display: flex; gap: 24px; margin-bottom: 32px;
  background: var(--bg-card); border-radius: var(--radius-md); padding: 24px; border: 1px solid var(--border);
}
.preview-left { flex-shrink: 0; }
.preview-frame {
  width: 200px; height: 240px; border-radius: var(--radius-md);
  background: linear-gradient(135deg, #1a1510, #2c2416);
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 12px; color: var(--primary-light);
}
.preview-right { flex: 1; }
.config-layout {
  display: flex; gap: 24px;
  background: var(--bg-card); border-radius: var(--radius-md); padding: 24px; border: 1px solid var(--border);
}
.config-left { flex: 1; }
.config-left h4 { font-size: 17px; margin-bottom: 20px; }
.config-right {
  width: 420px; flex-shrink: 0;
  display: flex; flex-direction: column;
}
.config-right h4 { font-size: 17px; margin-bottom: 12px; }
.preview-iframe {
  width: 100%; height: 480px; border-radius: var(--radius-md);
  background: linear-gradient(135deg, #1a1510, #2c2416);
}
.preview-hint { font-size: 12px; color: var(--text-secondary); text-align: center; margin-top: 8px; }
.pose-row { display: flex; align-items: center; }
.pose-hint { font-size: 12px; color: var(--text-secondary); margin-top: 4px; }
.calibrate-hint { font-size: 12px; color: var(--primary-light); margin-left: 12px; }
@media (max-width: 900px) {
  .config-layout { flex-direction: column; }
  .config-right { width: 100%; }
  .preview-iframe { height: 360px; }
}
</style>
