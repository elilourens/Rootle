<template>
  <div class="app">

    <!-- Metadata strip -->
    <div class="meta-strip">
      <div class="card meta-card meta-left">
        <span>SYS-01 / ROOTLE</span>
        <span class="meta-sep">/</span>
        <span>FLAVOUR MATCHING ENGINE</span>
      </div>
      <div class="card meta-card meta-right">
        <span>935 INGREDIENTS</span>
        <span class="meta-sep">/</span>
        <span>42 NUS SOURCES</span>
        <span class="meta-sep">/</span>
        <span>v0.1.0</span>
      </div>
    </div>

    <!-- Header -->
    <header class="header">
      <div class="card brand">
        <h1 class="logo">Rootle</h1>
        <p class="tagline">Sustainable ingredient swaps</p>
      </div>

      <div class="header-plant">
        <VoxelPlant :width="300" :height="380" />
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

    <div class="divider" />

    <main>
      <div v-if="loading" class="status">Loading…</div>
      <div v-else-if="error" class="status error">{{ error }}</div>
      <RecipeDetail v-else-if="mode === 'recipe' && result" :recipe="result" />
      <IngredientDetail v-else-if="mode === 'ingredient' && result" :ingredient="result" />
      <div v-else class="idle">{{ mode === 'recipe' ? 'Search for a recipe to get started' : 'Search for an ingredient to see alternatives' }}</div>
    </main>

  </div>
</template>

<script setup>
import { ref } from 'vue'
import SearchBar from './components/SearchBar.vue'
import RecipeDetail from './components/RecipeDetail.vue'
import IngredientDetail from './components/IngredientDetail.vue'
import VoxelPlant from './components/VoxelPlant.vue'
import { searchRecipes, searchIngredients, getRecipe, getIngredient } from './api.js'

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
@import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap');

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
  font-family: 'Inter', system-ui, sans-serif;
  background-color: var(--surface-2);
  background-image:
    linear-gradient(var(--n200) 1px, transparent 1px),
    linear-gradient(90deg, var(--n200) 1px, transparent 1px);
  background-size: 32px 32px;
  color: var(--n800);
  min-height: 100vh;
  letter-spacing: var(--ls);
}

.app {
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
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 32px;
  padding: 32px 0 0;
}

.brand {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 20px 24px;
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

.header-plant {
  display: flex;
  justify-content: center;
  align-items: flex-end;
}

.header-search {
  display: flex;
  flex-direction: column;
  gap: 8px;
  justify-self: end;
  width: 100%;
  max-width: 400px;
  padding: 20px 24px;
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

.divider {
  height: 1px;
  background: var(--n200);
  margin-bottom: 40px;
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
  padding: 80px 0;
  font-size: 0.82rem;
  color: var(--n400);
  letter-spacing: var(--ls);
}
</style>
