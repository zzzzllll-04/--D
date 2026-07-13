/**
 * 微动作叠加层 (Micro-Motion Layer)
 * =====================================
 * 在所有动画之上叠加微小的、自然的随机动作
 * 模拟真实人类不可能完全静止的特性：
 * - 眼球微动 (saccade)
 * - 手指微颤
 * - 呼吸波动
 * - 不自主重心微调
 */

const TWO_PI = Math.PI * 2

export class MicroMotionLayer {
  constructor() {
    /** 微动强度 */
    this.intensity = 0.15
    /** 噪声种子 */
    this.seed = 0
    /** 时间累计 */
    this.elapsed = 0
  }

  /**
   * 每帧计算微动偏移
   * @param {number} dt - 秒
   * @returns {Map<string, {rx, ry, rz}>} 骨骼微调值
   */
  update(dt) {
    this.elapsed += dt
    this.seed += dt * 0.7
    const t = this.elapsed
    const result = new Map()

    result.set('head', {
      rx: perlin1D(t * 0.45 + 1.2) * 0.008 * this.intensity,
      ry: perlin1D(t * 0.38 + 0.7) * 0.012 * this.intensity,
      rz: perlin1D(t * 0.52 + 2.1) * 0.005 * this.intensity,
    })

    result.set('leftUpperArm', {
      rx: perlin1D(t * 0.6 + 3) * 0.005 * this.intensity,
      ry: perlin1D(t * 0.4 + 4) * 0.004 * this.intensity,
      rz: perlin1D(t * 0.55 + 5) * 0.005 * this.intensity,
    })

    result.set('rightUpperArm', {
      rx: perlin1D(t * 0.6 + 6) * 0.005 * this.intensity,
      ry: perlin1D(t * 0.4 + 7) * 0.004 * this.intensity,
      rz: perlin1D(t * 0.55 + 8) * 0.005 * this.intensity,
    })

    result.set('leftHand', {
      rx: perlin1D(t * 1.2 + 9) * 0.01 * this.intensity,
      ry: perlin1D(t * 1.1 + 10) * 0.01 * this.intensity,
      rz: perlin1D(t * 1.3 + 11) * 0.008 * this.intensity,
    })

    result.set('rightHand', {
      rx: perlin1D(t * 1.2 + 12) * 0.01 * this.intensity,
      ry: perlin1D(t * 1.1 + 13) * 0.01 * this.intensity,
      rz: perlin1D(t * 1.3 + 14) * 0.008 * this.intensity,
    })

    return result
  }

  dispose() {}
}

// 简易一维 Perlin-like 噪声（多正弦叠加模拟）
function perlin1D(x) {
  return (
    Math.sin(x * 0.71) * 0.6 +
    Math.sin(x * 1.36 + 1.1) * 0.3 +
    Math.sin(x * 2.84 + 2.5) * 0.15 +
    Math.sin(x * 5.17 + 4.2) * 0.07
  )
}

export default MicroMotionLayer
