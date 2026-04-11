<template>
  <canvas ref="canvas" class="radar-canvas" />
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import * as THREE from 'three'

const props = defineProps({ size: { type: Number, default: 130 } })
const canvas = ref(null)
let animId, renderer

onMounted(() => {
  const sz = props.size
  renderer = new THREE.WebGLRenderer({ canvas: canvas.value, alpha: true, antialias: true })
  renderer.setSize(sz, sz, false)
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))

  const scene = new THREE.Scene()
  const cam = new THREE.OrthographicCamera(-1, 1, 1, -1, 0.1, 10)
  cam.position.z = 5

  const C = new THREE.Color('#c9b89a')

  const circleLine = (r, opacity) => {
    const pts = []
    for (let i = 0; i <= 128; i++) {
      const a = (i / 128) * Math.PI * 2
      pts.push(new THREE.Vector3(Math.cos(a) * r, Math.sin(a) * r, 0))
    }
    return new THREE.Line(
      new THREE.BufferGeometry().setFromPoints(pts),
      new THREE.LineBasicMaterial({ color: C, transparent: true, opacity })
    )
  }

  const seg = (ax, ay, bx, by, opacity) => new THREE.Line(
    new THREE.BufferGeometry().setFromPoints([
      new THREE.Vector3(ax, ay, 0), new THREE.Vector3(bx, by, 0)
    ]),
    new THREE.LineBasicMaterial({ color: C, transparent: true, opacity })
  )

  scene.add(circleLine(0.95, 0.18))
  scene.add(circleLine(0.63, 0.13))
  scene.add(circleLine(0.32, 0.10))

  // Crosshairs
  scene.add(seg(-1, 0, 1, 0, 0.12))
  scene.add(seg(0, -1, 0, 1, 0.12))

  // Tick marks at cardinal + diagonal positions
  for (let i = 0; i < 8; i++) {
    const a = (i / 8) * Math.PI * 2
    const cos = Math.cos(a), sin = Math.sin(a)
    scene.add(seg(cos * 0.88, sin * 0.88, cos * 0.97, sin * 0.97, 0.4))
  }

  // Sweep line
  const sweepPts = [new THREE.Vector3(0, 0, 0), new THREE.Vector3(0, 0.93, 0)]
  const sweepLine = new THREE.Line(
    new THREE.BufferGeometry().setFromPoints(sweepPts),
    new THREE.LineBasicMaterial({ color: C, transparent: true, opacity: 0.9 })
  )
  scene.add(sweepLine)

  // Trail wedge
  const TRAIL = Math.PI / 2.2
  const trailShape = new THREE.Shape()
  trailShape.moveTo(0, 0)
  for (let i = 0; i <= 48; i++) {
    const a = (i / 48) * TRAIL
    trailShape.lineTo(Math.cos(a) * 0.93, Math.sin(a) * 0.93)
  }
  trailShape.lineTo(0, 0)
  const trailMesh = new THREE.Mesh(
    new THREE.ShapeGeometry(trailShape),
    new THREE.MeshBasicMaterial({ color: C, transparent: true, opacity: 0.07, side: THREE.DoubleSide })
  )
  scene.add(trailMesh)

  // Center dot
  scene.add(new THREE.Mesh(
    new THREE.CircleGeometry(0.04, 16),
    new THREE.MeshBasicMaterial({ color: C, transparent: true, opacity: 0.7 })
  ))

  let angle = Math.PI / 2
  const animate = () => {
    animId = requestAnimationFrame(animate)
    angle -= 0.016
    sweepLine.rotation.z = angle
    trailMesh.rotation.z = angle
    renderer.render(scene, cam)
  }
  animate()
})

onUnmounted(() => {
  cancelAnimationFrame(animId)
  renderer?.dispose()
})
</script>

<style scoped>
.radar-canvas { display: block; }
</style>
