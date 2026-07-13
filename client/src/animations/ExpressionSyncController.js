/**
 * 文本表情同步控制器
 * 实现文本内容与虚拟人物表情动作的精确同步
 */

// 情绪关键词 → 表情映射
const EMOTION_MAP = {
  欢迎: 'happy',
  你好: 'happy',
  您好: 'happy',
  开心: 'happy',
  高兴: 'happy',
  太好了: 'happy',
  很棒: 'happy',
  快乐: 'happy',
  兴奋: 'happy',
  喜悦: 'happy',
  惊喜: 'surprised',
  为什么: 'surprised',
  什么: 'surprised',
  怎么: 'surprised',
  如何: 'surprised',
  惊讶: 'surprised',
  震惊: 'surprised',
  遗憾: 'sad',
  抱歉: 'sad',
  难过: 'sad',
  伤心: 'sad',
  不对: 'surprised',
  生气: 'angry',
  愤怒: 'angry',
  讨厌: 'angry',
  害怕: 'surprised',
  担心: 'sad',
  害羞: 'happy',
  尴尬: 'surprised',
  困惑: 'surprised',
  思考: 'surprised',
  哈: 'happy',
  哦: 'surprised',
  嗯: 'happy',
  哎: 'sad',
  好的: 'happy',
  谢谢: 'happy',
  感谢: 'happy',
  阿弥陀佛: 'happy',
  请: 'happy',
  没问题: 'happy',
  可以: 'happy',
  好: 'happy',
}

/**
 * 表情同步控制器
 */
export class ExpressionSyncController {
  constructor(vrmModel, config = {}) {
    this.vrmModel = vrmModel
    this.callbacks = {}
    
    // 默认配置
    this.config = {
      segmentThreshold: 200,
      expressionDuration: { min: 300, max: 800 },
      syncOffset: 0,
      autoCalibration: true,
      defaultExpression: 'neutral',
      debug: false,
      ...config
    }
    
    // 状态
    this._isRunning = false
    this._currentExpression = null
    this._sequenceIndex = 0
    this._textSegments = []
    this._timeoutId = null
    
    console.log('[ExpressionSync] 初始化完成')
  }
  
  /**
   * 设置回调函数
   */
  setCallbacks(callbacks) {
    this.callbacks = { ...this.callbacks, ...callbacks }
  }
  
  /**
   * 文本分析模块：将文本分解为语义单元
   */
  analyzeText(text) {
    const segments = []
    let currentSegment = { text: '', startTime: 0, duration: 0 }
    
    // 按标点符号分割
    const sentences = text.split(/([，,。.！!？?；;：:、…])/)
    
    sentences.forEach((part, index) => {
      if (!part.trim()) return
      
      // 计算该片段的预估时长（基于字符数和语速）
      const charCount = part.replace(/[\s\u3000]/g, '').length
      const duration = Math.max(this.config.segmentThreshold, charCount * 80)
      
      currentSegment.text += part
      currentSegment.duration += duration
      
      // 如果是标点符号或达到阈值，分割
      if (/[，,。.！!？?；;：:、…]/.test(part) || currentSegment.duration >= this.config.segmentThreshold * 3) {
        segments.push({ ...currentSegment })
        currentSegment = { text: '', startTime: segments.reduce((sum, s) => sum + s.duration, 0), duration: 0 }
      }
    })
    
    // 添加剩余部分
    if (currentSegment.text.trim()) {
      segments.push(currentSegment)
    }
    
    return segments
  }
  
  /**
   * 获取文本单元对应的表情动作
   */
  getExpressionForSegment(segment) {
    const text = segment.text
    
    // 检查情感关键词
    for (const [keyword, expression] of Object.entries(EMOTION_MAP)) {
      if (text.includes(keyword)) {
        return { expression, matchedKeyword: keyword }
      }
    }
    
    // 如果没有匹配，返回 null（保持中性或继承上一个）
    return { expression: null, matchedKeyword: null }
  }
  
  /**
   * 设置表情（使用正确的 VRM API）
   */
  _setExpression(name, value = 1.0) {
    const exps = this.vrmModel?.expressionManager
    if (!exps) {
      if (this.config.debug) {
        console.warn('[ExpressionSync] 表情管理器不可用')
      }
      return
    }
    
    try {
      if (name === 'neutral') {
        // 重置所有表情
        exps.setValue('happy', 0)
        exps.setValue('sad', 0)
        exps.setValue('surprised', 0)
        exps.setValue('angry', 0)
      } else if (['happy', 'sad', 'surprised', 'angry'].includes(name)) {
        // 先重置其他表情
        exps.setValue('happy', 0)
        exps.setValue('sad', 0)
        exps.setValue('surprised', 0)
        exps.setValue('angry', 0)
        // 设置目标表情
        exps.setValue(name, value)
      }
      
      this._currentExpression = name
      
      if (this.config.debug) {
        console.log(`[ExpressionSync] 表情设置: ${name} = ${value}`)
      }
      
      this.callbacks.onExpressionChange?.(name)
    } catch (error) {
      console.error('[ExpressionSync] 设置表情失败:', error)
    }
  }
  
  /**
   * 重置表情为中性
   */
  _resetExpression() {
    this._setExpression('neutral', 0)
  }
  
  /**
   * 获取随机表情持续时间
   */
  _getRandomDuration() {
    const { min, max } = this.config.expressionDuration
    return Math.floor(Math.random() * (max - min + 1)) + min
  }
  
  /**
   * 主循环控制逻辑
   */
  async start(text) {
    if (this._isRunning) {
      await this.stop()
    }
    
    this._isRunning = true
    this._textSegments = this.analyzeText(text)
    this._sequenceIndex = 0
    
    console.log(`[ExpressionSync] 开始同步，共 ${this._textSegments.length} 个语义单元`)
    
    // 触发开始回调
    this.callbacks.onStart?.({
      totalSegments: this._textSegments.length,
      totalDuration: this._textSegments.reduce((sum, s) => sum + s.duration, 0)
    })
    
    // 启动同步循环
    await this._processNextSegment()
  }
  
  /**
   * 处理下一个文本单元
   */
  async _processNextSegment() {
    if (!this._isRunning || this._sequenceIndex >= this._textSegments.length) {
      await this._onComplete()
      return
    }
    
    const segment = this._textSegments[this._sequenceIndex]
    
    // 获取对应的表情
    const expressionInfo = this.getExpressionForSegment(segment)
    
    if (this.config.debug) {
      console.log(`[ExpressionSync] 处理单元 ${this._sequenceIndex + 1}: "${segment.text}"`)
      if (expressionInfo.expression) {
        console.log(`[ExpressionSync] 匹配表情: ${expressionInfo.expression} (关键词: ${expressionInfo.matchedKeyword})`)
      }
    }
    
    // 触发文本单元开始回调
    this.callbacks.onSegmentStart?.({
      index: this._sequenceIndex,
      text: segment.text,
      duration: segment.duration,
      expression: expressionInfo.expression
    })
    
    // 如果有匹配的表情，播放它
    if (expressionInfo.expression) {
      // 应用时间偏移量后播放表情
      const playDelay = Math.max(0, this.config.syncOffset)
      
      this._timeoutId = setTimeout(() => {
        if (this._isRunning) {
          this._setExpression(expressionInfo.expression, 1.0)
        }
      }, playDelay)
    }
    
    // 等待文本单元播放完毕
    await this._delay(segment.duration)
    
    // 淡出表情（如果有表情的话）
    if (this._isRunning && expressionInfo.expression) {
      const resetDelay = Math.max(0, -this.config.syncOffset)
      this._timeoutId = setTimeout(() => {
        if (this._isRunning) {
          this._resetExpression()
        }
      }, resetDelay)
    }
    
    // 处理下一个
    this._sequenceIndex++
    await this._processNextSegment()
  }
  
  /**
   * 延迟函数
   */
  _delay(ms) {
    return new Promise(resolve => {
      this._timeoutId = setTimeout(resolve, ms)
    })
  }
  
  /**
   * 同步完成处理
   */
  async _onComplete() {
    this._isRunning = false
    this._resetExpression()
    
    console.log('[ExpressionSync] 同步完成')
    this.callbacks.onComplete?.()
  }
  
  /**
   * 停止同步
   */
  async stop() {
    this._isRunning = false
    
    if (this._timeoutId) {
      clearTimeout(this._timeoutId)
      this._timeoutId = null
    }
    
    await this._resetExpression()
    
    console.log('[ExpressionSync] 已停止')
    this.callbacks.onStop?.()
  }
  
  /**
   * 资源清理
   */
  dispose() {
    this.stop()
    this.vrmModel = null
    this.callbacks = {}
    console.log('[ExpressionSync] 资源已释放')
  }
  
  /**
   * 设置同步偏移量
   */
  setSyncOffset(offset) {
    this.config.syncOffset = offset
    console.log(`[ExpressionSync] 同步偏移量设置为: ${offset}ms`)
  }
  
  /**
   * 动态校准同步
   */
  calibrate(offset) {
    this.setSyncOffset(this.config.syncOffset + offset)
    console.log(`[ExpressionSync] 校准完成，新偏移量: ${this.config.syncOffset}ms`)
  }
  
  /**
   * 更新配置
   */
  updateConfig(newConfig) {
    this.config = { ...this.config, ...newConfig }
    console.log('[ExpressionSync] 配置已更新:', this.config)
  }
  
  /**
   * 添加自定义表情映射
   */
  addExpressionMapping(keyword, expression) {
    EMOTION_MAP[keyword] = expression
    console.log(`[ExpressionSync] 添加映射: "${keyword}" → ${expression}`)
  }
  
  /**
   * 获取当前状态
   */
  getStatus() {
    return {
      isRunning: this._isRunning,
      currentExpression: this._currentExpression,
      sequenceIndex: this._sequenceIndex,
      totalSegments: this._textSegments.length,
      config: { ...this.config }
    }
  }
  
  /**
   * 测试接口：验证文本表情同步效果
   */
  test(text, options = {}) {
    console.log('[ExpressionSync] 开始测试:', text)
    
    return new Promise(async (resolve) => {
      const results = []
      
      this.setCallbacks({
        onStart: (info) => {
          results.push({ type: 'start', ...info })
        },
        onSegmentStart: (info) => {
          results.push({ type: 'segment', ...info })
        },
        onExpressionChange: (expression) => {
          results.push({ type: 'expression', name: expression, timestamp: Date.now() })
        },
        onComplete: () => {
          results.push({ type: 'complete', timestamp: Date.now() })
          resolve({
            success: true,
            text,
            totalSegments: this._textSegments.length,
            results
          })
        },
        onStop: () => {
          results.push({ type: 'stopped', timestamp: Date.now() })
          resolve({
            success: false,
            text,
            reason: 'stopped',
            results
          })
        }
      })
      
      await this.start(text)
    })
  }
  
  /**
   * 获取可用表情列表
   */
  getAvailableExpressions() {
    return ['happy', 'sad', 'surprised', 'angry', 'neutral']
  }
  
  /**
   * 获取表情映射表
   */
  getExpressionMap() {
    return { ...EMOTION_MAP }
  }
}

/**
 * 测试用例生成器
 */
export class ExpressionSyncTester {
  static testCases = [
    {
      name: '简单问候',
      text: '你好！我是数字人助手。',
      expectedExpressions: ['happy']
    },
    {
      name: '带有情感的句子',
      text: '今天天气真好，我很开心！',
      expectedExpressions: ['happy']
    },
    {
      name: '疑问句式',
      text: '你知道这个问题的答案吗？',
      expectedExpressions: ['surprised']
    },
    {
      name: '复杂情感',
      text: '听到这个消息我很惊讶，但是也很开心！',
      expectedExpressions: ['surprised', 'happy']
    }
  ]
  
  /**
   * 运行所有测试用例
   */
  static async runAllTests(controller) {
    console.log('[ExpressionSyncTester] 开始运行测试用例')
    
    const results = []
    
    for (const testCase of this.testCases) {
      console.log(`[ExpressionSyncTester] 测试: ${testCase.name}`)
      
      const result = await controller.test(testCase.text)
      result.testCaseName = testCase.name
      result.expectedExpressions = testCase.expectedExpressions
      
      // 检查是否匹配预期表情
      const actualExpressions = result.results
        .filter(r => r.type === 'expression')
        .map(r => r.name)
      
      result.matchedExpected = actualExpressions.some(exp => 
        testCase.expectedExpressions.includes(exp)
      )
      
      results.push(result)
      
      console.log(`[ExpressionSyncTester] ${testCase.name}: ${result.matchedExpected ? '通过' : '未通过'}`)
    }
    
    // 生成测试报告
    const passed = results.filter(r => r.matchedExpected).length
    const total = results.length
    
    console.log(`\n[ExpressionSyncTester] 测试完成: ${passed}/${total} 通过`)
    
    return {
      passed,
      total,
      results
    }
  }
}
