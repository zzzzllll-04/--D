/**
 * 骨骼动画控制器 (Animation Controller)
 * =========================================
 * 核心功能：
 * - 动画片段播放（支持循环和单次）
 * - 多动画层混合与交叉淡入淡出
 * - 参数控制: motion_scale, random, blend_time
 * - 微动作叠加层
 */

import { ALL_CLIPS, clipByName } from './motionLibrary.js'

/**
 * 动画播放器实例
 * @param {Object} boneCache - VRM HumanoidBone 骨骼引用映射
 */
export class AnimationController {
  constructor(boneCache) {
    this.bones = boneCache
    /** @type {Map<string, ActiveClip>} 活跃的动画层 */
    this.layers = new Map()
    /** @type {Map<string, number>} 骨骼旋转累积值 */
    this.boneAccum = new Map()
    /** 是否反转手臂参数（部分VRM模型手臂朝向相反） */
    this.reverseArmParams = false
  }

  // ==================== 参数 ====================
  /** 动作幅度缩放 (0.0~2.0) */
  motionScale = 1.0
  /** 随机扰动幅度 (0.0~1.0) */
  randomness = 0.15
  /** 默认混合时间 (s) */
  defaultBlendTime = 0.4

  /**
   * 播放动画片段
   * @param {string} clipName - 动画名称
   * @param {object} opts - { blendTime, scale, loop, speed, layer }
   * @returns {string} 分配的层ID
   */
  play(clipName, opts = {}) {
    const clip = clipByName(clipName)
    if (!clip) { console.warn(`Animation "${clipName}" not found`); return null }

    const blendTime = opts.blendTime ?? this.defaultBlendTime
    const layerId = opts.layer || clipName + '_' + Date.now()
    const scale = (opts.scale ?? 1.0) * this.motionScale

    const active = {
      clip,
      startTime: performance.now() / 1000,
      scale,
      speed: opts.speed ?? 1.0,
      loop: opts.loop ?? clip.loop,
      blendIn: blendTime,
      blendOut: blendTime,
      weight: 0,        // 当前混合权重 0~1
      elapsed: 0,
      state: 'blending_in', // blending_in | active | blending_out
    }

    // 如果同一个clip已在播放，跳过
    for (const [id, layer] of this.layers) {
      if (layer.clip.name === clipName && layer.state !== 'blending_out') {
        return id
      }
    }

    this.layers.set(layerId, active)
    return layerId
  }

  /**
   * 停止指定动画层
   * @param {string} layerId
   */
  stop(layerId, blendOut = null) {
    const layer = this.layers.get(layerId)
    if (!layer) return
    layer.state = 'blending_out'
    layer.blendOut = blendOut ?? this.defaultBlendTime
  }

  /** 停止所有动画 */
  stopAll(blendOut = 0.3) {
    for (const [, layer] of this.layers) {
      layer.state = 'blending_out'
      layer.blendOut = blendOut
    }
  }

  /**
   * 替换式播放（停止当前类别并播放新动画）
   * @param {string} clipName
   * @param {string} category - 类别名，用于停止同类别动画
   */
  playCategory(clipName, category, opts = {}) {
    // 停止同类别的其他动画
    for (const [id, layer] of this.layers) {
      if (layer.clip.category === category && layer.clip.name !== clipName) {
        this.stop(id)
      }
    }
    return this.play(clipName, { ...opts, layer: category + '_main' })
  }

  /** 切换到新状态，平滑过渡 */
  transition(clipName, opts = {}) {
    const blendTime = opts.blendTime ?? this.defaultBlendTime
    // 标记所有当前活动层为淡出
    for (const [id, layer] of this.layers) {
      if (layer.state === 'active' || layer.state === 'blending_in') {
        this.stop(id, blendTime * 1.2)
      }
    }
    // 播放新动画
    return this.play(clipName, { ...opts, blendTime })
  }

  /**
   * 每帧更新 — 计算所有骨骼的目标旋转
   * @param {number} dt - 上一帧到现在的秒数
   * @returns {Map<string, {rx, ry, rz}>} 骨骼名 -> 混合后的旋转值
   */
  update(dt) {
    const now = performance.now() / 1000
    const boneTargets = new Map()
    const boneWeights = new Map()

    const toRemove = []

    for (const [id, layer] of this.layers) {
      const elapsed = (now - layer.startTime) * layer.speed
      layer.elapsed = elapsed

      // 更新混合权重
      switch (layer.state) {
        case 'blending_in':
          if (layer.blendIn > 0 && elapsed <= layer.blendIn) {
            layer.weight = easeInOut(elapsed / layer.blendIn)
          } else {
            layer.weight = 1.0
            layer.state = 'active'
          }
          break
        case 'blending_out':
          if (layer.blendOut > 0) {
            layer.weight = Math.max(0, layer.weight - dt / layer.blendOut)
          }
          if (layer.weight <= 0.001) {
            toRemove.push(id)
            continue
          }
          break
        case 'active':
          layer.weight = 1.0
          break
      }

      // 检查是否需要循环或结束
      const clipDur = layer.clip.duration / layer.speed
      if (!layer.loop && elapsed >= clipDur && layer.state === 'active') {
        layer.state = 'blending_out'
        layer.blendOut = 0.3
      }
      if (layer.loop && elapsed > clipDur) {
        layer.startTime = now - (elapsed % clipDur)
      }

      // 采样每个骨骼的关键帧
      const t = layer.loop ? (elapsed % clipDur) / clipDur : Math.min(elapsed / clipDur, 1.0)

      for (const boneTrack of layer.clip.layers) {
        const boneName = boneTrack.bone
        if (!this.bones[boneName]) continue

        const rot = sampleTrack(boneTrack.track, t)

        // 添加随机扰动
        if (this.randomness > 0) {
          rot.rx += (Math.random() - 0.5) * this.randomness * 0.04 * layer.weight
          rot.ry += (Math.random() - 0.5) * this.randomness * 0.04 * layer.weight
          rot.rz += (Math.random() - 0.5) * this.randomness * 0.02 * layer.weight
        }

        // 累积加权旋转
        const w = layer.weight * layer.scale
        if (!boneTargets.has(boneName)) {
          boneTargets.set(boneName, { rx: 0, ry: 0, rz: 0 })
          boneWeights.set(boneName, 0)
        }
        const tgt = boneTargets.get(boneName)
        tgt.rx += rot.rx * w
        tgt.ry += rot.ry * w
        tgt.rz += rot.rz * w
        boneWeights.set(boneName, boneWeights.get(boneName) + w)
      }
    }

    // 清理已结束的层
    for (const id of toRemove) this.layers.delete(id)

    // 归一化权重
    const result = new Map()
    for (const [name, tgt] of boneTargets) {
      const w = boneWeights.get(name) || 1
      let rx = tgt.rx / Math.max(w, 1)
      let ry = tgt.ry / Math.max(w, 1)
      let rz = tgt.rz / Math.max(w, 1)
      // 反转手臂参数：部分VRM模型手臂朝向相反，需取反z轴旋转
      if (this.reverseArmParams && (name === 'leftUpperArm' || name === 'leftLowerArm' || name === 'rightUpperArm' || name === 'rightLowerArm')) {
        rz = -rz
      }
      result.set(name, { rx, ry, rz })
    }

    return result
  }

  /** 获取当前活跃层数 */
  get activeLayerCount() {
    let count = 0
    for (const [, l] of this.layers) {
      if (l.state !== 'blending_out') count++
    }
    return count
  }

  /** 销毁 */
  dispose() {
    this.layers.clear()
    this.boneAccum.clear()
  }
}

// ==================== 工具函数 ====================

/** 对关键帧轨道进行线性插值采样 */
function sampleTrack(track, t) {
  if (!track || track.length === 0) return { rx: 0, ry: 0, rz: 0 }
  if (track.length === 1) return { ...track[0] }

  // 找到 t 所在区间
  let i0 = 0
  for (let i = 1; i < track.length; i++) {
    if (track[i].t >= t) { i0 = i - 1; break }
    i0 = i
  }
  const k0 = track[i0]
  const k1 = track[Math.min(i0 + 1, track.length - 1)]

  if (k0.t === k1.t) return { rx: k0.rx || 0, ry: k0.ry || 0, rz: k0.rz || 0 }

  const alpha = (t - k0.t) / (k1.t - k0.t)
  return {
    rx: lerp(k0.rx || 0, k1.rx || 0, alpha),
    ry: lerp(k0.ry || 0, k1.ry || 0, alpha),
    rz: lerp(k0.rz || 0, k1.rz || 0, alpha),
  }
}

function lerp(a, b, t) { return a + (b - a) * Math.max(0, Math.min(1, t)) }

function easeInOut(t) { return t < 0.5 ? 2 * t * t : -1 + (4 - 2 * t) * t }

export default AnimationController
