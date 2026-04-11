<template>
  <canvas ref="bgCanvas" class="bg-canvas"></canvas>
  <div class="bg-grid-overlay"></div>

  <div class="app">

    <!-- Metadata strip -->
    <div class="meta-strip">
      <div class="card meta-card meta-left">
        <span>SYS-01 / ROOTLE</span>
        <span class="meta-sep">/</span>
        <span>FLAVOUR MATCHING ENGINE</span>
      </div>
      <div class="card meta-card meta-right">
        <span>44,396 RECIPES</span>
        <span class="meta-sep">/</span>
        <span>935 INGREDIENTS</span>
        <span class="meta-sep">/</span>
        <span>1,792 FLAVOUR MOLECULES</span>
        <span class="meta-sep">/</span>
        <span>42 NUS SOURCES</span>
        <span class="meta-sep">/</span>
        <span>v0.1.0</span>
      </div>
    </div>

    <!-- Header -->
    <header class="header">
      <div class="card brand">
        <div class="brand-text">
          <h1 class="logo">Rootle</h1>
          <p class="tagline">Sustainable ingredient swaps</p>
          <div class="brand-btns">
            <button class="brand-btn" @click="modal = 'how'">How it works</button>
            <button class="brand-btn" @click="modal = 'nus'">What are NUS foods?</button>
          </div>
        </div>
        <VoxelPlant :width="140" :height="160" />
      </div>

      <div class="card header-search">
        <div class="mode-toggle">
          <button :class="['mode-btn', { active: mode === 'recipe' }]" @click="setMode('recipe')">Recipe</button>
          <button :class="['mode-btn', { active: mode === 'ingredient' }]" @click="setMode('ingredient')">Ingredient</button>
        </div>
        <SearchBar
          :key="mode"
          :search-fn="mode === 'recipe' ? searchRecipes : searchIngredients"
          :placeholder="mode === 'recipe' ? 'Search for a meal…' : 'Search for an ingredient…'"
          @select="onSelect"
        />
      </div>
    </header>

    <main>
      <div v-if="loading" class="status">Loading…</div>
      <div v-else-if="error" class="status error">{{ error }}</div>
      <RecipeDetail v-else-if="mode === 'recipe' && result" :recipe="result" />
      <IngredientDetail v-else-if="mode === 'ingredient' && result" :ingredient="result" />
      <div v-else class="idle">{{ mode === 'recipe' ? 'Search for a recipe to get started' : 'Search for an ingredient to see alternatives' }}</div>
    </main>

  </div>

  <!-- Modals -->
  <Teleport to="body">
    <div v-if="modal" class="modal-backdrop" @click.self="modal = null">
      <div class="modal-box">
        <button class="modal-close" @click="modal = null">✕</button>

        <template v-if="modal === 'how'">
          <h2 class="modal-title">How it works</h2>
          <p class="modal-body">Rootle analyses the flavour molecules shared between ingredients to suggest sustainable swaps. Search for a recipe or ingredient, and we'll find alternatives that taste similar but have a lower environmental impact.</p>
          <ol class="modal-list">
            <li>Search for a recipe or ingredient</li>
            <li>Select an ingredient from the list</li>
            <li>Browse alternatives ranked by shared flavour molecules</li>
            <li>Check the carbon footprint of each swap</li>
          </ol>
        </template>

        <template v-else-if="modal === 'nus'">
          <h2 class="modal-title">What are NUS foods?</h2>
          <p class="modal-body">NUS stands for <strong>Novel and Underutilised Species</strong> — foods that are nutritious and sustainable but rarely appear in mainstream Western diets.</p>
          <p class="modal-body">These include insects, algae, wild plants, and lesser-known legumes. They typically require far less land, water, and energy to produce than conventional proteins and crops, making them some of the most sustainable ingredients on the planet.</p>
          <p class="modal-body">Ingredients marked <span class="nus-inline">NUS</span> in Rootle come from verified novel and underutilised sources.</p>
        </template>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import SearchBar from './components/SearchBar.vue'
import RecipeDetail from './components/RecipeDetail.vue'
import IngredientDetail from './components/IngredientDetail.vue'
import VoxelPlant from './components/VoxelPlant.vue'
import { searchRecipes, searchIngredients, getRecipe, getIngredient } from './api.js'

const bgCanvas = ref(null)

const palette = [
  '#ffffff', '#ffffff', '#ffffff', '#ffffff', '#ffffff',
  '#ffffff', '#ffffff', '#eef8f2', '#e4f3eb', '#d9eee4',
  '#cce8da', '#bfe2d0', '#b2dcc6', '#c6e9d6',
]

onMounted(() => {
  const canvas = bgCanvas.value
  const ctx = canvas.getContext('2d')
  const cell = 40

  canvas.width  = window.innerWidth
  canvas.height = window.innerHeight

  const cols = Math.ceil(canvas.width  / cell) + 1
  const rows = Math.ceil(canvas.height / cell) + 1

  for (let r = 0; r < rows; r++) {
    for (let c = 0; c < cols; c++) {
      ctx.fillStyle = palette[Math.floor(Math.random() * palette.length)]
      ctx.fillRect(c * cell, r * cell, cell, cell)
    }
  }
})

const modal   = ref(null)
const mode    = ref('recipe')
const result  = ref(null)
const loading = ref(false)
const error   = ref(null)

function setMode(m) {
  mode.value   = m
  result.value = null
  error.value  = null
}

async function onSelect(name) {
  loading.value = true
  error.value   = null
  result.value  = null
  try {
    result.value = mode.value === 'recipe'
      ? await getRecipe(name)
      : await getIngredient(name)
  } catch {
    error.value = mode.value === 'recipe'
      ? 'Could not load recipe — make sure the backend is running.'
      : 'Could not load ingredient — make sure the backend is running.'
  } finally {
    loading.value = false
  }
}
</script>

<style>
@import url('https://fonts.googleapis.com/css2?family=Space+Grotesk:wght@400;500;600;700&display=swap');

*, *::before, *::after { box-sizing: border-box; margin: 0; padding: 0; }

:root {
  --n200: #e5e5e5;
  --n300: #d4d4d4;
  --n400: #a3a3a3;
  --n500: #737373;
  --n700: #404040;
  --n800: #262626;
  --n900: #171717;
  --surface-1: #ffffff;
  --surface-2: #fcfcfc;
  --ls: -0.31px;
}

body {
  font-family: 'Space Grotesk', system-ui, sans-serif;
  background: transparent;
  color: var(--n800);
  min-height: 100vh;
  letter-spacing: var(--ls);
}

.bg-canvas {
  position: fixed;
  inset: 0;
  width: 100vw;
  height: 100vh;
  z-index: -2;
  display: block;
}

.bg-grid-overlay {
  position: fixed;
  inset: 0;
  background-image:
    url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='40' height='40'%3E%3Cpath d='M20 14 L20 26 M14 20 L26 20' stroke='%2380a090' stroke-width='1.2' fill='none'/%3E%3C/svg%3E"),
    linear-gradient(rgba(100,140,120,0.35) 1px, transparent 1px),
    linear-gradient(90deg, rgba(100,140,120,0.35) 1px, transparent 1px);
  background-size: 40px 40px, 40px 40px, 40px 40px;
  background-position: 0 0, 20px 20px, 20px 20px;
  z-index: -1;
  pointer-events: none;
}

.app {
  position: relative;
  z-index: 1;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 40px 80px;
}

/* ── Card ── */
.card {
  background: #ffffff;
  border: 2px solid var(--n900);
  border-radius: 10px;
}

/* ── Metadata strip ── */
.meta-strip {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  gap: 12px;
}

.meta-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 14px;
  font-size: 0.62rem;
  font-weight: 500;
  letter-spacing: 0.08em;
  color: var(--n500);
  text-transform: uppercase;
}

.meta-sep { color: var(--n300); }

/* ── Header ── */
.header {
  display: grid;
  grid-template-columns: 1fr 1fr;
  align-items: center;
  gap: 20px;
  padding: 5px 0 0;
  margin-bottom: 10px;
}

.brand {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  padding: 14px 24px;
}

.brand-text {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.logo {
  font-size: 3.2rem;
  font-weight: 700;
  letter-spacing: -0.04em;
  color: var(--n900);
  line-height: 1;
}

.tagline {
  font-size: 0.78rem;
  color: var(--n500);
  font-weight: 400;
  letter-spacing: var(--ls);
}


.header-search {
  display: flex;
  flex-direction: column;
  gap: 8px;
  justify-self: end;
  width: 100%;
  max-width: 400px;
  padding: 14px 24px;
}

.mode-toggle {
  display: flex;
  gap: 4px;
  background: var(--surface-2);
  border: 1px solid var(--n200);
  border-radius: 6px;
  padding: 3px;
}

.mode-btn {
  flex: 1;
  background: none;
  border: none;
  border-radius: 4px;
  padding: 5px 12px;
  font-family: inherit;
  font-size: 0.75rem;
  font-weight: 500;
  letter-spacing: var(--ls);
  color: var(--n500);
  cursor: pointer;
  transition: background 0.12s, color 0.12s;
}

.mode-btn:hover { color: var(--n800); }

.mode-btn.active {
  background: var(--surface-1);
  color: var(--n800);
  box-shadow: 0 1px 3px rgba(0,0,0,0.08);
}

.field-label {
  font-size: 0.68rem;
  font-weight: 500;
  color: var(--n500);
  letter-spacing: 0.04em;
}

/* ── Content ── */
.status {
  text-align: center;
  color: var(--n500);
  font-size: 0.88rem;
  padding: 80px 0;
  letter-spacing: var(--ls);
}

.status.error { color: #dc2626; }

.idle {
  text-align: center;
  padding: 28px 0;
  font-size: 0.82rem;
  color: var(--n400);
  letter-spacing: var(--ls);
  background: #fff;
  border: 2px solid var(--n900);
  border-radius: 10px;
}

/* ── Brand buttons ── */
.brand-btns {
  display: flex;
  gap: 6px;
  margin-top: 10px;
  flex-wrap: wrap;
}

.brand-btn {
  font-family: inherit;
  font-size: 0.72rem;
  font-weight: 500;
  color: var(--n700);
  background: var(--surface-2);
  border: 1.5px solid var(--n300);
  border-radius: 6px;
  padding: 4px 10px;
  cursor: pointer;
  letter-spacing: var(--ls);
  transition: border-color 0.12s, background 0.12s;
}
.brand-btn:hover {
  border-color: var(--n500);
  background: #fff;
}

/* ── Modal ── */
.modal-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 100;
}

.modal-box {
  position: relative;
  background: #fff;
  border: 2px solid var(--n900);
  border-radius: 12px;
  padding: 32px 36px;
  max-width: 480px;
  width: 90%;
}

.modal-close {
  position: absolute;
  top: 14px;
  right: 16px;
  background: none;
  border: none;
  font-size: 0.85rem;
  color: var(--n400);
  cursor: pointer;
  padding: 4px;
}
.modal-close:hover { color: var(--n800); }

.modal-title {
  font-size: 1.1rem;
  font-weight: 700;
  color: var(--n900);
  margin-bottom: 14px;
  letter-spacing: var(--ls);
}

.modal-body {
  font-size: 0.85rem;
  color: var(--n700);
  line-height: 1.65;
  letter-spacing: var(--ls);
  margin-bottom: 10px;
}

.modal-list {
  font-size: 0.85rem;
  color: var(--n700);
  line-height: 1.65;
  letter-spacing: var(--ls);
  padding-left: 18px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nus-inline {
  font-size: 0.68rem;
  font-weight: 600;
  letter-spacing: 0.08em;
  padding: 2px 6px;
  border-radius: 3px;
  border: 1px solid #bbf7d0;
  color: #166534;
  background: #f0fdf4;
}
</style>
