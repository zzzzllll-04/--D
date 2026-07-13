<!--
  数字人智能对话页面 - 游客核心交互界面
  支持文本输入和语音输入双模式，数字人实时应答
  包含VRM 3D数字人展示区（左侧）和对话区（右侧）
-->
<template>
  <div class="chat-page">
    <el-container class="chat-container">
      <!-- 顶部导航栏 -->
      <el-header class="chat-header">
        <el-button text @click="$router.push('/')" class="back-btn">
          <el-icon><ArrowLeft /></el-icon> 返回首页
        </el-button>
        <h2>灵山圣境 · 智慧数字人</h2>
        <div class="header-right">
          <!-- 声线选择器 -->
          <VoiceSelector 
            :voices="availableVoices"
            :selected-voice-id="selectedVoiceId"
            :voice-params="voiceParams"
            @update:selected-voice-id="handleVoiceChange"
            @update:voice-params="handleVoiceParamsChange"
            @preview="previewVoice"
          />
          <!-- 语音解说开关 -->
          <div class="voice-toggle" role="switch" :aria-checked="voiceEnabled" tabindex="0"
               @click="toggleVoice" @keydown.enter="toggleVoice" @keydown.space.prevent="toggleVoice">
            <el-icon class="voice-icon"><Headset /></el-icon>
            <span class="voice-label">{{ voiceEnabled ? '语音解说已开启' : '语音解说已关闭' }}</span>
            <div class="toggle-switch" :class="{ active: voiceEnabled }">
              <div class="toggle-slider"></div>
            </div>
          </div>
          <el-tag type="warning" effect="dark">AI在线</el-tag>
        </div>
      </el-header>

      <el-container class="chat-body">
        <!-- 左侧：数字人形象展示区 -->
        <el-aside class="avatar-panel" width="420px">
          <div class="avatar-display">
            <div class="avatar-frame">
              <div class="avatar-placeholder">
                <!-- 数字人3D展示区域（VRM模型加载后替换此占位） -->
                <canvas class="avatar-canvas" id="vrm-canvas"></canvas>
                <div class="avatar-circle" v-if="!vrmLoaded">
                  <el-icon :size="80"><UserFilled /></el-icon>
                </div>
                <div class="avatar-wave"></div>
              </div>
              <div class="expression-label">{{ currentExpression }}</div>
            </div>
            <div class="avatar-name">{{ avatarName }}</div>
            <div class="avatar-status">
              <span class="status-dot"></span> {{ statusText }}
            </div>
          </div>

          <!-- 快捷提问按钮 -->
          <div class="quick-actions">
            <el-button class="action-btn" @click="quickAsk('灵山胜境的门票多少钱？')">
              <el-icon><PriceTag /></el-icon> 门票价格
            </el-button>
            <el-button class="action-btn" @click="quickAsk('灵山有什么推荐的游览路线？')">
              <el-icon><MapLocation /></el-icon> 游览路线
            </el-button>
            <el-button class="action-btn" @click="quickAsk('灵山大佛有多高？有什么特色？')">
              <el-icon><Histogram /></el-icon> 大佛介绍
            </el-button>
            <el-button class="action-btn" @click="quickAsk('九龙灌浴表演是什么时候？')">
              <el-icon><VideoPlay /></el-icon> 演出时间
            </el-button>
          </div>

          <!-- 输入模式切换 -->
          <div class="input-mode-switch">
            <el-radio-group v-model="inputMode" size="small">
              <el-radio-button value="text">
                <el-icon><Edit /></el-icon> 文本
              </el-radio-button>
              <el-radio-button value="voice">
                <el-icon><Microphone /></el-icon> 语音
              </el-radio-button>
            </el-radio-group>
          </div>

          <!-- 动画参数面板 -->
          <div class="anim-params" v-if="showAnimParams">
            <div class="param-group">
              <label>motion_scale: {{ animCtrl?.motionScale?.toFixed(1) }}</label>
              <input type="range" min="0.2" max="2" step="0.1"
                :value="animCtrl?.motionScale || 1"
                @input="animCtrl && (animCtrl.motionScale = +$event.target.value)" />
            </div>
            <div class="param-group">
              <label>random: {{ animCtrl?.randomness?.toFixed(2) }}</label>
              <input type="range" min="0" max="1" step="0.05"
                :value="animCtrl?.randomness || 0.15"
                @input="animCtrl && (animCtrl.randomness = +$event.target.value)" />
            </div>
            <div class="param-group">
              <label>blend_time: {{ animCtrl?.defaultBlendTime?.toFixed(2) }}s</label>
              <input type="range" min="0.1" max="1.5" step="0.05"
                :value="animCtrl?.defaultBlendTime || 0.4"
                @input="animCtrl && (animCtrl.defaultBlendTime = +$event.target.value)" />
            </div>
            <div class="param-state">
              状态: <el-tag size="small">{{ behaviorSM?.state || 'idle' }}</el-tag>
              层数: <el-tag size="small">{{ animCtrl?.activeLayerCount || 0 }}</el-tag>
            </div>
          </div>
          <el-button class="params-toggle" text @click="showAnimParams = !showAnimParams">
            <el-icon><Setting /></el-icon>
          </el-button>
        </el-aside>

        <!-- 右侧：对话区域 -->
        <el-main class="chat-main">
          <div class="message-list" ref="msgList">
            <!-- 欢迎提示 -->
            <div v-if="messages.length === 0" class="welcome-msg">
              <div class="welcome-icon">
                <el-icon :size="48"><ChatLineSquare /></el-icon>
              </div>
              <h3>阿弥陀佛，欢迎施主来到灵山圣境</h3>
              <p>我是您的智慧导游"小灵"，您可向小僧提问任何关于灵山胜境的问题</p>
              <p class="hint">支持文本输入和语音输入，请开启您的灵山智慧之旅</p>
            </div>

            <!-- 消息列表 -->
            <div v-for="(msg, idx) in messages" :key="idx"
                 :class="['message', msg.role === 'user' ? 'user-msg' : 'ai-msg']">
              <div class="msg-avatar">
                <el-avatar v-if="msg.role === 'user'" :size="36" icon="UserFilled" />
                <el-avatar v-else :size="36" icon="Service" style="background: var(--gradient-primary);" />
              </div>
              <div class="msg-content">
                <div class="msg-text">{{ msg.content }}</div>
                <div v-if="msg.role === 'ai' && msg.references?.length" class="msg-refs">
                  <el-tag v-for="ref in msg.references" :key="ref" size="small" type="warning" effect="plain">
                    {{ ref }}
                  </el-tag>
                </div>
                <div class="msg-time">{{ msg.time }}</div>
              </div>
            </div>

            <!-- 加载动画（打字机效果） -->
            <div v-if="loading" class="message ai-msg">
              <div class="msg-avatar">
                <el-avatar :size="36" icon="Service" style="background: var(--gradient-primary);" />
              </div>
              <div class="msg-content typing-indicator">
                <span></span><span></span><span></span>
              </div>
            </div>
          </div>

          <!-- 输入区域 -->
          <div class="input-area">
            <div v-if="inputMode === 'text'" class="text-input">
              <el-input
                v-model="inputText"
                placeholder="请输入您的问题..."
                @keydown.enter="sendMessage"
                :disabled="loading"
                size="large"
                clearable
              >
                <template #append>
                  <el-button @click="sendMessage" :disabled="loading" type="warning">
                    <el-icon><Promotion /></el-icon> 发送
                  </el-button>
                </template>
              </el-input>
            </div>

            <div v-else class="voice-input">
              <el-button
                :type="isRecording ? 'danger' : 'warning'"
                :class="['voice-btn', { recording: isRecording }]"
                @mousedown="startVoiceRecord"
                @mouseup="stopVoiceRecord"
                @mouseleave="stopVoiceRecord"
                size="large"
                circle
                :disabled="loading"
              >
                <el-icon :size="28"><Microphone /></el-icon>
              </el-button>
              <p class="voice-hint">{{ isRecording ? '正在聆听...松开发送' : '按住说话' }}</p>
            </div>
          </div>
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script setup>
/**
 * 数字人对话页面 - SMPL骨骼动画系统集成
 * =============================================
 * 架构：
 *   AnimationController → 骨骼动画播放/混合引擎
 *   MicroMotionLayer   → 微动作叠加层
 *   BehaviorStateMachine → 状态机(绑定语音/文本触发)
 */
import { ref, nextTick, onMounted, onBeforeUnmount, reactive } from 'vue'
import { chatApi, publicApi } from '@/api'
import * as THREE from 'three'
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js'
import { VRMLoaderPlugin } from '@pixiv/three-vrm'
import { AnimationController } from '@/animations/animationController.js'
import { MicroMotionLayer } from '@/animations/microMotion.js'
import { BehaviorStateMachine } from '@/animations/stateMachine.js'
import { ExpressionSyncController } from '@/animations/ExpressionSyncController.js'
import { Headset } from '@element-plus/icons-vue'
import VoiceSelector from '@/components/VoiceSelector.vue'

// ==================== 会话状态 ====================
const messages = ref([])
const inputText = ref('')
const inputMode = ref('text')
const loading = ref(false)
const isRecording = ref(false)
const msgList = ref(null)
const sessionId = ref('')
const vrmLoaded = ref(false)
const avatarName = ref('灵山导游 · 小灵')
const statusText = ref('在线待命中')
const currentExpression = ref('微笑')
const showAnimParams = ref(false)
const voiceEnabled = ref(true) // 语音解说开关状态

// ==================== 声线配置 ====================
const availableVoices = ref([])
const selectedVoiceId = ref(null)
const voiceParams = reactive({
  rate: 0.95,
  pitch: 1.0,
  volume: 0.9
})

// ==================== Three.js / VRM ====================
let vrmScene, vrmCamera, vrmRenderer, vrmModel, vrmLookTarget, vrmRing, animationFrameId
let boneCache = {}

// ==================== 动画系统 ====================
/** @type {AnimationController} */
let animCtrl = null
/** @type {MicroMotionLayer} */
let microMotion = null
/** @type {BehaviorStateMachine} */
let behaviorSM = null
/** @type {ExpressionSyncController} */
let expressionSync = null

/** 初始化Three.js场景并加载VRM模型 */
async function initVRM() {
  const canvas = document.getElementById('vrm-canvas')
  if (!canvas) return

  const container = canvas.parentElement
  const width = container.clientWidth
  const height = container.clientHeight

  // 创建场景
  vrmScene = new THREE.Scene()
  vrmScene.background = new THREE.Color(0x1a1510)

  // 相机 — 半身构图，沿视线方向前移拉近主体
  vrmCamera = new THREE.PerspectiveCamera(38, width / height, 0.1, 1000)
  vrmCamera.position.set(0, 0.93, 0.85)
  vrmCamera.lookAt(0, 0.81, 0)

  // 渲染器
  vrmRenderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true })
  vrmRenderer.setSize(width, height)
  vrmRenderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))

  // 光照
  vrmScene.add(new THREE.AmbientLight(0xffffff, 1.2))
  const key = new THREE.DirectionalLight(0xffe8c8, 2.0); key.position.set(3, 4, 3); vrmScene.add(key)
  const fill = new THREE.DirectionalLight(0xc8d0ff, 1.0); fill.position.set(-2, 1, -1); vrmScene.add(fill)
  const rim = new THREE.DirectionalLight(0xffd4a0, 1.5); rim.position.set(0, 2, -2); vrmScene.add(rim)

  // 光环
  const ringGeo = new THREE.TorusGeometry(0.4, 0.02, 16, 64)
  vrmRing = new THREE.Mesh(ringGeo, new THREE.MeshStandardMaterial({ color: 0xc8a45c, emissive: 0x664400, roughness: 0.3 }))
  vrmRing.rotation.x = -Math.PI / 2; vrmRing.position.y = -0.5
  vrmScene.add(vrmRing)

  // VRM v3 LookAt: 用Object3D作为视线追踪目标
  vrmLookTarget = new THREE.Object3D()
  vrmScene.add(vrmLookTarget)

  try {
    statusText.value = '加载数字人模型...'
    const loader = new GLTFLoader()
    loader.register((parser) => new VRMLoaderPlugin(parser))

    // 从数据库获取当前激活的模型配置
    statusText.value = '获取模型配置...'
    const avatarConfig = await publicApi.activeAvatar().catch(() => null)
    const vrmPath = avatarConfig?.vrmPath || '/vrm/monk.vrm'
    console.log('[VRM] 加载模型路径:', vrmPath)

    statusText.value = '下载模型文件...'
    const response = await fetch(vrmPath)
    if (!response.ok) throw new Error(`HTTP ${response.status}`)
    const arrayBuffer = await response.arrayBuffer()
    statusText.value = '解析模型...'

    const gltf = await new Promise((resolve, reject) => {
      loader.parse(arrayBuffer, '', resolve, reject)
    })
    vrmModel = gltf.userData.vrm

    if (vrmModel) {
      vrmScene.add(vrmModel.scene)
      vrmLoaded.value = true
      console.log('[VRM] 模型加载成功:', avatarConfig?.name || '默认模型')

      // 使用配置中的位置和旋转参数
      const posX = avatarConfig?.positionX != null ? avatarConfig.positionX : 0
      const posY = avatarConfig?.positionY != null ? avatarConfig.positionY : -0.70
      const posZ = avatarConfig?.positionZ != null ? avatarConfig.positionZ : 0
      // 智能判断朝向：有数据库配置时直接使用；无配置时旧模型(monk.vrm)用0，新模型用Math.PI
      let rotY
      if (avatarConfig?.rotationY != null) {
        rotY = avatarConfig.rotationY
      } else if (avatarConfig?.id != null) {
        // 有数据库记录但rotationY未设置，默认面向用户
        rotY = Math.PI
      } else {
        // 无数据库配置（系统默认）：旧模型 monk.vrm 用 0，其他模型用 Math.PI
        rotY = (vrmPath === '/vrm/monk.vrm') ? 0 : Math.PI
      }

      vrmModel.scene.position.set(posX, posY, posZ)
      vrmModel.scene.rotation.y = rotY  // 根据配置设置朝向

      // 缓存骨骼节点
      cacheBoneNodes()

      // 配置VRM v3 LookAt视线追踪
      if (vrmModel.lookAt) {
        vrmModel.lookAt.target = vrmLookTarget
        vrmModel.lookAt.autoUpdate = true // 由update(dt)自动处理
        console.log('VRM LookAt 已配置')
      }

      // 初始化动画系统
      animCtrl = new AnimationController(boneCache)
      animCtrl.motionScale = 1.0
      animCtrl.randomness = 0
      animCtrl.defaultBlendTime = 0.4

      microMotion = new MicroMotionLayer()
      microMotion.intensity = 0

      behaviorSM = new BehaviorStateMachine(vrmModel, animCtrl, {
        onStatusChange: (text) => { statusText.value = text },
        onExpressionChange: (expr) => { currentExpression.value = expr },
        reverseArmParams: avatarConfig?.reverseArmParams || false,
        leftArmBone: avatarConfig?.leftArmBone || 'leftUpperArm',
        rightArmBone: avatarConfig?.rightArmBone || 'rightUpperArm',
      })
      behaviorSM.start()

      // 初始化表情同步控制器
      initExpressionSync()
    }
  } catch (err) {
    console.error('VRM加载失败:', err)
    statusText.value = '模型加载失败'
  }

  animateVRM()
}

/** 初始化表情同步控制器 */
function initExpressionSync() {
  if (!vrmModel) return
  
  expressionSync = new ExpressionSyncController(vrmModel, {
    segmentThreshold: 200,
    expressionDuration: { min: 300, max: 800 },
    syncOffset: 0,
    autoCalibration: true,
    defaultExpression: 'neutral',
    debug: true
  })
  
  // 设置回调
  expressionSync.setCallbacks({
    onStart: (info) => {
      console.log('[ExpressionSync] 开始同步:', info)
    },
    onSegmentStart: (info) => {
      console.log(`[ExpressionSync] 处理单元 ${info.index + 1}: "${info.text}" -> ${info.expression}`)
    },
    onExpressionChange: (expression) => {
      currentExpression.value = expression
      console.log('[ExpressionSync] 表情变化:', expression)
    },
    onComplete: () => {
      console.log('[ExpressionSync] 同步完成')
    },
    onStop: () => {
      console.log('[ExpressionSync] 已停止')
    }
  })
  
  console.log('[ExpressionSync] 表情同步控制器已初始化')
}

/** 启动表情同步 */
function startExpressionSync(text) {
  if (expressionSync) {
    expressionSync.start(text)
  }
}

/** 停止表情同步 */
function stopExpressionSync() {
  if (expressionSync) {
    expressionSync.stop()
  }
}

/** 设置同步偏移量 */
function setSyncOffset(offset) {
  if (expressionSync) {
    expressionSync.setSyncOffset(offset)
  }
}

/** 测试表情同步效果 */
async function testExpressionSync() {
  if (!expressionSync) {
    console.warn('表情同步控制器未初始化')
    return
  }
  
  const testResults = await expressionSync.test('你好！今天天气真好，我很开心！')
  console.log('[ExpressionSync] 测试结果:', testResults)
}

/** 缓存SMPL标准骨骼引用（使用v3 API） */
function cacheBoneNodes() {
  if (!vrmModel) return
  const names = [
    'hips', 'spine', 'chest', 'upperChest', 'neck', 'head',
    'leftShoulder', 'leftUpperArm', 'leftLowerArm', 'leftHand',
    'rightShoulder', 'rightUpperArm', 'rightLowerArm', 'rightHand',
    'leftUpperLeg', 'leftLowerLeg', 'leftFoot',
    'rightUpperLeg', 'rightLowerLeg', 'rightFoot',
  ]
  boneCache = {}
  names.forEach(name => {
    try {
      const node = vrmModel.humanoid.getNormalizedBoneNode(name)
      if (node) boneCache[name] = node
    } catch (_) {}
  })
  console.log('骨骼缓存:', Object.keys(boneCache).length, '个')
}

/** VRM渲染循环 */
function animateVRM() {
  animationFrameId = requestAnimationFrame(animateVRM)

  if (vrmModel && vrmLoaded.value && behaviorSM) {
    const dt = Math.min(0.05, 1 / 60)
    const t = performance.now() * 0.001

    // ======== 1. 先更新VRM内部状态 ========
    try { vrmModel.update(dt) } catch (_) {}

    // ======== 2. 动画控制器驱动骨骼姿态 ========
    if (animCtrl) {
      const boneTargets = animCtrl.update(dt)

      // 应用动画控制器输出的骨骼旋转
      for (const [boneName, rot] of boneTargets) {
        const bone = boneCache[boneName]
        if (!bone) continue
        bone.rotation.x = rot.rx
        bone.rotation.y = rot.ry
        bone.rotation.z = rot.rz
      }

      // 叠加微动作
      if (microMotion) {
        const microTargets = microMotion.update(dt)
        for (const [boneName, rot] of microTargets) {
          const bone = boneCache[boneName]
          if (!bone) continue
          bone.rotation.x += rot.rx
          bone.rotation.y += rot.ry
          bone.rotation.z += rot.rz
        }
      }
    }

    // ======== 3. 状态机驱动面部表情 ========
    behaviorSM.update(dt)

    // ======== 4. 视线游移 ========
    if (vrmLookTarget && vrmModel.lookAt) {
      vrmLookTarget.position.set(
        Math.sin(t * 0.28) * 0.4 + Math.sin(t * 1.7) * 0.12,
        1.35 + Math.sin(t * 0.22 + 1) * 0.12,
        Math.sin(t * 0.35) * 0.3 + 1.2
      )
    }

    // ======== 5. 光环动画 ========
    if (vrmRing) {
      vrmRing.scale.setScalar(1 + Math.sin(t * 1.5) * 0.06)
    }
  }

  if (vrmRenderer && vrmScene && vrmCamera) {
    vrmRenderer.render(vrmScene, vrmCamera)
  }
}

/** 销毁所有资源 */
function disposeVRM() {
  if (animationFrameId) cancelAnimationFrame(animationFrameId)
  if (behaviorSM) behaviorSM.dispose()
  if (expressionSync) expressionSync.dispose()
  if (vrmModel) {
    try {
      vrmModel.dispose()
    } catch (_) {}
    vrmModel = null
  }
  if (vrmScene) {
    vrmScene.traverse((obj) => {
      if (obj.geometry) obj.geometry.dispose()
      if (obj.material) {
        if (Array.isArray(obj.material)) obj.material.forEach(m => m.dispose())
        else obj.material.dispose()
      }
    })
    vrmScene.clear()
  }
  if (vrmRenderer) vrmRenderer.dispose()
  
  // 重置状态
  vrmLoaded.value = false
  animCtrl = null
  microMotion = null
  behaviorSM = null
  expressionSync = null
  boneCache = {}
  console.log('[VRM] 资源已完全释放')
}

/** 切换VRM模型 */
async function switchVRM(vrmPath) {
  console.log('[VRM] 开始切换模型:', vrmPath)
  
  // 停止当前语音
  if (behaviorSM) behaviorSM.stopSpeaking()
  if (expressionSync) expressionSync.stop()
  
  // 销毁旧模型
  disposeVRM()
  
  // 重新初始化场景
  try {
    statusText.value = '加载新模型...'
    
    const canvas = document.getElementById('vrm-canvas')
    if (!canvas) {
      console.error('[VRM] 画布元素不存在')
      return false
    }
    
    const container = canvas.parentElement
    const width = container.clientWidth
    const height = container.clientHeight

    // 创建场景
    vrmScene = new THREE.Scene()
    vrmScene.background = new THREE.Color(0x1a1510)

    // 相机 — 半身构图
    vrmCamera = new THREE.PerspectiveCamera(38, width / height, 0.1, 1000)
    vrmCamera.position.set(0, 0.93, 0.85)
    vrmCamera.lookAt(0, 0.81, 0)

    // 渲染器
    vrmRenderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true })
    vrmRenderer.setSize(width, height)
    vrmRenderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))

    // 光照
    vrmScene.add(new THREE.AmbientLight(0xffffff, 1.2))
    const key = new THREE.DirectionalLight(0xffe8c8, 2.0); key.position.set(3, 4, 3); vrmScene.add(key)
    const fill = new THREE.DirectionalLight(0xc8d0ff, 1.0); fill.position.set(-2, 1, -1); vrmScene.add(fill)
    const rim = new THREE.DirectionalLight(0xffd4a0, 1.5); rim.position.set(0, 2, -2); vrmScene.add(rim)

    // 光环
    const ringGeo = new THREE.TorusGeometry(0.4, 0.02, 16, 64)
    vrmRing = new THREE.Mesh(ringGeo, new THREE.MeshStandardMaterial({ color: 0xc8a45c, emissive: 0x664400, roughness: 0.3 }))
    vrmRing.rotation.x = -Math.PI / 2; vrmRing.position.y = -0.5
    vrmScene.add(vrmRing)

    // VRM v3 LookAt
    vrmLookTarget = new THREE.Object3D()
    vrmScene.add(vrmLookTarget)

    // 加载新模型
    const loader = new GLTFLoader()
    loader.register((parser) => new VRMLoaderPlugin(parser))

    statusText.value = '下载模型文件...'
    const response = await fetch(vrmPath)
    if (!response.ok) throw new Error(`HTTP ${response.status}`)
    const arrayBuffer = await response.arrayBuffer()
    statusText.value = '解析模型...'

    const gltf = await new Promise((resolve, reject) => {
      loader.parse(arrayBuffer, '', resolve, reject)
    })
    vrmModel = gltf.userData.vrm

    if (vrmModel) {
      vrmScene.add(vrmModel.scene)
      vrmLoaded.value = true
      console.log('[VRM] 新模型加载成功:', vrmPath)

      // ==================== 关键修复：设置正确的角色朝向 ====================
      // 确保角色面向相机（用户）
      // 注意：有些VRM模型导出时已经面向正确方向，需要统一处理
      // 使用配置中的参数
      const posX = avatarConfig?.positionX != null ? avatarConfig.positionX : 0
      const posY = avatarConfig?.positionY != null ? avatarConfig.positionY : -0.70
      const posZ = avatarConfig?.positionZ != null ? avatarConfig.positionZ : 0
      // 智能判断朝向：有数据库配置时直接使用；无配置时旧模型(monk.vrm)用0，新模型用Math.PI
      let rotY
      if (avatarConfig?.rotationY != null) {
        rotY = avatarConfig.rotationY
      } else if (avatarConfig?.id != null) {
        rotY = Math.PI
      } else {
        rotY = (vrmPath === '/vrm/monk.vrm') ? 0 : Math.PI
      }

      vrmModel.scene.position.set(posX, posY, posZ)
      
      // 重置旋转后再设置正确朝向，避免累积错误
      vrmModel.scene.rotation.set(0, 0, 0)
      vrmModel.scene.rotation.y = rotY  // 根据配置设置朝向

      // 缓存骨骼节点
      cacheBoneNodes()

      // 配置VRM v3 LookAt视线追踪
      if (vrmModel.lookAt) {
        vrmModel.lookAt.target = vrmLookTarget
        vrmModel.lookAt.autoUpdate = true
        console.log('[VRM] LookAt 已配置')
      }

      // 初始化动画系统
      animCtrl = new AnimationController(boneCache)
      animCtrl.motionScale = 1.0
      animCtrl.randomness = 0
      animCtrl.defaultBlendTime = 0.4

      microMotion = new MicroMotionLayer()
      microMotion.intensity = 0

      behaviorSM = new BehaviorStateMachine(vrmModel, animCtrl, {
        onStatusChange: (text) => { statusText.value = text },
        onExpressionChange: (expr) => { currentExpression.value = expr },
        reverseArmParams: avatarConfig?.reverseArmParams || false,
        leftArmBone: avatarConfig?.leftArmBone || 'leftUpperArm',
        rightArmBone: avatarConfig?.rightArmBone || 'rightUpperArm',
      })
      behaviorSM.start()

      // 初始化表情同步控制器
      initExpressionSync()
      
      statusText.value = ''
      console.log('[VRM] 模型切换完成')
      return true
    }
  } catch (err) {
    console.error('[VRM] 模型切换失败:', err)
    statusText.value = '模型切换失败'
    return false
  }
}

// ==================== 初始化 ====================
onMounted(() => {
  sessionId.value = 'session_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8)
  setTimeout(() => initVRM(), 300)
  
  // 初始化声线列表（监听语音合成API就绪）
  initVoiceList()
})

/** 初始化声线列表 */
function initVoiceList() {
  const updateVoices = () => {
    const synth = window.speechSynthesis
    if (!synth) return
    
    const voices = synth.getVoices()
    const zhVoices = voices.filter(v => 
      v.lang.startsWith('zh') || v.lang.startsWith('zh-CN')
    )
    
    availableVoices.value = zhVoices.map(v => ({
      id: v.voiceURI,
      name: v.name,
      lang: v.lang,
      isDefault: v.default
    }))
    
    // 设置默认声线
    if (!selectedVoiceId.value && availableVoices.value.length > 0) {
      const defaultVoice = availableVoices.value.find(v => v.isDefault) || availableVoices.value[0]
      selectedVoiceId.value = defaultVoice.id
    }
    
    console.log('[Voice] 可用声线:', availableVoices.value)
  }
  
  // 立即更新
  updateVoices()
  // 监听声线列表变化
  window.speechSynthesis.onvoiceschanged = updateVoices
}

onBeforeUnmount(() => {
  disposeVRM()
})

// ==================== 对话逻辑 ====================
function scrollBottom() {
  nextTick(() => {
    if (msgList.value) msgList.value.scrollTop = msgList.value.scrollHeight
  })
}

function addMessage(role, content, refs) {
  messages.value.push({
    role, content, references: refs || [],
    time: new Date().toLocaleTimeString(),
  })
  scrollBottom()
}

async function sendMessage() {
  const text = inputText.value.trim()
  if (!text || loading.value) return

  addMessage('user', text)
  inputText.value = ''
  loading.value = true

  // 状态机: 进入思考状态
  if (behaviorSM) behaviorSM.onThinking()

  try {
    const res = await chatApi.send({ message: text, sessionId: sessionId.value })
    addMessage('ai', res.message, res.references)

    // 根据语音开关状态决定是否启用语音解说
    if (behaviorSM && voiceEnabled.value) {
      const fallbackMs = behaviorSM.onSpeaking(res.message)
      
      // 启动表情同步，与语音输出同步
      startExpressionSync(res.message)
      
      // 安全兜底：超时后强制回到待机
      setTimeout(() => {
        if (behaviorSM && behaviorSM.state === 'speaking') {
          behaviorSM.onSpeakingDone()
        }
      }, fallbackMs + 3000)
    } else if (behaviorSM) {
      // 语音关闭时直接回到待机状态
      behaviorSM.onSpeakingDone()
    }
  } catch (e) {
    addMessage('ai', '阿弥陀佛！非常抱歉，小僧暂时无法回答您的问题，请稍后再试。')
    if (behaviorSM) behaviorSM.onSpeakingDone()
  } finally {
    loading.value = false
  }
}

/** 切换语音解说开关状态 */
function toggleVoice() {
  voiceEnabled.value = !voiceEnabled.value
  // 如果关闭语音，立即停止当前播放
  if (!voiceEnabled.value && behaviorSM) {
    behaviorSM.tts?.stop()
    if (behaviorSM.state === 'speaking') {
      behaviorSM.onSpeakingDone()
    }
  }
}

/** 声线切换处理 */
function handleVoiceChange(voiceId) {
  selectedVoiceId.value = voiceId
  // 更新TTS声线设置
  if (behaviorSM && behaviorSM.tts) {
    behaviorSM.tts.setVoice(voiceId)
  }
}

/** 语音参数变化处理 */
function handleVoiceParamsChange(params) {
  Object.assign(voiceParams, params)
  // 更新TTS参数设置
  if (behaviorSM && behaviorSM.tts) {
    behaviorSM.tts.setVoiceParams(params)
  }
}

/** 预览当前声线 */
function previewVoice() {
  if (!voiceEnabled.value) {
    voiceEnabled.value = true
  }
  if (behaviorSM) {
    behaviorSM.onSpeaking('你好，我是您的智慧导游小灵，很高兴为您服务。')
  }
}

function quickAsk(text) {
  inputText.value = text
  sendMessage()
}

function startVoiceRecord() {
  isRecording.value = true
  if (behaviorSM) behaviorSM.onUserListening()

  if ('SpeechRecognition' in window || 'webkitSpeechRecognition' in window) {
    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition
    const recognition = new SpeechRecognition()
    recognition.lang = 'zh-CN'
    recognition.interimResults = false

    recognition.onresult = (event) => {
      inputText.value = event.results[0][0].transcript
      isRecording.value = false
      sendMessage()
    }
    recognition.onerror = () => { isRecording.value = false }
    recognition.start()
    window._currentRecognition = recognition
  }
}

function stopVoiceRecord() {
  if (window._currentRecognition) {
    window._currentRecognition.stop()
    window._currentRecognition = null
  }
  isRecording.value = false
}
</script>

<style scoped>
.chat-page { height: 100vh; display: flex; flex-direction: column; }
.chat-container { height: 100%; display: flex; flex-direction: column; }

/* 顶部栏 */
.chat-header {
  display: flex; align-items: center; justify-content: space-between;
  background: linear-gradient(135deg, #2c2416, #1a1510); color: #fff;
  padding: 0 24px; height: 56px; flex-shrink: 0;
}
.chat-header h2 { font-size: 18px; }
.back-btn { color: var(--primary-light); }
.header-right { display: flex; align-items: center; gap: 16px; }

/* 语音解说开关组件 */
.voice-toggle {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  background: rgba(200, 164, 92, 0.1);
  border: 1px solid rgba(200, 164, 92, 0.3);
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.3s ease;
  user-select: none;
}
.voice-toggle:hover {
  background: rgba(200, 164, 92, 0.2);
  border-color: rgba(200, 164, 92, 0.5);
}
.voice-toggle:focus {
  outline: 2px solid var(--primary);
  outline-offset: 2px;
}
.voice-icon {
  color: var(--primary-light);
  font-size: 18px;
}
.voice-label {
  color: var(--text-secondary);
  font-size: 13px;
  white-space: nowrap;
}
.toggle-switch {
  width: 36px;
  height: 20px;
  background: rgba(100, 100, 100, 0.4);
  border-radius: 10px;
  position: relative;
  transition: background 0.3s ease;
}
.toggle-switch.active {
  background: var(--primary);
}
.toggle-slider {
  width: 16px;
  height: 16px;
  background: #fff;
  border-radius: 50%;
  position: absolute;
  top: 2px;
  left: 2px;
  transition: transform 0.3s ease;
  box-shadow: 0 1px 3px rgba(0,0,0,0.3);
}
.toggle-switch.active .toggle-slider {
  transform: translateX(16px);
}

/* 响应式设计 */
@media (max-width: 768px) {
  .header-right {
    gap: 8px;
  }
  .voice-toggle {
    padding: 4px 8px;
    gap: 4px;
  }
  .voice-label {
    font-size: 12px;
  }
  .toggle-switch {
    width: 32px;
    height: 18px;
  }
  .toggle-slider {
    width: 14px;
    height: 14px;
  }
  .toggle-switch.active .toggle-slider {
    transform: translateX(14px);
  }
}

/* 主体区 */
.chat-body { flex: 1; overflow: hidden; }

/* 左侧数字人面板 */
.avatar-panel {
  background: linear-gradient(180deg, #1a1510 0%, #2c2416 100%);
  display: flex; flex-direction: column; align-items: center; padding: 24px 16px;
  border-right: 1px solid rgba(200,164,92,0.2);
}
.avatar-display { text-align: center; }
.avatar-frame {
  width: 340px; height: 280px; border-radius: var(--radius-lg);
  background: rgba(0,0,0,0.4); border: 2px solid rgba(200,164,92,0.3);
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  position: relative; overflow: hidden;
}
.avatar-placeholder { position: relative; width: 340px; height: 280px; }
.avatar-canvas { width: 340px; height: 280px; position: absolute; top: 0; left: 0; }
.avatar-circle {
  width: 160px; height: 160px; border-radius: 50%;
  background: rgba(200,164,92,0.15); border: 3px solid rgba(200,164,92,0.3);
  display: flex; align-items: center; justify-content: center; color: var(--primary-light);
}
.avatar-wave {
  position: absolute; bottom: -20px; left: 50%; transform: translateX(-50%);
  width: 120px; height: 4px; background: var(--gradient-gold); border-radius: 2px;
  animation: pulse 2s infinite;
}
.expression-label { color: var(--primary-light); font-size: 13px; margin-top: 12px; }
.avatar-name { color: #fff; font-size: 18px; margin-top: 16px; font-weight: 500; }
.avatar-status { color: #67c23a; font-size: 13px; margin-top: 8px; display: flex; align-items: center; justify-content: center; gap: 6px; }
.status-dot { width: 8px; height: 8px; background: #67c23a; border-radius: 50%; animation: pulse 2s infinite; }

/* 快捷按钮 */
.quick-actions {
  display: flex; flex-wrap: wrap; gap: 8px; margin-top: 20px; justify-content: center;
}
.action-btn {
  background: rgba(200,164,92,0.1); border: 1px solid rgba(200,164,92,0.3);
  color: var(--primary-light); font-size: 12px;
}
.action-btn:hover { background: rgba(200,164,92,0.2); border-color: var(--primary); }
.input-mode-switch { margin-top: 16px; }

/* 右侧对话区 */
.chat-main { display: flex; flex-direction: column; background: var(--bg-primary); }
.message-list {
  flex: 1; overflow-y: auto; padding: 24px; display: flex; flex-direction: column; gap: 16px;
}
.welcome-msg {
  text-align: center; margin-top: 80px; color: var(--text-secondary);
}
.welcome-msg h3 { font-size: 20px; margin: 16px 0 8px; color: var(--text-primary); }
.welcome-msg .hint { font-size: 13px; color: var(--text-light); margin-top: 8px; }

/* 单条消息 */
.message { display: flex; gap: 12px; max-width: 85%; }
.user-msg { align-self: flex-end; flex-direction: row-reverse; }
.ai-msg { align-self: flex-start; }
.msg-content { max-width: 100%; }
.msg-text {
  padding: 12px 18px; border-radius: var(--radius-md); line-height: 1.7; font-size: 14px;
}
.user-msg .msg-text { background: var(--gradient-primary); color: #fff; }
.ai-msg .msg-text { background: var(--bg-card); color: var(--text-primary); border: 1px solid var(--border); }
.msg-refs { margin-top: 4px; display: flex; gap: 4px; }
.msg-time { font-size: 11px; color: var(--text-light); margin-top: 4px; text-align: right; }

/* 打字动画 */
.typing-indicator { display: flex; gap: 6px; padding: 16px 20px; }
.typing-indicator span {
  width: 8px; height: 8px; background: var(--primary); border-radius: 50%;
  animation: typing 1.4s infinite;
}
.typing-indicator span:nth-child(2) { animation-delay: 0.2s; }
.typing-indicator span:nth-child(3) { animation-delay: 0.4s; }

/* 输入区 */
.input-area { padding: 16px 24px; background: var(--bg-card); border-top: 1px solid var(--border); }
.text-input { width: 100%; }
.voice-input { text-align: center; }
.voice-btn { width: 72px; height: 72px; transition: all 0.3s; }
.voice-btn.recording { animation: pulse 1s infinite; }
.voice-hint { color: var(--text-light); font-size: 12px; margin-top: 8px; }

/* 动画参数面板 */
.anim-params {
  width: 100%; margin-top: 12px; padding: 10px 12px;
  background: rgba(200,164,92,0.08); border-radius: var(--radius-sm);
  border: 1px solid rgba(200,164,92,0.15);
}
.param-group {
  margin-bottom: 6px; display: flex; flex-direction: column; gap: 2px;
}
.param-group label {
  color: var(--primary-light); font-size: 11px;
}
.param-group input[type="range"] {
  width: 100%; accent-color: var(--primary);
}
.param-state {
  margin-top: 8px; display: flex; align-items: center; gap: 6px;
  color: var(--text-light); font-size: 12px;
}
.params-toggle {
  position: absolute; bottom: 8px; right: 8px;
  color: var(--primary-light); opacity: 0.5;
}
.params-toggle:hover { opacity: 1; }

/* keyframes */
@keyframes pulse {
  0%, 100% { transform: scale(1); opacity: 0.8; }
  50% { transform: scale(1.05); opacity: 0.4; }
}
@keyframes typing {
  0%, 100% { opacity: 0.3; transform: translateY(0); }
  50% { opacity: 1; transform: translateY(-4px); }
}
</style>
