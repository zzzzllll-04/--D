/**
 * 数字人行为状态机 (Behavior State Machine)
 * =============================================
 * 驱动面部表情（VRM ExpressionManager）并管理 TTS 语音合成。
 * 身体保持静止，仅面部 + 口型 + 语音联动。
 *
 * 状态转换：
 *   IDLE → LISTENING → THINKING → SPEAKING → IDLE
 *
 * VRM 表情预设：
 *   happy, sad, surprised, angry — 情绪
 *   A, I, U, E, O — 口型（由 SpeechSynthesizer 控制）
 *   Blink — 眨眼（由 SpeechSynthesizer 控制）
 */

import { AnimationController } from './animationController.js'
import { SpeechSynthesizer } from './speechSynthesis.js'

// ==================== 状态定义 ====================
export const States = {
  IDLE: 'idle',
  LISTENING: 'listening',
  THINKING: 'thinking',
  SPEAKING: 'speaking',
}

// 情绪关键词 → 表情映射
const EMOTION_MAP = {
  欢迎: 'happy',
  你好: 'happy',
  您好: 'happy',
  开心: 'happy',
  高兴: 'happy',
  太好了: 'happy',
  很棒: 'happy',
  为什么: 'surprised',
  什么: 'surprised',
  怎么: 'surprised',
  如何: 'surprised',
  遗憾: 'sad',
  抱歉: 'sad',
  不对: 'surprised',
}

/**
 * 行为状态机（面部 + 语音版）
 */
export class BehaviorStateMachine {
  /**
   * @param {object} vrmModel - VRM 模型实例
   * @param {AnimationController} animCtrl - 保留兼容
   * @param {object} options - 配置选项
   * @param {function} options.onStatusChange - 状态变化回调
   * @param {function} options.onExpressionChange - 表情变化回调
   * @param {boolean} options.reverseArmParams - 是否反转手臂参数
   * @param {string} options.leftArmBone - 左臂骨骼名称
   * @param {string} options.rightArmBone - 右臂骨骼名称
   */
  constructor(vrmModel, animCtrl, options = {}) {
    this.vrmModel = vrmModel
    this.animCtrl = animCtrl
    
    // 从 options 中提取回调和配置
    this.callbacks = {
      onStatusChange: options.onStatusChange,
      onExpressionChange: options.onExpressionChange,
    }
    
    // 手臂配置
    this.reverseArmParams = options.reverseArmParams || false
    this.leftArmBone = options.leftArmBone || 'leftUpperArm'
    this.rightArmBone = options.rightArmBone || 'rightUpperArm'
    // 传递给动画控制器
    if (animCtrl) animCtrl.reverseArmParams = this.reverseArmParams

    this.state = States.IDLE
    this.idleTimer = 0
    this._emotionTimeout = null
    this._idleBlinkTimer = null

    // TTS 语音合成器
    this.tts = new SpeechSynthesizer(vrmModel, {
      onStart: () => {},
      onEnd: () => {},
      onVisemeChange: (viseme, char) => {
        console.log('[StateMachine] 口型变化:', viseme, char)
      },
    })
  }

  // ==================== 表情工具 ====================

  _setExpression(name, value = 1.0) {
    const exps = this.vrmModel?.expressionManager
    if (!exps) return
    try { exps.setValue(name, value) } catch (_) {}
  }

  _resetEmotions() {
    const exps = this.vrmModel?.expressionManager
    if (!exps) return
    try {
      exps.setValue('happy', 0)
      exps.setValue('sad', 0)
      exps.setValue('surprised', 0)
      exps.setValue('angry', 0)
    } catch (_) {}
  }

  _setNeutral() {
    this._resetEmotions()
    this._setExpression('happy', 0.2)
    this._notifyExpression('自然')
  }

  // ==================== 生命周期 ====================

  start() {
    this.state = States.IDLE
    this._setNeutral()
    this._startIdleBlinking()
    // 播放待机呼吸动画（包含手臂自然下垂姿态）
    this.animCtrl?.play('idle_breathing', { loop: true, blendTime: 0.3 })
    this._notifyStatus('在线待命中')
  }

  // ==================== 触发接口 ====================

  onUserListening() {
    this.state = States.LISTENING
    this._stopIdleBlinking()
    this.tts.stop()
    this._resetEmotions()
    this._setExpression('surprised', 0.3)
    this._notifyExpression('专注倾听')
    this._notifyStatus('正在聆听...')
  }

  onThinking() {
    this.state = States.THINKING
    this._stopIdleBlinking()
    this.tts.stop()
    this._resetEmotions()
    this._setExpression('sad', 0.15)
    this._notifyExpression('思考中')
    this._notifyStatus('思考中...')
  }

  /**
   * 开始说话 — 设置表情 + 启动 TTS 语音播报
   * @returns {number} 预估时长（毫秒），供 ui 做 fallback timeout
   */
  onSpeaking(text) {
    this.state = States.SPEAKING
    this._stopIdleBlinking()

    // 根据语气风格设置基础表情
    if (text.includes('！') || text.includes('!') || text.includes('精彩')) {
      this._resetEmotions()
      this._setExpression('happy', 0.7)
      this._notifyExpression('热情讲解')
    } else {
      this._resetEmotions()
      this._setExpression('happy', 0.4)
      this._notifyExpression('微笑讲解')
    }

    // 关键词触发临时情绪
    this._checkEmotion(text)

    this._notifyStatus('正在讲解...')

    // 启动 TTS 语音播报（口型自动同步）
    this.tts.speak(text).then(() => {
      // TTS 播报完毕自动回到待机
      if (this.state === States.SPEAKING) {
        this.onSpeakingDone()
      }
    })

    // 预估时长（中文约 4 字/秒）
    const estDuration = Math.max(text.length * 250, 2000)
    return estDuration
  }

  onSpeakingDone() {
    this.tts.stop()
    this.state = States.IDLE
    this.idleTimer = 0
    this._setNeutral()
    this._startIdleBlinking()
    // 恢复待机呼吸动画（含手臂自然下垂）
    this.animCtrl?.play('idle_breathing', { loop: true, blendTime: 0.3 })
    this._notifyStatus('在线待命中')
  }

  // ==================== 每帧更新 ====================

  /** @param {number} dt - 秒 */
  update(dt) {
    if (this.state === States.IDLE) {
      this.idleTimer += dt * 1000
    }
    // 面部 + 口型 + 眨眼由 SpeechSynthesizer 独立管理
  }

  // ==================== 内部 ====================

  _checkEmotion(text) {
    for (const [kw, expr] of Object.entries(EMOTION_MAP)) {
      if (text.includes(kw)) {
        this._setExpression(expr, 0.8)
        this._notifyExpression(kw)
        clearTimeout(this._emotionTimeout)
        this._emotionTimeout = setTimeout(() => {
          if (this.state === States.SPEAKING) {
            this._resetEmotions()
            this._setExpression('happy', 0.4)
          }
        }, 2500)
        break
      }
    }
  }

  _notifyStatus(text) {
    this.callbacks.onStatusChange?.(text)
  }

  _notifyExpression(text) {
    this.callbacks.onExpressionChange?.(text)
  }

  /** 待机时周期性眨眼 */
  _startIdleBlinking() {
    this._stopIdleBlinking()
    const schedule = () => {
      const interval = 2200 + Math.random() * 3500
      this._idleBlinkTimer = setTimeout(() => {
        if (this.state === States.IDLE) {
          try { this.vrmModel?.expressionManager?.setValue('Blink', 1) } catch (_) {}
          setTimeout(() => {
            try { this.vrmModel?.expressionManager?.setValue('Blink', 0) } catch (_) {}
          }, 130)
        }
        schedule()
      }, interval)
    }
    schedule()
  }

  _stopIdleBlinking() {
    clearTimeout(this._idleBlinkTimer)
    this._idleBlinkTimer = null
    try { this.vrmModel?.expressionManager?.setValue('Blink', 0) } catch (_) {}
  }

  dispose() {
    clearTimeout(this._emotionTimeout)
    this._stopIdleBlinking()
    this.tts?.dispose()
    this._resetEmotions()
  }
}

export default BehaviorStateMachine
