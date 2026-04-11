<template>
  <canvas
    ref="canvas"
    class="ingredient-model-canvas"
    :style="{ width: width + 'px', height: height + 'px', cursor: dragging ? 'grabbing' : 'grab' }"
    @mousedown="onMouseDown"
    @touchstart.prevent="onTouchStart"
  />
</template>

<script setup>
import { onMounted, onUnmounted, ref, watch } from 'vue'
import * as THREE from 'three'
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js'

const props = defineProps({
  modelPath: { type: String, required: true },
  width:     { type: Number, default: 110 },
  height:    { type: Number, default: 110 },
})

const canvas = ref(null)
let animId, renderer, scene, camera, model

// drag state
const dragging = ref(false)
let lastX = 0
let lastY = 0

function onMouseDown(e) {
  dragging.value = true
  lastX = e.clientX
  lastY = e.clientY
}

function onMouseMove(e) {
  if (!dragging.value || !model) return
  const dx = e.clientX - lastX
  const dy = e.clientY - lastY
  model.rotation.y += dx * 0.01
  model.rotation.x += dy * 0.01
  lastX = e.clientX
  lastY = e.clientY
}

function onMouseUp() {
  dragging.value = false
}

function onTouchStart(e) {
  if (!e.touches.length) return
  dragging.value = true
  lastX = e.touches[0].clientX
  lastY = e.touches[0].clientY
}

function onTouchMove(e) {
  if (!dragging.value || !model || !e.touches.length) return
  const dx = e.touches[0].clientX - lastX
  const dy = e.touches[0].clientY - lastY
  model.rotation.y += dx * 0.01
  model.rotation.x += dy * 0.01
  lastX = e.touches[0].clientX
  lastY = e.touches[0].clientY
}

function onTouchEnd() {
  dragging.value = false
}

function loadModel(path) {
  if (model) {
    scene.remove(model)
    model = null
  }
  const loader = new GLTFLoader()
  loader.load(
    path,
    (gltf) => {
      model = gltf.scene
      const box    = new THREE.Box3().setFromObject(model)
      const centre = new THREE.Vector3()
      const size   = new THREE.Vector3()
      box.getCenter(centre)
      box.getSize(size)
      const maxDim = Math.max(size.x, size.y, size.z)
      const scale  = 4.0 / maxDim
      model.scale.setScalar(scale)
      model.position.set(
        -centre.x * scale,
        -centre.y * scale,
        -centre.z * scale,
      )
      scene.add(model)
    },
    undefined,
    (err) => console.warn('[IngredientModel] load error for', path, err),
  )
}

onMounted(() => {
  const { width, height } = props
  const dpr = Math.min(window.devicePixelRatio, 2)

  renderer = new THREE.WebGLRenderer({ canvas: canvas.value, alpha: true, antialias: true })
  renderer.setSize(width * dpr, height * dpr, false)
  renderer.setPixelRatio(1)

  scene  = new THREE.Scene()
  camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 200)
  camera.position.set(0, 0, 10)
  camera.lookAt(0, 0, 0)

  scene.add(new THREE.AmbientLight(0xffffff, 1.4))
  const sun = new THREE.DirectionalLight(0xffffff, 0.8)
  sun.position.set(5, 10, 5)
  scene.add(sun)

  loadModel(props.modelPath)

  const animate = () => {
    animId = requestAnimationFrame(animate)
    if (model && !dragging.value) model.rotation.y += 0.008
    renderer.render(scene, camera)
  }
  animate()

  window.addEventListener('mousemove', onMouseMove)
  window.addEventListener('mouseup', onMouseUp)
  window.addEventListener('touchmove', onTouchMove, { passive: true })
  window.addEventListener('touchend', onTouchEnd)
})

watch(() => props.modelPath, (path) => {
  if (path) loadModel(path)
})

onUnmounted(() => {
  cancelAnimationFrame(animId)
  renderer?.dispose()
  window.removeEventListener('mousemove', onMouseMove)
  window.removeEventListener('mouseup', onMouseUp)
  window.removeEventListener('touchmove', onTouchMove)
  window.removeEventListener('touchend', onTouchEnd)
})
</script>

<style scoped>
.ingredient-model-canvas { display: block; }
</style>
