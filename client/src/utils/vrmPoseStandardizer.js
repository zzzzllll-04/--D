/**
 * VRM 形象姿态标准化工具
 * ========================
 * 统一处理不同来源 VRM 模型的朝向、位置与手臂坐标系差异，
 * 使新旧形象在对话界面中呈现一致的视觉标准。
 */
import * as THREE from 'three'
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js'
import { VRMLoaderPlugin } from '@pixiv/three-vrm'
/** 系统标准构图参数（与 Chat.vue 相机一致） */
export const CAMERA_POSITION = new THREE.Vector3(0, 0.93, 0.85)
export const CAMERA_LOOK_AT = new THREE.Vector3(0, 0.81, 0)

/** 标准化默认姿态 */
export const STANDARD_POSE = {
  positionX: 0,
  positionY: -0.70,
  positionZ: 0,
  rotationY: Math.PI,
  reverseArmParams: false,
}

/** 已知模型的出厂校准预设（覆盖自动检测） */
export const MODEL_PRESETS = {
  '/vrm/monk.vrm': {
    rotationY: 0,
    positionY: -0.70,
    reverseArmParams: false,
  },
  '/vrm/lingshan-ai.vrm': {
    rotationY: Math.PI,
    positionY: -0.70,
    reverseArmParams: false,
  },
  '/vrm-models/ling-shan.vrm': {
    rotationY: Math.PI,
    positionY: -0.70,
    reverseArmParams: false,
  },
}

const BONE_NAMES = [
  'hips', 'spine', 'chest', 'upperChest', 'neck', 'head',
  'leftShoulder', 'leftUpperArm', 'leftLowerArm', 'leftHand',
  'rightShoulder', 'rightUpperArm', 'rightLowerArm', 'rightHand',
  'leftUpperLeg', 'leftLowerLeg', 'leftFoot',
  'rightUpperLeg', 'rightLowerLeg', 'rightFoot',
]

/** 构建骨骼缓存 */
export function buildBoneCache(vrmModel) {
  const cache = {}
  for (const name of BONE_NAMES) {
    try {
      const node = vrmModel.humanoid?.getNormalizedBoneNode(name)
      if (node) cache[name] = node
    } catch (_) {}
  }
  return cache
}

/**
 * 检测模型面向相机所需的 Y 轴旋转（弧度）
 * 通过头部 -Z 轴（VRM 面部朝向）与相机方向的点积判断
 */
export function detectFacingRotation(vrmModel, cameraPos = CAMERA_POSITION) {
  const head = vrmModel.humanoid?.getNormalizedBoneNode('head')
  if (!head) return STANDARD_POSE.rotationY

  vrmModel.scene.updateMatrixWorld(true)

  const faceDir = new THREE.Vector3(0, 0, -1)
  faceDir.applyQuaternion(head.getWorldQuaternion(new THREE.Quaternion()))

  const modelPos = new THREE.Vector3()
  vrmModel.scene.getWorldPosition(modelPos)
  const toCamera = cameraPos.clone().sub(modelPos).normalize()

  return faceDir.dot(toCamera) >= 0 ? 0 : Math.PI
}

/**
 * 检测手臂骨骼坐标系是否与动作库一致
 * VRoid 标准：T-pose 时上臂 rz≈0，动画目标为左负右正
 */
export function detectArmConvention(boneCache) {
  const left = boneCache.leftUpperArm
  const right = boneCache.rightUpperArm
  if (!left || !right) return false

  const leftRz = left.rotation.z
  const rightRz = right.rotation.z

  // T-pose 或已正确朝下的模型
  if (leftRz <= 0.4 && rightRz >= -0.4) return false
  // 坐标系完全相反
  if (leftRz > 0.5 && rightRz < -0.5) return true
  // 仅左臂符号异常
  if (leftRz > 0.8) return true

  return false
}

/**
 * 根据模型高度自动计算垂直偏移，使头部对齐标准构图位置
 */
export function detectPositionY(vrmModel, targetHeadY = CAMERA_LOOK_AT.y) {
  const head = vrmModel.humanoid?.getNormalizedBoneNode('head')
  if (!head) return STANDARD_POSE.positionY

  vrmModel.scene.updateMatrixWorld(true)
  const headWorld = new THREE.Vector3()
  head.getWorldPosition(headWorld)

  const delta = targetHeadY - headWorld.y
  return clamp(vrmModel.scene.position.y + delta, -1.5, 0)
}

/**
 * 综合解析最终姿态配置
 * 优先级：用户显式配置 > 路径预设 > 自动检测 > 全局默认
 */
export function resolvePoseConfig({ avatarConfig, vrmPath, vrmModel, boneCache }) {
  const preset = MODEL_PRESETS[vrmPath] || {}
  const autoRotation = detectFacingRotation(vrmModel)
  const autoReverseArm = detectArmConvention(boneCache)

  const hasUserRotation = avatarConfig?.rotationY != null
  const hasUserPositionY = avatarConfig?.positionY != null
  const hasUserReverseArm = avatarConfig?.reverseArmParams != null

  const rotationY = hasUserRotation
    ? avatarConfig.rotationY
    : (preset.rotationY ?? autoRotation)

  const reverseArmParams = hasUserReverseArm
    ? avatarConfig.reverseArmParams
    : (preset.reverseArmParams ?? autoReverseArm)

  // 在确定朝向后检测垂直位置，使头部对齐标准构图
  let autoPositionY = STANDARD_POSE.positionY
  if (!hasUserPositionY) {
    const prevRot = vrmModel.scene.rotation.y
    vrmModel.scene.rotation.set(0, 0, 0)
    vrmModel.scene.rotation.y = rotationY
    vrmModel.scene.updateMatrixWorld(true)
    autoPositionY = detectPositionY(vrmModel)
    vrmModel.scene.rotation.y = prevRot
  }

  const positionY = hasUserPositionY
    ? avatarConfig.positionY
    : (preset.positionY ?? autoPositionY)

  return {
    positionX: avatarConfig?.positionX ?? preset.positionX ?? STANDARD_POSE.positionX,
    positionY,
    positionZ: avatarConfig?.positionZ ?? preset.positionZ ?? STANDARD_POSE.positionZ,
    rotationY,
    reverseArmParams,
    leftArmBone: avatarConfig?.leftArmBone || 'leftUpperArm',
    rightArmBone: avatarConfig?.rightArmBone || 'rightUpperArm',
    autoDetected: {
      rotationY: autoRotation,
      positionY: autoPositionY,
      reverseArmParams: autoReverseArm,
    },
  }
}

/** 将标准化姿态应用到 VRM 场景节点 */
export function applyModelTransform(vrmModel, poseConfig) {
  vrmModel.scene.position.set(
    poseConfig.positionX,
    poseConfig.positionY,
    poseConfig.positionZ,
  )
  vrmModel.scene.rotation.set(0, 0, 0)
  vrmModel.scene.rotation.y = poseConfig.rotationY
  vrmModel.scene.updateMatrixWorld(true)
}

/**
 * 从 URL 加载 VRM 并执行自动校准（管理后台使用）
 * @returns {Promise<{ rotationY, positionY, reverseArmParams, autoDetected }>}
 */
export async function calibrateVrmFromUrl(vrmPath) {
  const loader = new GLTFLoader()
  loader.register((parser) => new VRMLoaderPlugin(parser))

  const response = await fetch(vrmPath)
  if (!response.ok) throw new Error(`模型下载失败: HTTP ${response.status}`)

  const arrayBuffer = await response.arrayBuffer()
  const gltf = await new Promise((resolve, reject) => {
    loader.parse(arrayBuffer, '', resolve, reject)
  })

  const vrmModel = gltf.userData.vrm
  if (!vrmModel) throw new Error('无效的 VRM 文件')

  const boneCache = buildBoneCache(vrmModel)
  const preset = MODEL_PRESETS[vrmPath]

  // 先用临时旋转检测真实朝向
  const tempRotation = preset?.rotationY ?? detectFacingRotation(vrmModel)
  vrmModel.scene.rotation.y = tempRotation
  vrmModel.scene.updateMatrixWorld(true)

  const autoDetected = {
    rotationY: detectFacingRotation(vrmModel),
    positionY: detectPositionY(vrmModel),
    reverseArmParams: detectArmConvention(boneCache),
  }

  vrmModel.dispose?.()

  return {
    rotationY: preset?.rotationY ?? autoDetected.rotationY,
    positionY: preset?.positionY ?? autoDetected.positionY,
    reverseArmParams: preset?.reverseArmParams ?? autoDetected.reverseArmParams,
    autoDetected,
  }
}

/** 根据路径获取预设，若无预设则返回标准默认值 */
export function getPresetForPath(vrmPath) {
  return MODEL_PRESETS[vrmPath] || {
    rotationY: STANDARD_POSE.rotationY,
    positionY: STANDARD_POSE.positionY,
    reverseArmParams: STANDARD_POSE.reverseArmParams,
  }
}

function clamp(value, min, max) {
  return Math.max(min, Math.min(max, value))
}
