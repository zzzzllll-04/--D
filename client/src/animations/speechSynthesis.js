/**
 * TTS 语音合成 + 口型同步模块（支持毫秒级实时同步）
 * 优化要点：
 * 1. 使用 Web Speech API 的 onboundary 事件获取精确发音时序
 * 2. 使用 requestAnimationFrame 实现流畅动画
 * 3. 动态校准口型动画与语音的同步
 * 4. 支持实时语速适配
 */

export class SpeechSynthesizer {
  constructor(vrmModel, callbacks = {}) {
    this.vrmModel = vrmModel
    this.callbacks = callbacks
    this.synth = window.speechSynthesis
    this.utterance = null
    this._speaking = false
    this._blinkTimer = null
    this._text = ''
    
    // 当前声线配置
    this._currentVoiceId = null
    this._voiceParams = {
      rate: 0.95,
      pitch: 1.0,
      volume: 0.9
    }
    
    // 可用声线列表
    this._availableVoices = []
    this._loadVoices()
    
    // 口型动画状态
    this._visemeSequence = []
    this._currentVisemeIndex = -1
    this._visemeStartTime = 0
    this._animationFrameId = null
    this._boundaryTimestamps = []
    
    // 同步校准参数
    this._syncOffset = 0  // 毫秒，正值表示口型提前，负值表示延迟
    this._calibrationSamples = []
    
    console.log('[TTS] 初始化完成，支持毫秒级口型同步')
  }

  /** 加载可用声线列表 */
  _loadVoices() {
    const load = () => {
      const voices = this.synth?.getVoices() || []
      this._availableVoices = voices.filter(v => 
        v.lang.startsWith('zh') || v.lang.startsWith('zh-CN')
      )
      console.log('[TTS] 可用中文声线:', this._availableVoices.map(v => ({ name: v.name, lang: v.lang })))
      
      if (!this._currentVoiceId && this._availableVoices.length > 0) {
        this._currentVoiceId = this._availableVoices[0].voiceURI
      }
    }
    
    load()
    window.speechSynthesis.onvoiceschanged = load
  }

  get voices() {
    return this._availableVoices.map(v => ({
      id: v.voiceURI,
      name: v.name,
      lang: v.lang,
      isDefault: v.default
    }))
  }

  get currentVoice() {
    return this._availableVoices.find(v => v.voiceURI === this._currentVoiceId) || null
  }

  setVoice(voiceId) {
    const voice = this._availableVoices.find(v => v.voiceURI === voiceId)
    if (voice) {
      this._currentVoiceId = voiceId
      console.log('[TTS] 声线切换:', voice.name)
      this.callbacks.onVoiceChange?.(voice)
      return true
    }
    return false
  }

  setVoiceParams(params) {
    if (params.rate !== undefined) this._voiceParams.rate = params.rate
    if (params.pitch !== undefined) this._voiceParams.pitch = params.pitch
    if (params.volume !== undefined) this._voiceParams.volume = params.volume
    console.log('[TTS] 语音参数更新:', this._voiceParams)
  }

  get voiceParams() {
    return { ...this._voiceParams }
  }

  get speaking() {
    return this._speaking || (this.synth?.speaking || false)
  }

  /**
   * 设置同步偏移量（毫秒）
   * @param {number} offset - 正值口型提前，负值口型延迟
   */
  setSyncOffset(offset) {
    this._syncOffset = offset
    console.log(`[TTS] 同步偏移量设置为: ${offset}ms`)
  }

  /**
   * 获取当前同步偏移量
   */
  get syncOffset() {
    return this._syncOffset
  }

  /**
   * 校准同步偏移
   */
  _calibrateSync(actualTime, expectedTime) {
    const error = actualTime - expectedTime
    this._calibrationSamples.push(error)
    
    if (this._calibrationSamples.length > 10) {
      this._calibrationSamples.shift()
    }
    
    // 计算平均误差并调整偏移
    const avgError = this._calibrationSamples.reduce((a, b) => a + b, 0) / this._calibrationSamples.length
    const newOffset = Math.round(this._syncOffset - avgError * 0.1)
    
    // 限制偏移范围
    this._syncOffset = Math.max(-100, Math.min(100, newOffset))
  }

  /**
   * 生成优化的口型序列
   */
  _generateVisemeSequence(text, rate) {
    // 中文发音口型映射
    const visemeMap = {
      // 开口较大
      '啊': 'A', '阿': 'A', '爱': 'A', '哎': 'A', '唉': 'A', '哀': 'A',
      '奥': 'O', '澳': 'O', '傲': 'O', '凹': 'O', '熬': 'O',
      '欧': 'O', '偶': 'O', '藕': 'O', '呕': 'O',
      
      // 开口中等
      '伊': 'I', '一': 'I', '衣': 'I', '依': 'I', '医': 'I',
      '意': 'I', '义': 'I', '已': 'I', '以': 'I',
      '优': 'U', '有': 'U', '由': 'U', '油': 'U', '游': 'U',
      '雨': 'U', '鱼': 'U', '语': 'U', '玉': 'U', '遇': 'U',
      
      // 开口较小
      '诶': 'E', '诶': 'E', '诶': 'E',
      '也': 'E', '业': 'E', '叶': 'E', '夜': 'E', '野': 'E',
      '越': 'E', '月': 'E', '悦': 'E', '约': 'E',
    }
    
    const vowels = ['A', 'I', 'U', 'E', 'O']
    const result = []
    let charIndex = 0
    
    for (const char of text) {
      // 跳过空白和标点
      if (char.match(/[\s\u3000，,。.！!？?；;：:、…]/)) {
        charIndex++
        continue
      }
      
      // 查找映射的口型，否则使用轮转策略
      const viseme = visemeMap[char] || vowels[charIndex % vowels.length]
      
      // 优化：进一步缩短口型持续时间，让口型变化更快（从100ms降低到60ms）
      const baseDuration = Math.round(60 / rate)
      const duration = baseDuration + (Math.random() - 0.5) * 10
      
      result.push({
        char,
        viseme,
        duration,
        index: charIndex
      })
      
      charIndex++
    }
    
    return result
  }

  /**
   * 使用 requestAnimationFrame 驱动口型动画
   */
  _startVisemeAnimation(sequence) {
    if (!sequence.length || !this.vrmModel) return
    
    this._visemeSequence = sequence
    this._currentVisemeIndex = -1
    this._visemeStartTime = performance.now()
    
    const animate = () => {
      if (!this._speaking) {
        this._setViseme('neutral')
        return
      }
      
      const now = performance.now()
      let elapsed = now - this._visemeStartTime + this._syncOffset
      
      // 找到当前应该显示的口型
      let currentIndex = -1
      let cumulativeTime = 0
      
      for (let i = 0; i < sequence.length; i++) {
        if (elapsed >= cumulativeTime && elapsed < cumulativeTime + sequence[i].duration) {
          currentIndex = i
          break
        }
        cumulativeTime += sequence[i].duration
      }
      
      // 如果找到新的口型
      if (currentIndex !== -1 && currentIndex !== this._currentVisemeIndex) {
        this._currentVisemeIndex = currentIndex
        const item = sequence[currentIndex]
        this._setViseme(item.viseme)
        this.callbacks.onVisemeChange?.(item.viseme, item.char)
        
        if (this.config?.debug) {
          console.log(`[TTS] 口型: ${item.viseme} (字符: ${item.char})`)
        }
      }
      
      // 如果超出序列范围，恢复中性口型
      if (currentIndex === -1 && elapsed > cumulativeTime + 100) {
        this._setViseme('neutral')
      }
      
      this._animationFrameId = requestAnimationFrame(animate)
    }
    
    // 立即启动，不延迟
    animate()
  }

  /**
   * 停止口型动画
   */
  _stopVisemeAnimation() {
    if (this._animationFrameId) {
      cancelAnimationFrame(this._animationFrameId)
      this._animationFrameId = null
    }
    this._visemeSequence = []
    this._currentVisemeIndex = -1
  }

  speak(text, options = {}) {
    return new Promise((resolve) => {
      if (!this.synth) {
        console.warn('[TTS] SpeechSynthesis API 不可用')
        resolve()
        return
      }

      if (this.speaking) {
        this.stop()
      }

      this._text = text
      this._speaking = true
      this._boundaryTimestamps = []

      const rate = options.rate || this._voiceParams.rate
      const pitch = options.pitch || this._voiceParams.pitch
      const volume = options.volume || this._voiceParams.volume

      // 生成优化的口型序列
      const visemeSequence = this._generateVisemeSequence(text, rate)
      console.log('[TTS] 口型序列生成完成:', visemeSequence.length, '个音节')

      const utterance = new SpeechSynthesisUtterance(text)
      utterance.lang = 'zh-CN'
      utterance.rate = rate
      utterance.pitch = pitch
      utterance.volume = volume

      this._selectVoice(utterance)

      // === 关键优化：使用 boundary 事件获取精确发音时序 ===
      utterance.onboundary = (event) => {
        const timestamp = event.elapsedTime * 1000  // 转换为毫秒
        const charIndex = event.charIndex
        
        // 记录边界时间戳用于校准
        this._boundaryTimestamps.push({ timestamp, charIndex })
        
        // 动态校准：比较预期时间和实际时间
        if (this._visemeSequence[charIndex]) {
          const expectedTime = this._visemeSequence.slice(0, charIndex)
            .reduce((sum, item) => sum + item.duration, 0)
          this._calibrateSync(timestamp, expectedTime)
        }
        
        if (this.config?.debug) {
          console.log(`[TTS] 发音边界: 字符 ${charIndex} (${text[charIndex]}), 时间: ${timestamp.toFixed(2)}ms`)
        }
      }

      utterance.onstart = () => {
        this._startBlinking()
        // 立即启动口型动画（不再延迟100ms）
        this._startVisemeAnimation(visemeSequence)
        this.callbacks.onStart?.()
        console.log('[TTS] 语音合成开始')
      }

      utterance.onend = () => {
        console.log('[TTS] 语音合成结束')
        this._onDone()
        resolve()
      }

      utterance.onerror = (e) => {
        if (e.error !== 'canceled') {
          console.warn('[TTS] 错误:', e.error)
        }
        this._onDone()
        resolve()
      }

      this.utterance = utterance
      this.synth.speak(utterance)
    })
  }

  _selectVoice(utterance) {
    if (this._currentVoiceId) {
      const voice = this._availableVoices.find(v => v.voiceURI === this._currentVoiceId)
      if (voice) {
        utterance.voice = voice
        return
      }
    }
    
    const voices = this.synth.getVoices()
    const zhVoice = voices.find(v => v.lang.startsWith('zh-CN')) || 
                    voices.find(v => v.lang.startsWith('zh')) || 
                    voices[0]
    if (zhVoice) {
      utterance.voice = zhVoice
      this._currentVoiceId = zhVoice.voiceURI
    }
  }

  _setViseme(name) {
    const vrm = this.vrmModel
    if (!vrm) return

    const exps = vrm.expressionManager
    if (!exps) return

    try {
      // 使用 requestAnimationFrame 确保动画在下一帧立即执行
      requestAnimationFrame(() => {
        if (name === 'neutral') {
          exps.setValue('A', 0)
          exps.setValue('I', 0)
          exps.setValue('U', 0)
          exps.setValue('E', 0)
          exps.setValue('O', 0)
          
          // VRM v3 兼容
          const presets = exps.getPresets?.() || {}
          Object.keys(presets).forEach(key => {
            if (key.startsWith('vowel')) {
              exps.setValue(key, 0)
            }
          })
        } else {
          const value = 0.85
          exps.setValue('A', name === 'A' ? value : 0)
          exps.setValue('I', name === 'I' ? value : 0)
          exps.setValue('U', name === 'U' ? value : 0)
          exps.setValue('E', name === 'E' ? value : 0)
          exps.setValue('O', name === 'O' ? value : 0)
          
          // VRM v3 兼容
          const v3Name = `vowel${name.toUpperCase()}`
          const presets = exps.getPresets?.() || {}
          if (presets[v3Name]) {
            exps.setValue(v3Name, value)
          }
        }
      })
    } catch (e) {
      console.error('[Viseme] 设置失败:', e)
    }
  }

  /**
   * 资源清理方法
   */
  dispose() {
    this.stop()
    this._stopBlinking()
    this._stopVisemeAnimation()
    this.vrmModel = null
    this.callbacks = {}
    console.log('[TTS] 资源已释放')
  }

  stop() {
    if (this.synth) {
      this.synth.cancel()
    }
    this._onDone()
  }

  _onDone() {
    this._speaking = false
    this._stopBlinking()
    this._stopVisemeAnimation()
    this._text = ''
    this._setViseme('neutral')
    this.callbacks.onEnd?.()
  }

  _startBlinking() {
    this._stopBlinking()
    const schedule = () => {
      const interval = 1800 + Math.random() * 3000
      this._blinkTimer = setTimeout(() => {
        if (this._speaking) {
          this._doBlink()
        }
        schedule()
      }, interval)
    }
    schedule()
  }

  _stopBlinking() {
    if (this._blinkTimer) {
      clearTimeout(this._blinkTimer)
      this._blinkTimer = null
    }
  }

  _doBlink() {
    const exps = this.vrmModel?.expressionManager
    if (!exps) return

    try {
      exps.setValue('blink', 1)
      setTimeout(() => {
        if (this._speaking) {
          exps.setValue('blink', 0)
        }
      }, 150)
    } catch (e) {
      console.warn('[Blink] 执行失败:', e)
    }
  }

  /**
   * 获取当前口型同步状态
   */
  getVisemeStatus() {
    return {
      speaking: this._speaking,
      currentIndex: this._currentVisemeIndex,
      totalVisemes: this._visemeSequence.length,
      syncOffset: this._syncOffset,
      boundaryCount: this._boundaryTimestamps.length
    }
  }

  /**
   * 测试口型同步精度
   */
  async testSyncAccuracy(text = '你好，欢迎来到灵山圣境！') {
    console.log('[TTS] 开始同步精度测试...')
    
    const startTime = performance.now()
    const results = {
      text,
      boundaries: [],
      visemes: [],
      syncErrors: []
    }
    
    // 临时回调记录数据
    const originalCallbacks = { ...this.callbacks }
    this.callbacks.onVisemeChange = (viseme, char) => {
      results.visemes.push({
        viseme,
        char,
        timestamp: performance.now() - startTime
      })
    }
    
    await this.speak(text)
    
    // 分析结果
    results.boundaries = this._boundaryTimestamps.map(b => ({
      ...b,
      relativeTime: b.timestamp
    }))
    
    // 计算同步误差
    results.visemes.forEach((viseme, index) => {
      const boundary = results.boundaries[index]
      if (boundary) {
        const error = viseme.timestamp - boundary.timestamp
        results.syncErrors.push(error)
      }
    })
    
    // 恢复原回调
    this.callbacks = originalCallbacks
    
    // 输出统计
    const avgError = results.syncErrors.length > 0
      ? results.syncErrors.reduce((a, b) => a + b, 0) / results.syncErrors.length
      : 0
    const maxError = Math.max(...results.syncErrors.map(Math.abs))
    
    console.log(`[TTS] 同步测试完成 - 平均误差: ${avgError.toFixed(2)}ms, 最大误差: ${maxError.toFixed(2)}ms`)
    
    return {
      ...results,
      avgError,
      maxError,
      success: maxError < 50  // 误差小于50ms为合格
    }
  }
}