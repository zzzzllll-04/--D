/**
 * VRoid VRM 动作库
 * =====================
 * 基于 @pixiv/three-vrm v3 NormalizedBone 坐标系的骨骼动画关键帧。
 *
 * VRM 1.0 NormalizedBone 局部坐标系（右手定则）：
 *   Y+ → 指向子骨骼方向（上臂: 肩→肘, T-pose时水平向外）
 *   Z+ → 前方
 *   X+ → 右手定则补全
 *
 * 因此手臂从T-pose下垂 = 绕Z轴旋转（不是X轴）：
 *   左臂: rz 负值 ≈ -1.5 ~ -1.6 rad
 *   右臂: rz 正值 ≈ +1.5 ~ +1.6 rad
 *
 * 每个动画片段结构：
 *   { name, duration, loop, category, layers: [{bone, track:[{t, rx, ry, rz}]}] }
 *   t ∈ [0,1] 归一化时间，rx/ry/rz 为欧拉角(弧度)
 */

// ==================== 骨骼基准常量 ====================

/** 自然垂手 - 左臂从T-pose绕Z轴下放（VRoid NormalizedBone: 左臂rz为负值） */
const ARM_DOWN_LEFT  = { rx: 0.0, ry: 0.0, rz: -1.55 }

/** 自然垂手 - 右臂从T-pose绕Z轴下放（VRoid NormalizedBone: 右臂rz为正值） */
const ARM_DOWN_RIGHT = { rx: 0.0, ry: 0.0, rz:  1.55 }

/** 手臂微前伸时的自然垂放 */
const ARM_DOWN_LEFT_FWD  = { rx: 0.0, ry: -0.12, rz: -1.58 }
const ARM_DOWN_RIGHT_FWD = { rx: 0.0, ry:  0.12, rz:  1.58 }

// ==================== 待机类 ====================

/** 待机呼吸 — 仅胸腔微微起伏（幅度已降低50%） */
export const IDLE_BREATHING = {
  name: 'idle_breathing',
  duration: 5.0,
  loop: true,
  category: 'idle',
  layers: [
    {
      bone: 'spine',
      track: [
        { t: 0.0,  rx: -0.008, rz: 0 },
        { t: 0.25, rx:  0.010, rz: 0 },
        { t: 0.5,  rx: -0.008, rz: 0 },
        { t: 0.75, rx:  0.010, rz: 0 },
        { t: 1.0,  rx: -0.008, rz: 0 },
      ],
    },
    {
      bone: 'chest',
      track: [
        { t: 0.0,  rx: -0.010, rz: 0 },
        { t: 0.25, rx:  0.012, rz: 0 },
        { t: 0.5,  rx: -0.010, rz: 0 },
        { t: 0.75, rx:  0.012, rz: 0 },
        { t: 1.0,  rx: -0.010, rz: 0 },
      ],
    },
    {
      bone: 'leftUpperArm',
      track: [
        { t: 0.0, ...ARM_DOWN_LEFT },
        { t: 1.0, ...ARM_DOWN_LEFT },
      ],
    },
    {
      bone: 'rightUpperArm',
      track: [
        { t: 0.0, ...ARM_DOWN_RIGHT },
        { t: 1.0, ...ARM_DOWN_RIGHT },
      ],
    },
  ],
}

/** 待机重心转移 — 已禁用晃动 */
export const IDLE_SWAY = {
  name: 'idle_sway',
  duration: 8.0,
  loop: true,
  category: 'idle',
  layers: [
    {
      bone: 'spine',
      track: [
        { t: 0.0, rz: 0, rx: -0.04 },
        { t: 1.0, rz: 0, rx: -0.04 },
      ],
    },
    {
      bone: 'chest',
      track: [
        { t: 0.0, rz: 0, rx: -0.05 },
        { t: 1.0, rz: 0, rx: -0.05 },
      ],
    },
  ],
}

// ==================== 说话类 ====================

/** 说话-平静讲述 */
export const TALK_GENTLE = {
  name: 'talk_gentle',
  duration: 2.5,
  loop: true,
  category: 'talking',
  layers: [
    {
      bone: 'head',
      track: [
        { t: 0.0,  ry: 0,     rx: 0.012 },
        { t: 0.25, ry:  0.05, rx: 0.025 },
        { t: 0.5,  ry: -0.015, rx: 0 },
        { t: 0.75, ry:  0.04, rx: 0.02 },
        { t: 1.0,  ry: 0,     rx: 0.012 },
      ],
    },
    {
      bone: 'neck',
      track: [
        { t: 0.0,  ry: 0 },
        { t: 0.25, ry:  0.03 },
        { t: 0.5,  ry: -0.01 },
        { t: 0.75, ry:  0.02 },
        { t: 1.0,  ry: 0 },
      ],
    },
    {
      bone: 'rightUpperArm',
      track: [
        { t: 0.0,  ...ARM_DOWN_RIGHT },
        { t: 0.3,  rx: 0.05, ry: 0.25, rz: 1.3 },
        { t: 0.6,  ...ARM_DOWN_RIGHT },
        { t: 0.8,  rx: 0.04, ry: 0.2,  rz: 1.35 },
        { t: 1.0,  ...ARM_DOWN_RIGHT },
      ],
    },
    {
      bone: 'rightLowerArm',
      track: [
        { t: 0.0,  rx: 0.01, rz: -0.03 },
        { t: 0.3,  rx: 0.35, rz: -0.1 },
        { t: 0.6,  rx: 0.02, rz: -0.03 },
        { t: 0.8,  rx: 0.28, rz: -0.08 },
        { t: 1.0,  rx: 0.01, rz: -0.03 },
      ],
    },
    {
      bone: 'leftUpperArm',
      track: [
        { t: 0.0,  ...ARM_DOWN_LEFT },
        { t: 0.5,  rx: 0.03, ry: -0.04, rz: -1.57 },
        { t: 1.0,  ...ARM_DOWN_LEFT },
      ],
    },
  ],
}

/** 说话-热情讲解 */
export const TALK_ENTHUSIASTIC = {
  name: 'talk_enthusiastic',
  duration: 1.8,
  loop: true,
  category: 'talking',
  layers: [
    {
      bone: 'head',
      track: [
        { t: 0.0,  ry:  0.04, rx: 0.03 },
        { t: 0.2,  ry:  0.1,  rx: 0.05 },
        { t: 0.4,  ry: -0.05, rx: 0.015 },
        { t: 0.6,  ry:  0.08, rx: 0.04 },
        { t: 0.8,  ry: -0.03, rx: 0.025 },
        { t: 1.0,  ry:  0.04, rx: 0.03 },
      ],
    },
    {
      bone: 'rightUpperArm',
      track: [
        { t: 0.0,   ...ARM_DOWN_RIGHT },
        { t: 0.25,  rx: 0.15, ry: 0.55, rz: 1.05 },  // 大幅上扬手势
        { t: 0.5,   ...ARM_DOWN_RIGHT },
        { t: 0.75,  rx: 0.12, ry: 0.45, rz: 1.12 },
        { t: 1.0,   ...ARM_DOWN_RIGHT },
      ],
    },
    {
      bone: 'rightLowerArm',
      track: [
        { t: 0.0,  rx: 0.05, rz: -0.04 },
        { t: 0.25, rx: 0.35, rz: -0.22 },
        { t: 0.5,  rx: 0.06, rz: -0.05 },
        { t: 0.75, rx: 0.28, rz: -0.18 },
        { t: 1.0,  rx: 0.05, rz: -0.04 },
      ],
    },
    {
      bone: 'leftUpperArm',
      track: [
        { t: 0.0,  ...ARM_DOWN_LEFT },
        { t: 0.5,  rx: 0.08, ry: -0.15, rz: -1.6 },
        { t: 1.0,  ...ARM_DOWN_LEFT },
      ],
    },
    {
      bone: 'leftLowerArm',
      track: [
        { t: 0.0,  rx: 0.02, rz: 0.03 },
        { t: 0.5,  rx: 0.28, rz: 0.08 },
        { t: 1.0,  rx: 0.02, rz: 0.03 },
      ],
    },
  ],
}

/** 说话-思考中 — 手扶下巴姿态 */
export const TALK_THINKING = {
  name: 'talk_thinking',
  duration: 3.0,
  loop: true,
  category: 'talking',
  layers: [
    {
      bone: 'head',
      track: [
        { t: 0.0,  rz:  0.1,  rx: 0.03 },
        { t: 0.3,  rz:  0.14, rx: 0.04 },
        { t: 0.5,  rz:  0.08, rx: 0.02 },
        { t: 0.7,  rz:  0.12, rx: 0.035 },
        { t: 1.0,  rz:  0.1,  rx: 0.03 },
      ],
    },
    {
      bone: 'neck',
      track: [
        { t: 0.0, rz: 0.04 },
        { t: 1.0, rz: 0.04 },
      ],
    },
    {
      bone: 'rightUpperArm',
      track: [
        { t: 0.0,  rx: 0.6,  ry: 0.55, rz: 1.0 },   // 抬至胸前扶下巴
        { t: 0.4,  rx: 0.65, ry: 0.52, rz: 0.98 },
        { t: 0.6,  rx: 0.58, ry: 0.57, rz: 1.02 },
        { t: 1.0,  rx: 0.6,  ry: 0.55, rz: 1.0 },
      ],
    },
    {
      bone: 'rightLowerArm',
      track: [
        { t: 0.0,  rx: 1.5,  rz: -0.35 },
        { t: 0.5,  rx: 1.55, rz: -0.33 },
        { t: 1.0,  rx: 1.5,  rz: -0.35 },
      ],
    },
    {
      bone: 'leftUpperArm',
      track: [
        { t: 0.0,  ...ARM_DOWN_LEFT },
        { t: 1.0,  ...ARM_DOWN_LEFT },
      ],
    },
  ],
}

// ==================== 情绪类 ====================

/** 欢迎致意 — 鞠躬行礼 */
export const EMOTE_WELCOME = {
  name: 'emote_welcome',
  duration: 2.2,
  loop: false,
  category: 'emotion',
  layers: [
    {
      bone: 'spine',
      track: [
        { t: 0.0, rx: 0 },
        { t: 0.25, rx: 0.4 },
        { t: 0.5,  rx: 0.4 },
        { t: 0.75, rx: 0.06 },
        { t: 1.0,  rx: 0 },
      ],
    },
    {
      bone: 'chest',
      track: [
        { t: 0.0, rx: 0 },
        { t: 0.25, rx: 0.45 },
        { t: 0.5,  rx: 0.45 },
        { t: 0.75, rx: 0.07 },
        { t: 1.0,  rx: 0 },
      ],
    },
    {
      bone: 'upperChest',
      track: [
        { t: 0.0, rx: 0 },
        { t: 0.25, rx: 0.4 },
        { t: 0.5,  rx: 0.4 },
        { t: 0.75, rx: 0.06 },
        { t: 1.0,  rx: 0 },
      ],
    },
    {
      bone: 'neck',
      track: [
        { t: 0.0, rx: 0 },
        { t: 0.25, rx: 0.5 },
        { t: 0.5,  rx: 0.5 },
        { t: 0.75, rx: 0.08 },
        { t: 1.0,  rx: 0 },
      ],
    },
    {
      bone: 'head',
      track: [
        { t: 0.0, rx: 0 },
        { t: 0.25, rx: 0.55 },
        { t: 0.5,  rx: 0.55 },
        { t: 0.75, rx: 0.08 },
        { t: 1.0,  rx: 0 },
      ],
    },
  ],
}

/** 愉悦 — 点头轻快 */
export const EMOTE_HAPPY = {
  name: 'emote_happy',
  duration: 2.5,
  loop: false,
  category: 'emotion',
  layers: [
    {
      bone: 'head',
      track: [
        { t: 0.0,  rx: 0.015 },
        { t: 0.2,  rx: 0.08 },
        { t: 0.35, rx: 0 },
        { t: 0.5,  rx: 0.06 },
        { t: 0.65, rx: 0.01 },
        { t: 0.8,  rx: 0.05 },
        { t: 1.0,  rx: 0.015 },
      ],
    },
    {
      bone: 'chest',
      track: [
        { t: 0.0,  rx: -0.01 },
        { t: 0.2,  rx: -0.03 },
        { t: 0.5,  rx: -0.015 },
        { t: 1.0,  rx: -0.01 },
      ],
    },
    {
      bone: 'rightUpperArm',
      track: [
        { t: 0.0,  ...ARM_DOWN_RIGHT },
        { t: 0.3,  rx: 0.08, ry: 0.3, rz: 1.3 },
        { t: 0.7,  ...ARM_DOWN_RIGHT },
        { t: 1.0,  ...ARM_DOWN_RIGHT },
      ],
    },
  ],
}

/** 好奇 — 身体前倾 + 歪头 */
export const EMOTE_CURIOUS = {
  name: 'emote_curious',
  duration: 2.5,
  loop: false,
  category: 'emotion',
  layers: [
    {
      bone: 'spine',
      track: [
        { t: 0.0,  rx: 0 },
        { t: 0.3,  rx: 0.1 },
        { t: 0.65, rx: 0.1 },
        { t: 1.0,  rx: 0 },
      ],
    },
    {
      bone: 'head',
      track: [
        { t: 0.0,  rz: 0,     rx: 0 },
        { t: 0.3,  rz:  0.15, rx: 0.05 },
        { t: 0.55, rz:  0.18, rx: 0.06 },
        { t: 0.75, rz:  0.1,  rx: 0.03 },
        { t: 1.0,  rz: 0,     rx: 0 },
      ],
    },
  ],
}

/** 认真倾听 — 微前倾 + 头轻点 */
export const EMOTE_LISTENING = {
  name: 'emote_listening',
  duration: 3.5,
  loop: true,
  category: 'emotion',
  layers: [
    {
      bone: 'head',
      track: [
        { t: 0.0,  rx: 0.015, rz: 0 },
        { t: 0.2,  rx: 0.05,  rz: 0 },
        { t: 0.4,  rx: 0.015, rz:  0.03 },
        { t: 0.7,  rx: 0.04,  rz: -0.02 },
        { t: 1.0,  rx: 0.015, rz: 0 },
      ],
    },
    {
      bone: 'spine',
      track: [
        { t: 0.0,  rx: 0.015 },
        { t: 0.5,  rx: 0.04 },
        { t: 1.0,  rx: 0.015 },
      ],
    },
  ],
}

// ==================== 交互类 ====================

/** 指引方向 — 右手伸出指引，头跟随 */
export const INTERACT_POINT_RIGHT = {
  name: 'interact_point_right',
  duration: 2.0,
  loop: false,
  category: 'interaction',
  layers: [
    {
      bone: 'rightUpperArm',
      track: [
        { t: 0.0,  ...ARM_DOWN_RIGHT },
        { t: 0.3,  rx: 0.25, ry: 0.9,  rz: 1.05 },
        { t: 0.55, rx: 0.28, ry: 0.95, rz: 1.02 },
        { t: 0.85, rx: 0.05, ry: 0.12, rz: 1.48 },
        { t: 1.0,  ...ARM_DOWN_RIGHT },
      ],
    },
    {
      bone: 'rightLowerArm',
      track: [
        { t: 0.0,  rx: 0.02, rz: -0.04 },
        { t: 0.3,  rx: 0.12, rz: -0.06 },
        { t: 0.55, rx: 0.1,  rz: -0.06 },
        { t: 1.0,  rx: 0.02, rz: -0.04 },
      ],
    },
    {
      bone: 'head',
      track: [
        { t: 0.0,  ry: 0 },
        { t: 0.3,  ry:  0.35 },
        { t: 0.55, ry:  0.4 },
        { t: 0.85, ry:  0.06 },
        { t: 1.0,  ry: 0 },
      ],
    },
  ],
}

/** 双手合十 — 佛教礼仪 */
export const INTERACT_PRAY = {
  name: 'interact_pray',
  duration: 2.0,
  loop: false,
  category: 'interaction',
  layers: [
    {
      bone: 'leftUpperArm',
      track: [
        { t: 0.0,  ...ARM_DOWN_LEFT },
        { t: 0.35, rx: 0.15, ry: -0.5, rz: -0.95 },
        { t: 0.7,  rx: 0.12, ry: -0.47, rz: -0.92 },
        { t: 1.0,  ...ARM_DOWN_LEFT },
      ],
    },
    {
      bone: 'leftLowerArm',
      track: [
        { t: 0.0,  rx: 0.02, rz: 0.04 },
        { t: 0.35, rx: 1.6,  rz: 0.35 },
        { t: 0.7,  rx: 1.65, rz: 0.37 },
        { t: 1.0,  rx: 0.02, rz: 0.04 },
      ],
    },
    {
      bone: 'rightUpperArm',
      track: [
        { t: 0.0,  ...ARM_DOWN_RIGHT },
        { t: 0.35, rx: 0.15, ry: 0.5, rz: 0.95 },
        { t: 0.7,  rx: 0.12, ry: 0.47, rz: 0.92 },
        { t: 1.0,  ...ARM_DOWN_RIGHT },
      ],
    },
    {
      bone: 'rightLowerArm',
      track: [
        { t: 0.0,  rx: 0.02, rz: -0.04 },
        { t: 0.35, rx: 1.6,  rz: -0.35 },
        { t: 0.7,  rx: 1.65, rz: -0.37 },
        { t: 1.0,  rx: 0.02, rz: -0.04 },
      ],
    },
    {
      bone: 'head',
      track: [
        { t: 0.0,  rx: 0.015 },
        { t: 0.25, rx: 0.25 },
        { t: 0.6,  rx: 0.27 },
        { t: 1.0,  rx: 0.015 },
      ],
    },
  ],
}

// ==================== 动画注册表 ====================

export const ALL_CLIPS = [
  IDLE_BREATHING, IDLE_SWAY,
  TALK_GENTLE, TALK_ENTHUSIASTIC, TALK_THINKING,
  EMOTE_WELCOME, EMOTE_HAPPY, EMOTE_CURIOUS, EMOTE_LISTENING,
  INTERACT_POINT_RIGHT, INTERACT_PRAY,
]

export const CLIPS_BY_CATEGORY = {
  idle:        [IDLE_BREATHING, IDLE_SWAY],
  talking:     [TALK_GENTLE, TALK_ENTHUSIASTIC, TALK_THINKING],
  emotion:     [EMOTE_WELCOME, EMOTE_HAPPY, EMOTE_CURIOUS, EMOTE_LISTENING],
  interaction: [INTERACT_POINT_RIGHT, INTERACT_PRAY],
}

export const clipByName = (name) => ALL_CLIPS.find(c => c.name === name) || null

export default { ALL_CLIPS, CLIPS_BY_CATEGORY, clipByName }
