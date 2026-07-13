<template>
  <div class="voice-selector">
    <div 
      class="voice-trigger"
      role="button"
      tabindex="0"
      @click="toggleDropdown"
      @keydown.enter="toggleDropdown"
      @keydown.space.prevent="toggleDropdown"
      aria-haspopup="true"
      :aria-expanded="isOpen"
    >
      <el-icon class="voice-icon"><component :is="resolveIcon('Mic')" /></el-icon>
      <span class="current-voice">{{ currentVoiceName || '选择声线' }}</span>
      <el-icon class="arrow-icon" :class="{ rotated: isOpen }"><component :is="resolveIcon('ArrowDown')" /></el-icon>
    </div>

    <Transition name="dropdown">
      <div 
        v-show="isOpen" 
        class="voice-dropdown"
        role="menu"
        aria-label="声线选择菜单"
      >
        <div 
          v-if="voices.length === 0" 
          class="empty-state"
          role="status"
        >
          暂无可用声线
        </div>
        <button
          v-for="voice in voices"
          :key="voice.id"
          class="voice-option"
          :class="{ active: voice.id === selectedVoiceId }"
          role="menuitem"
          :aria-checked="voice.id === selectedVoiceId"
          :aria-label="`选择声线 ${voice.name}`"
          @click="selectVoice(voice)"
          @keydown.enter="selectVoice(voice)"
          @keydown.space.prevent="selectVoice(voice)"
          tabindex="0"
        >
          <div class="voice-info">
            <span class="voice-name">{{ voice.name }}</span>
            <span class="voice-lang">{{ voice.lang }}</span>
          </div>
          <el-icon v-if="voice.id === selectedVoiceId" class="check-icon"><component :is="resolveIcon('Check')" /></el-icon>
        </button>
        
        <div class="divider"></div>
        
        <!-- 语音参数调节 -->
        <div class="params-section">
          <div class="param-item">
            <label class="param-label">
              <span>语速</span>
              <span class="param-value">{{ voiceParams.rate.toFixed(1) }}x</span>
            </label>
            <input 
              type="range" 
              :value="voiceParams.rate"
              @input="updateRate"
              min="0.5" 
              max="1.5" 
              step="0.1"
              class="param-slider"
              aria-label="语速调节"
            />
          </div>
          
          <div class="param-item">
            <label class="param-label">
              <span>音调</span>
              <span class="param-value">{{ voiceParams.pitch.toFixed(1) }}</span>
            </label>
            <input 
              type="range" 
              :value="voiceParams.pitch"
              @input="updatePitch"
              min="0.5" 
              max="2" 
              step="0.1"
              class="param-slider"
              aria-label="音调调节"
            />
          </div>
          
          <div class="param-item">
            <label class="param-label">
              <span>音量</span>
              <span class="param-value">{{ Math.round(voiceParams.volume * 100) }}%</span>
            </label>
            <input 
              type="range" 
              :value="voiceParams.volume"
              @input="updateVolume"
              min="0.1" 
              max="1" 
              step="0.1"
              class="param-slider"
              aria-label="音量调节"
            />
          </div>
        </div>
        
        <button 
          class="preview-btn"
          @click="previewVoice"
          :disabled="voices.length === 0"
          role="button"
          aria-label="预览当前声线"
        >
          <el-icon><component :is="resolveIcon('Play')" /></el-icon>
          <span>预览声线</span>
        </button>
      </div>
    </Transition>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'

const props = defineProps({
  voices: {
    type: Array,
    default: () => []
  },
  selectedVoiceId: {
    type: String,
    default: null
  },
  voiceParams: {
    type: Object,
    default: () => ({
      rate: 0.95,
      pitch: 1.0,
      volume: 0.9
    })
  }
})

const emit = defineEmits(['update:selectedVoiceId', 'update:voiceParams', 'preview'])

const isOpen = ref(false)

/** 解析图标组件 */
function resolveIcon(name) {
  return window[name] || null
}

const currentVoiceName = computed(() => {
  const voice = props.voices.find(v => v.id === props.selectedVoiceId)
  return voice?.name || '选择声线'
})

function toggleDropdown() {
  isOpen.value = !isOpen.value
}

function selectVoice(voice) {
  emit('update:selectedVoiceId', voice.id)
  isOpen.value = false
}

function updateRate(e) {
  emit('update:voiceParams', {
    ...props.voiceParams,
    rate: parseFloat(e.target.value)
  })
}

function updatePitch(e) {
  emit('update:voiceParams', {
    ...props.voiceParams,
    pitch: parseFloat(e.target.value)
  })
}

function updateVolume(e) {
  emit('update:voiceParams', {
    ...props.voiceParams,
    volume: parseFloat(e.target.value)
  })
}

function previewVoice() {
  emit('preview')
}

function handleClickOutside(e) {
  const target = e.target
  if (!target.closest('.voice-selector')) {
    isOpen.value = false
  }
}

function handleEscape(e) {
  if (e.key === 'Escape' && isOpen.value) {
    isOpen.value = false
  }
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
  document.addEventListener('keydown', handleEscape)
})

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
  document.removeEventListener('keydown', handleEscape)
})
</script>

<style scoped>
.voice-selector {
  position: relative;
  display: inline-block;
}

.voice-trigger {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  background: rgba(200, 164, 92, 0.1);
  border: 1px solid rgba(200, 164, 92, 0.3);
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.3s ease;
  user-select: none;
  min-width: 120px;
  justify-content: center;
}

.voice-trigger:hover {
  background: rgba(200, 164, 92, 0.2);
  border-color: rgba(200, 164, 92, 0.5);
}

.voice-trigger:focus {
  outline: none;
  box-shadow: 0 0 0 3px rgba(200, 164, 92, 0.3);
}

.voice-icon {
  font-size: 16px;
  color: #c8a45c;
}

.current-voice {
  font-size: 14px;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 120px;
}

.arrow-icon {
  font-size: 14px;
  color: #666;
  transition: transform 0.3s ease;
}

.arrow-icon.rotated {
  transform: rotate(180deg);
}

.voice-dropdown {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  min-width: 280px;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  z-index: 1000;
  padding: 8px;
}

.empty-state {
  padding: 20px;
  text-align: center;
  color: #999;
  font-size: 14px;
}

.voice-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  border: none;
  background: none;
  cursor: pointer;
  width: 100%;
  border-radius: 6px;
  transition: background 0.2s ease;
  text-align: left;
}

.voice-option:hover {
  background: #f5f7fa;
}

.voice-option.active {
  background: rgba(200, 164, 92, 0.1);
}

.voice-option:focus {
  outline: none;
  box-shadow: 0 0 0 2px rgba(200, 164, 92, 0.3);
}

.voice-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.voice-name {
  font-size: 14px;
  color: #333;
}

.voice-lang {
  font-size: 12px;
  color: #999;
}

.check-icon {
  color: #c8a45c;
  font-size: 16px;
}

.divider {
  height: 1px;
  background: #e4e7ed;
  margin: 8px 0;
}

.params-section {
  padding: 8px 0;
}

.param-item {
  padding: 8px 12px;
}

.param-label {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
  font-size: 13px;
  color: #666;
}

.param-value {
  color: #c8a45c;
  font-weight: 500;
}

.param-slider {
  width: 100%;
  height: 6px;
  background: #e4e7ed;
  border-radius: 3px;
  outline: none;
  -webkit-appearance: none;
  cursor: pointer;
}

.param-slider::-webkit-slider-thumb {
  -webkit-appearance: none;
  width: 16px;
  height: 16px;
  background: #c8a45c;
  border-radius: 50%;
  cursor: pointer;
  transition: transform 0.2s ease;
}

.param-slider::-webkit-slider-thumb:hover {
  transform: scale(1.1);
}

.param-slider::-moz-range-thumb {
  width: 16px;
  height: 16px;
  background: #c8a45c;
  border-radius: 50%;
  cursor: pointer;
  border: none;
}

.preview-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  padding: 10px;
  margin-top: 8px;
  background: #c8a45c;
  color: #fff;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.3s ease;
}

.preview-btn:hover:not(:disabled) {
  background: #b8944c;
}

.preview-btn:disabled {
  background: #ccc;
  cursor: not-allowed;
}

/* 下拉动画 */
.dropdown-enter-active,
.dropdown-leave-active {
  transition: all 0.2s ease;
}

.dropdown-enter-from,
.dropdown-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}

/* 响应式适配 */
@media (max-width: 768px) {
  .voice-trigger {
    padding: 4px 10px;
    min-width: 100px;
  }
  
  .voice-trigger span {
    font-size: 13px;
  }
  
  .voice-dropdown {
    min-width: 250px;
    right: auto;
    left: 50%;
    transform: translateX(-50%);
  }
}
</style>