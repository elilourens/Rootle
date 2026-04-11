<template>
  <canvas ref="canvas" class="voxel-canvas" :style="{ width: width + 'px', height: height + 'px' }" />
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import * as THREE from 'three'
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js'

const props = defineProps({
  width:  { type: Number, default: 240 },
  height: { type: Number, default: 300 },
})

const canvas = ref(null)
let animId, renderer

onMounted(() => {
  const { width, height } = props
  const dpr = Math.min(window.devicePixelRatio, 2)

  renderer = new THREE.WebGLRenderer({ canvas: canvas.value, alpha: true, antialias: true })
  renderer.setSize(width * dpr, height * dpr, false)
  renderer.setPixelRatio(1)

  const scene = new THREE.Scene()
  const camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 200)
  camera.position.set(0, 0, 10)
  camera.lookAt(0, 0, 0)

  scene.add(new THREE.AmbientLight(0xffffff, 1.2))
  const sun = new THREE.DirectionalLight(0xffffff, 0.6)
  sun.position.set(5, 10, 5)
  scene.add(sun)

  let plant = null

  const loader = new GLTFLoader()
  loader.load(
    '/bonsai.glb',
    (gltf) => {
      plant = gltf.scene

      // Compute bounds in original space, then scale and re-centre
      const box    = new THREE.Box3().setFromObject(plant)
      const centre = new THREE.Vector3()
      const size   = new THREE.Vector3()
      box.getCenter(centre)
      box.getSize(size)

      const maxDim = Math.max(size.x, size.y, size.z)
      const scale  = 4.0 / maxDim
      plant.scale.setScalar(scale)
      // After scaling, move so bounding-box centre sits at origin
      plant.position.set(
        -centre.x * scale,
        -centre.y * scale,
        -centre.z * scale
      )

      scene.add(plant)
    },
    undefined,
    (err) => console.error('[VoxelPlant] load error:', err)
  )

  const animate = () => {
    animId = requestAnimationFrame(animate)
    if (plant) plant.rotation.y += 0.004
    renderer.render(scene, camera)
  }
  animate()
})

onUnmounted(() => {
  cancelAnimationFrame(animId)
  renderer?.dispose()
})
</script>

<style scoped>
.voxel-canvas { display: block; }
</style>
